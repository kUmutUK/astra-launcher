mod domain;

#[cfg(target_os = "android")]
mod platform;
#[cfg(target_os = "android")]
mod ui;

#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
pub fn android_main(app: winit::platform::android::activity::AndroidApp) {
    use std::sync::Arc;

    use eframe::egui;
    use log::LevelFilter;

    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(LevelFilter::Info)
            .with_tag("AstraLauncher"),
    );
    log::info!("Astra Launcher 0.19.0-dev: Rust/egui runtime");

    let platform: Arc<dyn platform::LauncherPlatform> =
        Arc::new(platform::AndroidPlatform::new(app.clone()));
    let options = eframe::NativeOptions {
        android_app: Some(app),
        renderer: eframe::Renderer::Glow,
        viewport: egui::ViewportBuilder::default().with_fullscreen(true),
        ..Default::default()
    };

    if let Err(error) = eframe::run_native(
        "Astra Launcher",
        options,
        Box::new(move |creation| {
            Ok(Box::new(ui::AstraLauncher::new(
                creation,
                Arc::clone(&platform),
            )))
        }),
    ) {
        log::error!("Astra launcher exited with an error: {error}");
    }
}

#[cfg(test)]
mod tests {
    use crate::domain::*;

    #[test]
    fn launcher_rules_use_a_stable_application_key() {
        let app = AppInfo {
            key: "com.example/.MainActivity".to_owned(),
            label: "Example".to_owned(),
            icon_rgba: vec![0; ICON_SIZE * ICON_SIZE * 4],
        };
        assert!(matches_app_query(&app, "example"));
    }
}
