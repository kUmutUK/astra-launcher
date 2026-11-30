//! Native Rust entry point for Astra Launcher.

pub mod catalog;

#[cfg(target_os = "android")]
mod android;

#[cfg(target_os = "android")]
mod launcher;

#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
fn android_main(app: winit::platform::android::activity::AndroidApp) {
    android_logger::init_once(
        android_logger::Config::default().with_max_level(log::LevelFilter::Info),
    );

    let options = eframe::NativeOptions {
        android_app: Some(app),
        renderer: eframe::Renderer::Glow,
        viewport: eframe::egui::ViewportBuilder::default()
            .with_title("Astra Launcher")
            .with_fullscreen(true),
        ..Default::default()
    };

    if let Err(error) = eframe::run_native(
        "Astra Launcher",
        options,
        Box::new(|creation_context| {
            Ok(Box::new(launcher::AstraApp::new(&creation_context.egui_ctx)))
        }),
    ) {
        log::error!("Astra native UI stopped: {error}");
    }
}
