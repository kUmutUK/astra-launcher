//! Android system bridge used by the Rust launcher.

use jni::{
    JavaVM,
    objects::{JByteArray, JObject, JString, JValue},
    sys::jobject,
};

use crate::catalog::{LauncherApp, sort_apps};

const MAIN_ACTION: &str = "android.intent.action.MAIN";
const LAUNCHER_CATEGORY: &str = "android.intent.category.LAUNCHER";
const OWN_PACKAGE: &str = "dev.kumutuk.astra.rust";
const FLAG_ACTIVITY_NEW_TASK: i32 = 0x1000_0000;

fn jni_message(context: &str, error: impl std::fmt::Debug) -> String {
    format!("{context}: {error:?}")
}

fn with_android_context<T>(
    operation: impl FnOnce(&mut jni::JNIEnv<'_>, &JObject<'_>) -> Result<T, String>,
) -> Result<T, String> {
    let android = ndk_context::android_context();
    // SAFETY: android-activity initializes these process-owned JNI handles before android_main.
    let vm = unsafe { JavaVM::from_raw(android.vm().cast()) }
        .map_err(|error| jni_message("JavaVM is unavailable", error))?;
    let mut env = vm
        .attach_current_thread()
        .map_err(|error| jni_message("Could not attach to the Android VM", error))?;

    // ndk-context owns this global reference. Keep its lifetime there and use a local reference here.
    let global_context = unsafe { JObject::from_raw(android.context() as jobject) };
    let context = env
        .new_local_ref(&global_context)
        .map_err(|error| jni_message("Could not read Android Context", error))?;
    std::mem::forget(global_context);

    operation(&mut env, &context)
}

fn string_field(
    env: &mut jni::JNIEnv<'_>,
    object: &JObject<'_>,
    field_name: &str,
) -> Result<String, String> {
    let raw = env
        .get_field(object, field_name, "Ljava/lang/String;")
        .and_then(|value| value.l())
        .map_err(|error| jni_message("Could not read Android string field", error))?;
    if raw.is_null() {
        return Ok(String::new());
    }
    let string = JString::from(raw);
    env.get_string(&string)
        .map(|value| value.into())
        .map_err(|error| jni_message("Could not decode Android string", error))
}

fn drawable_png(
    env: &mut jni::JNIEnv<'_>,
    drawable: &JObject<'_>,
    max_size: i32,
) -> Result<Vec<u8>, String> {
    let source_width = env.call_method(drawable, "getIntrinsicWidth", "()I", &[])
        .and_then(|value| value.i()).unwrap_or(max_size).max(1);
    let source_height = env.call_method(drawable, "getIntrinsicHeight", "()I", &[])
        .and_then(|value| value.i()).unwrap_or(max_size).max(1);
    let scale = (max_size as f32 / source_width.max(source_height) as f32).min(1.0);
    let width = ((source_width as f32 * scale).round() as i32).max(1);
    let height = ((source_height as f32 * scale).round() as i32).max(1);

    let config = env.get_static_field(
        "android/graphics/Bitmap$Config",
        "ARGB_8888",
        "Landroid/graphics/Bitmap$Config;",
    ).and_then(|value| value.l())
        .map_err(|error| jni_message("Could not get ARGB bitmap config", error))?;
    let bitmap = env.call_static_method(
        "android/graphics/Bitmap",
        "createBitmap",
        "(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;",
        &[JValue::Int(width), JValue::Int(height), JValue::Object(&config)],
    ).and_then(|value| value.l())
        .map_err(|error| jni_message("Could not allocate bitmap", error))?;
    let canvas = env.new_object(
        "android/graphics/Canvas",
        "(Landroid/graphics/Bitmap;)V",
        &[JValue::Object(&bitmap)],
    ).map_err(|error| jni_message("Could not create bitmap canvas", error))?;

    env.call_method(
        drawable,
        "setBounds",
        "(IIII)V",
        &[JValue::Int(0), JValue::Int(0), JValue::Int(width), JValue::Int(height)],
    ).map_err(|error| jni_message("Could not set drawable bounds", error))?;
    env.call_method(
        drawable,
        "draw",
        "(Landroid/graphics/Canvas;)V",
        &[JValue::Object(&canvas)],
    ).map_err(|error| jni_message("Could not draw Android drawable", error))?;

    let stream = env.new_object("java/io/ByteArrayOutputStream", "()V", &[])
        .map_err(|error| jni_message("Could not allocate PNG stream", error))?;
    let png = env.get_static_field(
        "android/graphics/Bitmap$CompressFormat",
        "PNG",
        "Landroid/graphics/Bitmap$CompressFormat;",
    ).and_then(|value| value.l())
        .map_err(|error| jni_message("Could not get PNG encoder", error))?;
    env.call_method(
        &bitmap,
        "compress",
        "(Landroid/graphics/Bitmap$CompressFormat;ILjava/io/OutputStream;)Z",
        &[JValue::Object(&png), JValue::Int(100), JValue::Object(&stream)],
    ).and_then(|value| value.z())
        .map_err(|error| jni_message("Could not encode bitmap", error))?;

    let bytes = env.call_method(&stream, "toByteArray", "()[B", &[])
        .and_then(|value| value.l())
        .map_err(|error| jni_message("Could not read PNG bytes", error))?;
    env.convert_byte_array(JByteArray::from(bytes))
        .map_err(|error| jni_message("Could not copy PNG bytes", error))
}

/// Query all MAIN/LAUNCHER activities and rasterize their real adaptive icons.
pub fn load_launcher_apps() -> Result<Vec<LauncherApp>, String> {
    with_android_context(|env, context| {
        let package_manager = env.call_method(
            context,
            "getPackageManager",
            "()Landroid/content/pm/PackageManager;",
            &[],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("PackageManager lookup failed", error))?;

        let action = env.new_string(MAIN_ACTION)
            .map_err(|error| jni_message("Could not allocate launcher action", error))?;
        let action_object: JObject = action.into();
        let intent = env.new_object(
            "android/content/Intent",
            "(Ljava/lang/String;)V",
            &[JValue::Object(&action_object)],
        ).map_err(|error| jni_message("Could not create launcher query", error))?;

        let category = env.new_string(LAUNCHER_CATEGORY)
            .map_err(|error| jni_message("Could not allocate launcher category", error))?;
        let category_object: JObject = category.into();
        env.call_method(
            &intent,
            "addCategory",
            "(Ljava/lang/String;)Landroid/content/Intent;",
            &[JValue::Object(&category_object)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not configure launcher query", error))?;

        let results = env.call_method(
            &package_manager,
            "queryIntentActivities",
            "(Landroid/content/Intent;I)Ljava/util/List;",
            &[JValue::Object(&intent), JValue::Int(0)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Launcher activity query failed", error))?;
        let count = env.call_method(&results, "size", "()I", &[])
            .and_then(|value| value.i())
            .map_err(|error| jni_message("Could not read launcher query size", error))?;

        let mut apps = Vec::with_capacity(count.max(0) as usize);
        for index in 0..count {
            let resolved = env.call_method(
                &results,
                "get",
                "(I)Ljava/lang/Object;",
                &[JValue::Int(index)],
            ).and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read launcher query item", error))?;
            let activity_info = env.get_field(
                &resolved,
                "activityInfo",
                "Landroid/content/pm/ActivityInfo;",
            ).and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read ActivityInfo", error))?;
            if activity_info.is_null() { continue; }

            let package_name = string_field(env, &activity_info, "packageName")?;
            let activity_name = string_field(env, &activity_info, "name")?;
            if package_name.is_empty() || activity_name.is_empty() || package_name == OWN_PACKAGE {
                continue;
            }

            let label_object = env.call_method(
                &resolved,
                "loadLabel",
                "(Landroid/content/pm/PackageManager;)Ljava/lang/CharSequence;",
                &[JValue::Object(&package_manager)],
            ).and_then(|value| value.l())
                .map_err(|error| jni_message("Could not load app label", error))?;
            if label_object.is_null() { continue; }
            let label_object = env.call_method(&label_object, "toString", "()Ljava/lang/String;", &[])
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not convert app label", error))?;
            let label_string = JString::from(label_object);
            let label: String = env.get_string(&label_string)
                .map_err(|error| jni_message("Could not decode app label", error))?
                .into();

            let icon_png = env.call_method(
                &resolved,
                "loadIcon",
                "(Landroid/content/pm/PackageManager;)Landroid/graphics/drawable/Drawable;",
                &[JValue::Object(&package_manager)],
            ).and_then(|value| value.l())
                .map_err(|error| jni_message("Could not load app icon", error))
                .and_then(|drawable| drawable_png(env, &drawable, 128))
                .unwrap_or_default();

            apps.push(LauncherApp { label, package_name, activity_name, icon_png });
        }
        sort_apps(&mut apps);
        Ok(apps)
    })
}

/// Obtain the current user wallpaper as a cached PNG background.
pub fn load_wallpaper_png() -> Result<Vec<u8>, String> {
    with_android_context(|env, context| {
        let manager = env.call_static_method(
            "android/app/WallpaperManager",
            "getInstance",
            "(Landroid/content/Context;)Landroid/app/WallpaperManager;",
            &[JValue::Object(context)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not access WallpaperManager", error))?;
        let drawable = env.call_method(
            &manager,
            "getDrawable",
            "()Landroid/graphics/drawable/Drawable;",
            &[],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not read current wallpaper", error))?;
        if drawable.is_null() {
            return Err("Android did not return a wallpaper drawable".to_owned());
        }
        drawable_png(env, &drawable, 1536)
    })
}

/// Private app-data path used for JSON settings persistence.
pub fn files_directory() -> Result<std::path::PathBuf, String> {
    with_android_context(|env, context| {
        let file = env.call_method(context, "getFilesDir", "()Ljava/io/File;", &[])
            .and_then(|value| value.l())
            .map_err(|error| jni_message("Could not resolve app data directory", error))?;
        let path = env.call_method(&file, "getAbsolutePath", "()Ljava/lang/String;", &[])
            .and_then(|value| value.l())
            .map_err(|error| jni_message("Could not resolve app data path", error))?;
        let string = JString::from(path);
        let value: String = env.get_string(&string)
            .map_err(|error| jni_message("Could not decode app data path", error))?
            .into();
        Ok(std::path::PathBuf::from(value))
    })
}

/// Launch an explicit app activity, animating from its measured icon when possible.
pub fn launch_app(
    package_name: &str,
    activity_name: &str,
    source: Option<[f32; 4]>,
) -> Result<(), String> {
    with_android_context(|env, context| {
        let action = env.new_string(MAIN_ACTION)
            .map_err(|error| jni_message("Could not allocate launch action", error))?;
        let action_object: JObject = action.into();
        let intent = env.new_object(
            "android/content/Intent",
            "(Ljava/lang/String;)V",
            &[JValue::Object(&action_object)],
        ).map_err(|error| jni_message("Could not create launch intent", error))?;

        let package = env.new_string(package_name)
            .map_err(|error| jni_message("Could not allocate package name", error))?;
        let package_object: JObject = package.into();
        let activity = env.new_string(activity_name)
            .map_err(|error| jni_message("Could not allocate activity name", error))?;
        let activity_object: JObject = activity.into();
        env.call_method(
            &intent,
            "setClassName",
            "(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;",
            &[JValue::Object(&package_object), JValue::Object(&activity_object)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not target selected app", error))?;
        env.call_method(
            &intent,
            "addFlags",
            "(I)Landroid/content/Intent;",
            &[JValue::Int(FLAG_ACTIVITY_NEW_TASK)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not prepare app launch task", error))?;

        if let Some([left, top, right, bottom]) = source {
            let window = env.call_method(context, "getWindow", "()Landroid/view/Window;", &[])
                .and_then(|value| value.l()).ok();
            let decor = window.as_ref().and_then(|window| {
                env.call_method(window, "getDecorView", "()Landroid/view/View;", &[])
                    .and_then(|value| value.l()).ok()
            });
            if let Some(decor) = decor {
                let options = env.call_static_method(
                    "android/app/ActivityOptions",
                    "makeScaleUpAnimation",
                    "(Landroid/view/View;IIII)Landroid/app/ActivityOptions;",
                    &[
                        JValue::Object(&decor),
                        JValue::Int(left.round() as i32),
                        JValue::Int(top.round() as i32),
                        JValue::Int((right - left).max(1.0).round() as i32),
                        JValue::Int((bottom - top).max(1.0).round() as i32),
                    ],
                ).and_then(|value| value.l()).ok();
                if let Some(options) = options {
                    let bundle = env.call_method(&options, "toBundle", "()Landroid/os/Bundle;", &[])
                        .and_then(|value| value.l()).ok();
                    if let Some(bundle) = bundle {
                        if env.call_method(
                            context,
                            "startActivity",
                            "(Landroid/content/Intent;Landroid/os/Bundle;)V",
                            &[JValue::Object(&intent), JValue::Object(&bundle)],
                        ).is_ok() {
                            return Ok(());
                        }
                    }
                }
            }
        }

        env.call_method(
            context,
            "startActivity",
            "(Landroid/content/Intent;)V",
            &[JValue::Object(&intent)],
        ).map_err(|error| jni_message("Android could not start the selected app", error))?;
        Ok(())
    })
}

/// Open Android's HOME-role consent prompt. The user decides whether to grant it.
pub fn request_home_role() -> Result<(), String> {
    with_android_context(|env, context| {
        let service = env.new_string("role")
            .map_err(|error| jni_message("Could not create RoleManager service key", error))?;
        let service_object: JObject = service.into();
        let manager = env.call_method(
            context,
            "getSystemService",
            "(Ljava/lang/String;)Ljava/lang/Object;",
            &[JValue::Object(&service_object)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not access RoleManager", error))?;
        let role = env.new_string("android.app.role.HOME")
            .map_err(|error| jni_message("Could not create HOME role key", error))?;
        let role_object: JObject = role.into();
        let available = env.call_method(
            &manager,
            "isRoleAvailable",
            "(Ljava/lang/String;)Z",
            &[JValue::Object(&role_object)],
        ).and_then(|value| value.z())
            .map_err(|error| jni_message("Could not check HOME role availability", error))?;
        if !available {
            return Err("Bu Android sürümü HOME rolü isteğini desteklemiyor".to_owned());
        }
        let request = env.call_method(
            &manager,
            "createRequestRoleIntent",
            "(Ljava/lang/String;)Landroid/content/Intent;",
            &[JValue::Object(&role_object)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not create HOME role request", error))?;
        env.call_method(
            context,
            "startActivity",
            "(Landroid/content/Intent;)V",
            &[JValue::Object(&request)],
        ).map_err(|error| jni_message("Could not open HOME role consent", error))?;
        Ok(())
    })
}

/// Small native haptic acknowledgement for drag/drop, folder and mode actions.
pub fn haptic_click() {
    let _ = with_android_context(|env, context| {
        let key = env.new_string("vibrator")
            .map_err(|error| jni_message("Could not create vibrator service key", error))?;
        let key_object: JObject = key.into();
        let service = env.call_method(
            context,
            "getSystemService",
            "(Ljava/lang/String;)Ljava/lang/Object;",
            &[JValue::Object(&key_object)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not access vibrator", error))?;
        let effect = env.call_static_method(
            "android/os/VibrationEffect",
            "createPredefined",
            "(I)Landroid/os/VibrationEffect;",
            &[JValue::Int(0)],
        ).and_then(|value| value.l())
            .map_err(|error| jni_message("Could not create haptic effect", error))?;
        env.call_method(
            &service,
            "vibrate",
            "(Landroid/os/VibrationEffect;)V",
            &[JValue::Object(&effect)],
        ).map_err(|error| jni_message("Could not play haptic effect", error))?;
        Ok(())
    });
}
