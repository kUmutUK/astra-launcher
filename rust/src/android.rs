//! Android PackageManager bridge. App logic remains in Rust.

use jni::{
    JavaVM,
    objects::{JObject, JString, JValue},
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

    // ndk-context owns this global reference. Create a local reference for this
    // call and prevent JObject from deleting the global reference on drop.
    let global_context = unsafe { JObject::from_raw(android.context() as jobject) };
    let context = env
        .new_local_ref(&global_context)
        .map_err(|error| jni_message("Could not read Android Context", error))?;
    std::mem::forget(global_context);

    operation(&mut env, &context)
}

/// Query activities visible through the MAIN/LAUNCHER manifest query.
pub fn load_launcher_apps() -> Result<Vec<LauncherApp>, String> {
    with_android_context(|env, context| {
        let package_manager = env
            .call_method(
                context,
                "getPackageManager",
                "()Landroid/content/pm/PackageManager;",
                &[],
            )
            .and_then(|value| value.l())
            .map_err(|error| jni_message("PackageManager lookup failed", error))?;

        let action = env
            .new_string(MAIN_ACTION)
            .map_err(|error| jni_message("Could not allocate launcher action", error))?;
        let action_object: JObject = action.into();
        let intent = env
            .new_object(
                "android/content/Intent",
                "(Ljava/lang/String;)V",
                &[JValue::Object(&action_object)],
            )
            .map_err(|error| jni_message("Could not create launcher query", error))?;

        let category = env
            .new_string(LAUNCHER_CATEGORY)
            .map_err(|error| jni_message("Could not allocate launcher category", error))?;
        let category_object: JObject = category.into();
        env.call_method(
            &intent,
            "addCategory",
            "(Ljava/lang/String;)Landroid/content/Intent;",
            &[JValue::Object(&category_object)],
        )
        .and_then(|value| value.l())
        .map_err(|error| jni_message("Could not configure launcher query", error))?;

        let results = env
            .call_method(
                &package_manager,
                "queryIntentActivities",
                "(Landroid/content/Intent;I)Ljava/util/List;",
                &[JValue::Object(&intent), JValue::Int(0)],
            )
            .and_then(|value| value.l())
            .map_err(|error| jni_message("Launcher activity query failed", error))?;

        let count = env
            .call_method(&results, "size", "()I", &[])
            .and_then(|value| value.i())
            .map_err(|error| jni_message("Could not read launcher query size", error))?;

        let mut apps = Vec::with_capacity(count.max(0) as usize);
        for index in 0..count {
            let resolved = env
                .call_method(
                    &results,
                    "get",
                    "(I)Ljava/lang/Object;",
                    &[JValue::Int(index)],
                )
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read launcher query item", error))?;

            let activity_info = env
                .get_field(
                    &resolved,
                    "activityInfo",
                    "Landroid/content/pm/ActivityInfo;",
                )
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read ActivityInfo", error))?;
            if activity_info.is_null() {
                continue;
            }

            let package_object = env
                .get_field(&activity_info, "packageName", "Ljava/lang/String;")
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read app package name", error))?;
            let package_string = JString::from(package_object);
            let package_name: String = env
                .get_string(&package_string)
                .map_err(|error| jni_message("Could not decode app package name", error))?
                .into();
            if package_name == OWN_PACKAGE {
                continue;
            }

            let activity_object = env
                .get_field(&activity_info, "name", "Ljava/lang/String;")
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not read activity class name", error))?;
            let activity_string = JString::from(activity_object);
            let activity_name: String = env
                .get_string(&activity_string)
                .map_err(|error| jni_message("Could not decode activity class name", error))?
                .into();

            let label_object = env
                .call_method(
                    &resolved,
                    "loadLabel",
                    "(Landroid/content/pm/PackageManager;)Ljava/lang/CharSequence;",
                    &[JValue::Object(&package_manager)],
                )
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not load app label", error))?;
            if label_object.is_null() {
                continue;
            }

            let label_string_object = env
                .call_method(&label_object, "toString", "()Ljava/lang/String;", &[])
                .and_then(|value| value.l())
                .map_err(|error| jni_message("Could not convert app label", error))?;
            let label_string = JString::from(label_string_object);
            let label: String = env
                .get_string(&label_string)
                .map_err(|error| jni_message("Could not decode app label", error))?
                .into();

            apps.push(LauncherApp {
                label,
                package_name,
                activity_name,
            });
        }

        sort_apps(&mut apps);
        Ok(apps)
    })
}

/// Launch a selected activity through Android's normal task manager.
pub fn launch_app(package_name: &str, activity_name: &str) -> Result<(), String> {
    with_android_context(|env, context| {
        let action = env
            .new_string(MAIN_ACTION)
            .map_err(|error| jni_message("Could not allocate launch action", error))?;
        let action_object: JObject = action.into();
        let intent = env
            .new_object(
                "android/content/Intent",
                "(Ljava/lang/String;)V",
                &[JValue::Object(&action_object)],
            )
            .map_err(|error| jni_message("Could not create launch intent", error))?;

        let package = env
            .new_string(package_name)
            .map_err(|error| jni_message("Could not allocate package name", error))?;
        let package_object: JObject = package.into();
        let activity = env
            .new_string(activity_name)
            .map_err(|error| jni_message("Could not allocate activity name", error))?;
        let activity_object: JObject = activity.into();

        env.call_method(
            &intent,
            "setClassName",
            "(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;",
            &[
                JValue::Object(&package_object),
                JValue::Object(&activity_object),
            ],
        )
        .and_then(|value| value.l())
        .map_err(|error| jni_message("Could not target selected app", error))?;

        env.call_method(
            &intent,
            "addFlags",
            "(I)Landroid/content/Intent;",
            &[JValue::Int(FLAG_ACTIVITY_NEW_TASK)],
        )
        .and_then(|value| value.l())
        .map_err(|error| jni_message("Could not prepare app launch task", error))?;

        env.call_method(
            context,
            "startActivity",
            "(Landroid/content/Intent;)V",
            &[JValue::Object(&intent)],
        )
        .map_err(|error| jni_message("Android could not start the selected app", error))?;

        Ok(())
    })
}
