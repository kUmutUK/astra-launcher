mod android;

pub use android::AndroidPlatform;

pub trait LauncherPlatform: Send + Sync {
    fn load_apps(&self) -> Result<Vec<crate::domain::AppInfo>, String>;
    fn is_home_role_held(&self) -> Result<bool, String>;
    fn request_home_role(&self) -> Result<(), String>;
    fn launch_app(&self, key: &str, source_bounds: Option<[f32; 4]>) -> Result<(), String>;
    fn load_settings(&self) -> Result<crate::domain::LauncherSettings, String>;
    fn save_settings(&self, settings: &crate::domain::LauncherSettings) -> Result<(), String>;
}
