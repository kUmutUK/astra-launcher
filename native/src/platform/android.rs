use std::sync::{Arc, mpsc};
use std::time::Duration;

use jni::{
    Env, JavaVM, jni_sig, jni_str,
    objects::{JIntArray, JObject, JString},
    refs::Global,
    sys::jobject,
};

use crate::domain::{
    AppInfo, LauncherSettings, ICON_SIZE, MAX_FAVORITES, MAX_FOLDER_APPS,
    MAX_HOME_SHORTCUTS,
};

use super::LauncherPlatform;

#[derive(Clone)]
pub struct AndroidPlatform {
    app: winit::platform::android::activity::AndroidApp,
    icon_cache: Arc<std::sync::Mutex<std::collections::HashMap<String, Vec<u8>>>>,
}

impl AndroidPlatform {
    // LauncherApps enumerates Android's launchable activities; icons are rasterized
    // once and cached in Rust so the egui frame loop never performs PackageManager work.
    pub fn new(app: winit::platform::android::activity::AndroidApp) -> Self {
        Self {
            app,
            icon_cache: Arc::new(std::sync::Mutex::new(std::collections::HashMap::new())),
        }
    }

    fn run_java<T, F>(&self, operation: F) -> Result<T, String>
    where
        T: Send + 'static,
        F: for<'local> FnOnce(
                &mut Env<'local>,
                &JObject<'local>,
            ) -> Result<T, String>
            + Send
            + 'static,
    {
        let (sender, receiver) = mpsc::sync_channel(1);
        let app = self.app.clone();

        self.app.run_on_java_main_thread(Box::new(move || {
            let vm = unsafe { JavaVM::from_raw(app.vm_as_ptr().cast()) };
            let result = vm
                .attach_current_thread(|env| -> jni::errors::Result<Result<T, String>> {
                    // AndroidApp exposes an unowned global reference. Copy it into the
                    // current JNI local frame so the Rust borrow has the Env lifetime.
                    let activity_raw: jobject = app.activity_as_ptr() as _;
                    let activity_global = unsafe {
                        env.as_cast_raw::<Global<JObject>>(&activity_raw)?
                    };
                    let activity = env.new_local_ref(activity_global.as_ref())?;
                    Ok(operation(env, &activity))
                })
                .map_err(err)
                .and_then(|inner| inner);
            let _ = sender.send(result);
        }));

        receiver
            .recv_timeout(Duration::from_secs(20))
            .map_err(|_| "Android UI thread did not answer in time".to_owned())?
    }

    fn load_app_list<'local>(
        env: &mut Env<'local>,
        activity: &JObject<'local>,
    ) -> Result<Vec<AppInfo>, String> {
        let service_name = JString::new(env, "launcherapps").map_err(err)?;
        let launcher_apps = env
            .call_method(
                activity,
                jni_str!("getSystemService"),
                jni_sig!("(Ljava/lang/String;)Ljava/lang/Object;"),
                &[jni::objects::JValue::Object(&service_name)],
            )
            .map_err(err)?
            .l()
            .map_err(err)?;

        let user_handle = env
            .call_static_method(
                jni_str!("android/os/Process"),
                jni_str!("myUserHandle"),
                jni_sig!("()Landroid/os/UserHandle;"),
                &[],
            )
            .map_err(err)?
            .l()
            .map_err(err)?;

        let null_profile = JObject::null();
        let activities = env
            .call_method(
                &launcher_apps,
                jni_str!("getActivityList"),
                jni_sig!("(Ljava/lang/String;Landroid/os/UserHandle;)Ljava/util/List;"),
                &[
                    jni::objects::JValue::Object(&null_profile),
                    jni::objects::JValue::Object(&user_handle),
                ],
            )
            .map_err(err)?
            .l()
            .map_err(err)?;

        let own_package = call_string(
            env,
            activity,
            jni_str!("getPackageName"),
            jni_sig!("()Ljava/lang/String;"),
        )?;

        let count = env
            .call_method(
                &activities,
                jni_str!("size"),
                jni_sig!("()I"),
                &[],
            )
            .map_err(err)?
            .i()
            .map_err(err)?
            .max(0);

        let mut apps = Vec::with_capacity(count as usize);
        for index in 0..count {
            let info = env
                .call_method(
                    &activities,
                    jni_str!("get"),
                    jni_sig!("(I)Ljava/lang/Object;"),
                    &[jni::objects::JValue::Int(index)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;

            let label_object = env
                .call_method(
                    &info,
                    jni_str!("getLabel"),
                    jni_sig!("()Ljava/lang/CharSequence;"),
                    &[],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let label = call_string(
                env,
                &label_object,
                jni_str!("toString"),
                jni_sig!("()Ljava/lang/String;"),
            )?;

            let component = env
                .call_method(
                    &info,
                    jni_str!("getComponentName"),
                    jni_sig!("()Landroid/content/ComponentName;"),
                    &[],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let key = call_string(
                env,
                &component,
                jni_str!("flattenToString"),
                jni_sig!("()Ljava/lang/String;"),
            )?;

            if key.starts_with(&format!("{own_package}/")) {
                continue;
            }

            let icon = render_launcher_icon(env, &info).unwrap_or_default();
            apps.push(AppInfo {
                key,
                label,
                icon_rgba: icon,
            });
        }

        Ok(apps)
    }

    fn read_preference(
        env: &mut Env<'_>,
        preferences: &JObject<'_>,
        key: &str,
    ) -> Result<Option<String>, String> {
        let key = JString::new(env, key).map_err(err)?;
        let default = JObject::null();
        let value = env
            .call_method(
                preferences,
                jni_str!("getString"),
                jni_sig!("(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"),
                &[
                    jni::objects::JValue::Object(&key),
                    jni::objects::JValue::Object(&default),
                ],
            )
            .map_err(err)?
            .l()
            .map_err(err)?;

        if value.is_null() {
            return Ok(None);
        }

        let value = JString::cast_local(env, value).map_err(err)?;
        value.try_to_string(env).map(Some).map_err(err)
    }
}

impl LauncherPlatform for AndroidPlatform {
    fn load_apps(&self) -> Result<Vec<AppInfo>, String> {
        let mut apps = self.run_java(Self::load_app_list)?;
        let mut cache = self
            .icon_cache
            .lock()
            .map_err(|_| "Icon cache lock was poisoned".to_owned())?;

        for app in &mut apps {
            if app.icon_rgba.is_empty() {
                if let Some(icon) = cache.get(&app.key) {
                    app.icon_rgba = icon.clone();
                }
            } else {
                cache.insert(app.key.clone(), app.icon_rgba.clone());
            }
        }
        let active = apps.iter().map(|app| app.key.as_str()).collect::<std::collections::HashSet<_>>();
        cache.retain(|key, _| active.contains(key.as_str()));
        Ok(apps)
    }

    // The public RoleManager HOME role is the only supported third-party launcher opt-in.
    fn is_home_role_held(&self) -> Result<bool, String> {
        self.run_java(|env, activity| {
            let service_name = JString::new(env, "role").map_err(err)?;
            let manager = env
                .call_method(
                    activity,
                    jni_str!("getSystemService"),
                    jni_sig!("(Ljava/lang/String;)Ljava/lang/Object;"),
                    &[jni::objects::JValue::Object(&service_name)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let role = JString::new(env, "android.app.role.HOME").map_err(err)?;
            env.call_method(
                &manager,
                jni_str!("isRoleHeld"),
                jni_sig!("(Ljava/lang/String;)Z"),
                &[jni::objects::JValue::Object(&role)],
            )
            .map_err(err)?
            .z()
            .map_err(err)
        })
    }

    fn request_home_role(&self) -> Result<(), String> {
        self.run_java(|env, activity| {
            let service_name = JString::new(env, "role").map_err(err)?;
            let manager = env
                .call_method(
                    activity,
                    jni_str!("getSystemService"),
                    jni_sig!("(Ljava/lang/String;)Ljava/lang/Object;"),
                    &[jni::objects::JValue::Object(&service_name)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let role = JString::new(env, "android.app.role.HOME").map_err(err)?;
            let intent = env
                .call_method(
                    &manager,
                    jni_str!("createRequestRoleIntent"),
                    jni_sig!("(Ljava/lang/String;)Landroid/content/Intent;"),
                    &[jni::objects::JValue::Object(&role)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;

            env.call_method(
                activity,
                jni_str!("startActivity"),
                jni_sig!("(Landroid/content/Intent;)V"),
                &[jni::objects::JValue::Object(&intent)],
            )
            .map_err(err)?;
            Ok(())
        })
    }

    fn launch_app(&self, key: &str, _source_bounds: Option<[f32; 4]>) -> Result<(), String> {
        let key = key.to_owned();
        self.run_java(move |env, activity| {
            let component_name_class = env.find_class(jni_str!("android/content/ComponentName")).map_err(err)?;
            let key_string = JString::new(env, &key).map_err(err)?;
            let component = env
                .call_static_method(
                    component_name_class,
                    jni_str!("unflattenFromString"),
                    jni_sig!("(Ljava/lang/String;)Landroid/content/ComponentName;"),
                    &[jni::objects::JValue::Object(&key_string)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;

            if component.is_null() {
                return Err(format!("Invalid launcher component: {key}"));
            }

            let service_name = JString::new(env, "launcherapps").map_err(err)?;
            let launcher_apps = env
                .call_method(
                    activity,
                    jni_str!("getSystemService"),
                    jni_sig!("(Ljava/lang/String;)Ljava/lang/Object;"),
                    &[jni::objects::JValue::Object(&service_name)],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let user_handle = env
                .call_static_method(
                    jni_str!("android/os/Process"),
                    jni_str!("myUserHandle"),
                    jni_sig!("()Landroid/os/UserHandle;"),
                    &[],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let no_rect = JObject::null();
            let no_options = JObject::null();

            env.call_method(
                &launcher_apps,
                jni_str!("startMainActivity"),
                jni_sig!("(Landroid/content/ComponentName;Landroid/os/UserHandle;Landroid/graphics/Rect;Landroid/os/Bundle;)V"),
                &[
                    jni::objects::JValue::Object(&component),
                    jni::objects::JValue::Object(&user_handle),
                    jni::objects::JValue::Object(&no_rect),
                    jni::objects::JValue::Object(&no_options),
                ],
            )
            .map_err(err)?;
            Ok(())
        })
    }

    fn load_settings(&self) -> Result<LauncherSettings, String> {
        self.run_java(|env, activity| {
            let name = JString::new(env, "astra_launcher_preferences").map_err(err)?;
            let preferences = env
                .call_method(
                    activity,
                    jni_str!("getSharedPreferences"),
                    jni_sig!("(Ljava/lang/String;I)Landroid/content/SharedPreferences;"),
                    &[
                        jni::objects::JValue::Object(&name),
                        jni::objects::JValue::Int(0),
                    ],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;

            let favorites = Self::read_preference(env, &preferences, "favorite_components")?
                .map(|value| decode_keys(&value, MAX_FAVORITES))
                .unwrap_or_default();
            let pinned = Self::read_preference(env, &preferences, "home_pinned_components")?
                .map(|value| decode_keys(&value, MAX_HOME_SHORTCUTS))
                .unwrap_or_default();
            let folder_apps = Self::read_preference(env, &preferences, "large_folder_components")?
                .map(|value| decode_keys(&value, MAX_FOLDER_APPS))
                .unwrap_or_default();

            let mut folder_names = Vec::with_capacity(2);
            for index in 0..2 {
                let key = format!("large_folder_name_{index}");
                folder_names.push(
                    Self::read_preference(env, &preferences, &key)?
                        .unwrap_or_else(|| format!("Klasör {}", index + 1)),
                );
            }

            let mode = Self::read_preference(env, &preferences, "launcher_mode")?
                .unwrap_or_else(|| "standard".to_owned());

            let mut settings = LauncherSettings {
                favorites,
                pinned,
                folder_apps,
                folder_names,
                mode,
            };
            settings.normalize();
            Ok(settings)
        })
    }

    fn save_settings(&self, settings: &LauncherSettings) -> Result<(), String> {
        let mut settings = settings.clone();
        settings.normalize();
        self.run_java(move |env, activity| {
            let name = JString::new(env, "astra_launcher_preferences").map_err(err)?;
            let preferences = env
                .call_method(
                    activity,
                    jni_str!("getSharedPreferences"),
                    jni_sig!("(Ljava/lang/String;I)Landroid/content/SharedPreferences;"),
                    &[
                        jni::objects::JValue::Object(&name),
                        jni::objects::JValue::Int(0),
                    ],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;
            let editor = env
                .call_method(
                    &preferences,
                    jni_str!("edit"),
                    jni_sig!("()Landroid/content/SharedPreferences$Editor;"),
                    &[],
                )
                .map_err(err)?
                .l()
                .map_err(err)?;

            let entries = [
                ("favorite_components", encode_keys(&settings.favorites)),
                ("home_pinned_components", encode_keys(&settings.pinned)),
                ("large_folder_components", encode_keys(&settings.folder_apps)),
                ("large_folder_name_0", settings.folder_names[0].clone()),
                ("large_folder_name_1", settings.folder_names[1].clone()),
                ("launcher_mode", settings.mode.clone()),
            ];
            for (key, value) in entries {
                let key = JString::new(env, key).map_err(err)?;
                let value = JString::new(env, value).map_err(err)?;
                env.call_method(
                    &editor,
                    jni_str!("putString"),
                    jni_sig!("(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;"),
                    &[
                        jni::objects::JValue::Object(&key),
                        jni::objects::JValue::Object(&value),
                    ],
                )
                .map_err(err)?;
            }
            env.call_method(
                &editor,
                jni_str!("apply"),
                jni_sig!("()V"),
                &[],
            )
            .map_err(err)?;
            Ok(())
        })
    }
}

fn render_launcher_icon(env: &mut Env<'_>, info: &JObject<'_>) -> Result<Vec<u8>, String> {
    let drawable = env
        .call_method(
            info,
            jni_str!("getIcon"),
            jni_sig!("(I)Landroid/graphics/drawable/Drawable;"),
            &[jni::objects::JValue::Int(0)],
        )
        .map_err(err)?
        .l()
        .map_err(err)?;

    let bitmap_config = env.find_class(jni_str!("android/graphics/Bitmap$Config")).map_err(err)?;
    let argb8888 = env
        .get_static_field(
            &bitmap_config,
            jni_str!("ARGB_8888"),
            jni_sig!("Landroid/graphics/Bitmap$Config;"),
        )
        .map_err(err)?
        .l()
        .map_err(err)?;
    let bitmap_class = env.find_class(jni_str!("android/graphics/Bitmap")).map_err(err)?;
    let bitmap = env
        .call_static_method(
            bitmap_class,
            jni_str!("createBitmap"),
            jni_sig!("(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;"),
            &[
                jni::objects::JValue::Int(64),
                jni::objects::JValue::Int(64),
                jni::objects::JValue::Object(&argb8888),
            ],
        )
        .map_err(err)?
        .l()
        .map_err(err)?;
    let canvas = env
        .new_object(
            jni_str!("android/graphics/Canvas"),
            jni_sig!("(Landroid/graphics/Bitmap;)V"),
            &[jni::objects::JValue::Object(&bitmap)],
        )
        .map_err(err)?;

    env.call_method(
        &drawable,
        jni_str!("setBounds"),
        jni_sig!("(IIII)V"),
        &[
            jni::objects::JValue::Int(0),
            jni::objects::JValue::Int(0),
            jni::objects::JValue::Int(64),
            jni::objects::JValue::Int(64),
        ],
    )
    .map_err(err)?;
    env.call_method(
        &drawable,
        jni_str!("draw"),
        jni_sig!("(Landroid/graphics/Canvas;)V"),
        &[jni::objects::JValue::Object(&canvas)],
    )
    .map_err(err)?;

    let pixels = JIntArray::new(env, ICON_SIZE * ICON_SIZE).map_err(err)?;
    env.call_method(
        &bitmap,
        jni_str!("getPixels"),
        jni_sig!("([IIIIIII)V"),
        &[
            jni::objects::JValue::Object(pixels.as_ref()),
            jni::objects::JValue::Int(0),
            jni::objects::JValue::Int(64),
            jni::objects::JValue::Int(0),
            jni::objects::JValue::Int(0),
            jni::objects::JValue::Int(64),
            jni::objects::JValue::Int(64),
        ],
    )
    .map_err(err)?;

    let mut argb = vec![0_i32; ICON_SIZE * ICON_SIZE];
    pixels.get_region(env, 0, &mut argb).map_err(err)?;
    let mut rgba = Vec::with_capacity(ICON_SIZE * ICON_SIZE * 4);
    for pixel in argb {
        let value = pixel as u32;
        rgba.push(((value >> 16) & 0xff) as u8);
        rgba.push(((value >> 8) & 0xff) as u8);
        rgba.push((value & 0xff) as u8);
        rgba.push(((value >> 24) & 0xff) as u8);
    }
    Ok(rgba)
}

fn call_string<'local, 'sig, 'args>(
    env: &mut Env<'local>,
    object: &JObject<'local>,
    method: &jni::strings::JNIStr,
    signature: impl AsRef<jni::signature::MethodSignature<'sig, 'args>>,
) -> Result<String, String> {
    let value = env
        .call_method(object, method, signature, &[])
        .map_err(err)?
        .l()
        .map_err(err)?;
    let value = JString::cast_local(env, value).map_err(err)?;
    value.try_to_string(env).map_err(err)
}

fn decode_keys(raw: &str, limit: usize) -> Vec<String> {
    raw.split('\n')
        .filter(|key| !key.trim().is_empty())
        .map(str::to_owned)
        .collect::<Vec<_>>()
        .into_iter()
        .fold(Vec::new(), |mut keys, key| {
            if !keys.contains(&key) && keys.len() < limit {
                keys.push(key);
            }
            keys
        })
}

fn encode_keys(keys: &[String]) -> String {
    keys.join("\n")
}

fn err(error: impl std::fmt::Display) -> String {
    error.to_string()
}
