//! Full Rust home-screen UI and interaction state.

use std::{
    fs,
    path::PathBuf,
    time::{Duration, Instant},
};

use chrono::{Datelike, Local, Timelike};
use eframe::egui::{
    self, Align, Align2, Button, Color32, ComboBox, FontId, Grid, Id, Layout,
    Order, Pos2, Rect, RichText, ScrollArea, Sense, Stroke, TextEdit, TextureHandle,
    TextureOptions, Vec2,
};

use crate::android;
use crate::catalog::{
    HOME_FOLDER_ITEM_PREFIX, LauncherApp, LauncherMode, LauncherSettings, ToggleResult,
    entrance_delay_ms, greeting_for_hour, home_folder_item_key, matching_indices,
    split_fold, split_home_pages, split_into_large_folders,
};

const BG: Color32 = Color32::from_rgb(17, 23, 33);
const SURFACE: Color32 = Color32::from_rgb(27, 32, 43);
const RAISED: Color32 = Color32::from_rgb(37, 44, 57);
const TEXT: Color32 = Color32::from_rgb(240, 242, 247);
const MUTED: Color32 = Color32::from_rgb(160, 169, 186);
const TEAL: Color32 = Color32::from_rgb(118, 196, 215);
const ROSE: Color32 = Color32::from_rgb(234, 178, 194);
const GOLD: Color32 = Color32::from_rgb(226, 184, 107);
fn glass() -> Color32 {
    Color32::from_rgba_unmultiplied(27, 32, 43, 222)
}

fn glass_edge() -> Color32 {
    Color32::from_rgba_unmultiplied(118, 196, 215, 80)
}
const TILE_HEIGHT: f32 = 82.0;
const TILE_ICON: f32 = 52.0;
const FAVORITE_LIMIT: usize = 5;

struct AppEntry {
    app: LauncherApp,
    icon: Option<TextureHandle>,
}

impl AppEntry {
    fn key(&self) -> String {
        self.app.component_key()
    }
}

#[derive(Clone)]
enum TileAction {
    Launch(String, Option<[f32; 4]>),
    ToggleFavorite(String),
    MoveFavorite(String, i32),
    TogglePinned(String),
    ToggleLargeFolder(String),
    RemoveFromHomeFolder(String, String),
    RemoveFromLargeFolder(String),
}

#[derive(Clone)]
enum PendingDrop {
    Reorder { source: String, target: String, after: bool },
    CreateFolder { source: String, target: String },
    AddToFolder { source: String, folder_id: String },
}

#[derive(Clone, Copy)]
struct TileFlags<'a> {
    favorite: bool,
    pinned: bool,
    in_large_folder: bool,
    home_folder_id: Option<&'a str>,
    show_pin: bool,
    draggable: bool,
}

pub struct AstraApp {
    entries: Vec<AppEntry>,
    wallpaper: Option<TextureHandle>,
    settings: LauncherSettings,
    settings_path: Option<PathBuf>,
    query: String,
    drawer_open: bool,
    drawer_progress: f32,
    drawer_opened_at: Option<Instant>,
    page: usize,
    page_count: usize,
    page_turn_progress: f32,
    page_turn_started: Option<Instant>,
    page_turn_direction: f32,
    open_folder: Option<String>,
    rename_home_folder: Option<(String, String)>,
    rename_large_folder: Option<(usize, String)>,
    show_settings: bool,
    focus_search: bool,
    dragging: Option<String>,
    drag_target: Option<String>,
    drag_target_rect: Option<Rect>,
    drag_position: Option<Pos2>,
    drag_drop: Option<PendingDrop>,
    swipe_delta: Vec2,
    status: String,
    last_refresh: Instant,
    last_save: Instant,
    last_frame: Instant,
    last_clock_minute: i64,
    home_wave_started: Option<Instant>,
    home_presence: f32,
    wallpaper_error: Option<String>,
}

impl AstraApp {
    pub fn new(ctx: &egui::Context) -> Self {
        let settings_path = android::files_directory()
            .ok()
            .map(|directory| directory.join("astra-launcher-settings.json"));
        let mut settings = settings_path.as_ref()
            .and_then(|path| fs::read(path).ok())
            .and_then(|bytes| serde_json::from_slice::<LauncherSettings>(&bytes).ok())
            .unwrap_or_default();

        let apps = android::load_launcher_apps().unwrap_or_else(|error| {
            log::error!("Unable to enumerate Android launcher apps: {error}");
            Vec::new()
        });
        settings.reconcile(&apps);
        let entries = load_entries(ctx, apps);

        let (wallpaper, wallpaper_error) = match android::load_wallpaper_png() {
            Ok(bytes) => (decode_texture(ctx, "astra-wallpaper", &bytes), None),
            Err(error) => {
                log::warn!("Wallpaper could not be loaded: {error}");
                (None, Some(error))
            }
        };

        let now = Instant::now();
        let mut app = Self {
            entries,
            wallpaper,
            settings,
            settings_path,
            query: String::new(),
            drawer_open: false,
            drawer_progress: 0.0,
            drawer_opened_at: None,
            page: 0,
            page_count: 1,
            page_turn_progress: 1.0,
            page_turn_started: None,
            page_turn_direction: 1.0,
            open_folder: None,
            rename_home_folder: None,
            rename_large_folder: None,
            show_settings: false,
            focus_search: false,
            dragging: None,
            drag_target: None,
            drag_target_rect: None,
            drag_position: None,
            drag_drop: None,
            swipe_delta: Vec2::ZERO,
            status: "Astra Rust hazır".to_owned(),
            last_refresh: now,
            last_save: now,
            last_frame: now,
            last_clock_minute: -1,
            home_wave_started: None,
            home_presence: 1.0,
            wallpaper_error,
        };
        app.update_page_count();
        app.save_settings();
        app
    }

    fn save_settings(&mut self) {
        let Some(path) = self.settings_path.as_ref() else {
            return;
        };
        if let Some(parent) = path.parent() {
            if let Err(error) = fs::create_dir_all(parent) {
                self.status = format!("Ayar klasörü oluşturulamadı: {error}");
                return;
            }
        }
        let temporary = path.with_extension("json.tmp");
        match serde_json::to_vec_pretty(&self.settings) {
            Ok(bytes) => {
                if let Err(error) = fs::write(&temporary, bytes).and_then(|_| fs::rename(&temporary, path)) {
                    self.status = format!("Ayarlar kaydedilemedi: {error}");
                } else {
                    self.last_save = Instant::now();
                }
            }
            Err(error) => self.status = format!("Ayarlar kodlanamadı: {error}"),
        }
    }

    fn update_page_count(&mut self) {
        let keys = self.settings.desktop_keys_from_source(&self.entries.iter().map(AppEntry::key).collect::<Vec<_>>());
        let pages = split_home_pages(&keys, self.settings.first_page_capacity());
        self.page_count = pages.len().max(1);
        self.page = self.page.min(self.page_count.saturating_sub(1));
    }

    fn app_by_key(&self, key: &str) -> Option<&AppEntry> {
        self.entries.iter().find(|entry| entry.key() == key)
    }

    fn refresh(&mut self, ctx: &egui::Context) {
        match android::load_launcher_apps() {
            Ok(apps) => {
                self.settings.reconcile(&apps);
                self.entries = load_entries(ctx, apps);
                self.update_page_count();
                self.status = format!("{} uygulama yenilendi", self.entries.len());
                self.last_refresh = Instant::now();
                self.save_settings();
            }
            Err(error) => {
                self.status = format!("Uygulamalar yenilenemedi: {error}");
                log::warn!("Launcher app refresh failed: {error}");
            }
        }
    }

    fn persist_after_change(&mut self) {
        self.update_page_count();
        self.save_settings();
    }

    fn open_drawer(&mut self, focus_search: bool) {
        if !self.drawer_open {
            self.drawer_open = true;
            self.drawer_opened_at = Some(Instant::now());
        }
        self.focus_search = focus_search;
        self.query.clear();
        self.open_folder = None;
        android::haptic_click();
    }

    fn close_drawer(&mut self) {
        self.drawer_open = false;
        self.query.clear();
        self.focus_search = false;
        android::haptic_click();
    }

    fn start_page_turn(&mut self, direction: f32) {
        let next = if direction > 0.0 {
            (self.page + 1).min(self.page_count.saturating_sub(1))
        } else {
            self.page.saturating_sub(1)
        };
        if next != self.page {
            self.page = next;
            self.page_turn_progress = 0.0;
            self.page_turn_direction = direction.signum();
            self.page_turn_started = Some(Instant::now());
        }
    }

    fn update_animation_state(&mut self, ctx: &egui::Context, now: Instant) {
        let dt = ctx.input(|input| input.stable_dt).clamp(0.001, 0.05);
        let target = if self.drawer_open { 1.0 } else { 0.0 };
        let previous = self.drawer_progress;
        let blend = 1.0 - (-dt * 12.0).exp();
        self.drawer_progress += (target - self.drawer_progress) * blend;
        if (self.drawer_progress - target).abs() < 0.002 {
            self.drawer_progress = target;
        }
        if (previous - self.drawer_progress).abs() > 0.0005 {
            ctx.request_repaint();
        }

        if self.page_turn_progress < 1.0 {
            let elapsed = self.page_turn_started
                .map(|start| now.saturating_duration_since(start).as_secs_f32())
                .unwrap_or(1.0);
            self.page_turn_progress = (elapsed / 0.42).clamp(0.0, 1.0);
            if self.page_turn_progress < 1.0 {
                ctx.request_repaint();
            } else {
                self.page_turn_started = None;
            }
        }

        if let Some(started) = self.home_wave_started {
            let elapsed = now.saturating_duration_since(started).as_secs_f32();
            self.home_presence = (elapsed / 0.36).clamp(0.0, 1.0);
            if self.home_presence < 1.0 {
                ctx.request_repaint();
            } else {
                self.home_wave_started = None;
            }
        }
    }

    fn handle_back(&mut self, ctx: &egui::Context) {
        if !ctx.input(|input| input.key_pressed(egui::Key::Escape) || input.key_pressed(egui::Key::Backspace)) {
            return;
        }
        if self.rename_home_folder.is_some() {
            self.rename_home_folder = None;
        } else if self.rename_large_folder.is_some() {
            self.rename_large_folder = None;
        } else if self.open_folder.is_some() {
            self.open_folder = None;
        } else if self.show_settings {
            self.show_settings = false;
        } else if !self.query.is_empty() {
            self.query.clear();
        } else if self.drawer_open {
            self.close_drawer();
        }
    }

    fn handle_swipe(&mut self, ctx: &egui::Context) {
        if self.dragging.is_some() {
            return;
        }
        let (delta, down, released) = ctx.input(|input| (
            input.pointer.delta(),
            input.pointer.primary_down(),
            input.pointer.button_released(egui::PointerButton::Primary),
        ));
        if down {
            self.swipe_delta += delta;
            if self.drawer_open && self.swipe_delta.y > 48.0 && self.swipe_delta.y.abs() > self.swipe_delta.x.abs() * 1.15 {
                self.close_drawer();
                self.swipe_delta = Vec2::ZERO;
            } else if !self.drawer_open && self.swipe_delta.y < -48.0 && self.swipe_delta.y.abs() > self.swipe_delta.x.abs() * 1.15 {
                self.open_drawer(false);
                self.swipe_delta = Vec2::ZERO;
            }
        } else if released {
            if !self.drawer_open && self.swipe_delta.x.abs() > 50.0 && self.swipe_delta.x.abs() > self.swipe_delta.y.abs() * 1.2 {
                self.start_page_turn(if self.swipe_delta.x < 0.0 { 1.0 } else { -1.0 });
            }
            self.swipe_delta = Vec2::ZERO;
        }
    }

    fn apply_tile_action(&mut self, action: TileAction) {
        match action {
            TileAction::Launch(key, bounds) => {
                if let Some(entry) = self.app_by_key(&key) {
                    let label = entry.app.label.clone();
                    let package_name = entry.app.package_name.clone();
                    let activity_name = entry.app.activity_name.clone();
                    self.status = format!("Açılıyor: {label}");
                    if let Err(error) = android::launch_app(&package_name, &activity_name, bounds) {
                        self.status = format!("{label} açılamadı: {error}");
                    } else {
                        self.drawer_open = false;
                        self.query.clear();
                        self.home_presence = 0.0;
                        self.home_wave_started = Some(Instant::now());
                    }
                }
            }
            TileAction::ToggleFavorite(key) => {
                let label = self.app_by_key(&key).map(|entry| entry.app.label.clone()).unwrap_or_default();
                match self.settings.toggle_favorite(&key) {
                    ToggleResult::Added => self.status = format!("{label} dock'a eklendi"),
                    ToggleResult::Removed => self.status = format!("{label} dock'tan kaldırıldı"),
                    ToggleResult::LimitReached => self.status = format!("Favori dock en fazla {FAVORITE_LIMIT} uygulama tutabilir"),
                }
                self.persist_after_change();
            }
            TileAction::MoveFavorite(key, offset) => {
                self.settings.move_favorite(&key, offset);
                self.status = "Favori dock sırası güncellendi".to_owned();
                self.persist_after_change();
            }
            TileAction::TogglePinned(key) => {
                let label = self.app_by_key(&key).map(|entry| entry.app.label.clone()).unwrap_or_default();
                match self.settings.toggle_pinned(&key) {
                    ToggleResult::Added => self.status = format!("{label} ana ekrana sabitlendi"),
                    ToggleResult::Removed => self.status = format!("{label} ana ekrandan kaldırıldı"),
                    ToggleResult::LimitReached => self.status = "Ana ekranda en fazla 48 kısayol olabilir".to_owned(),
                }
                self.persist_after_change();
            }
            TileAction::ToggleLargeFolder(key) => {
                let label = self.app_by_key(&key).map(|entry| entry.app.label.clone()).unwrap_or_default();
                match self.settings.toggle_large_folder(&key) {
                    ToggleResult::Added => self.status = format!("{label} büyük klasöre eklendi"),
                    ToggleResult::Removed => self.status = format!("{label} büyük klasörden çıkarıldı"),
                    ToggleResult::LimitReached => self.status = "Büyük klasörler toplam 18 uygulama tutabilir".to_owned(),
                }
                self.persist_after_change();
            }
            TileAction::RemoveFromHomeFolder(key, folder_id) => {
                self.settings.remove_from_home_folder(&key, &folder_id);
                self.status = "Uygulama klasörden çıkarıldı".to_owned();
                self.persist_after_change();
            }
            TileAction::RemoveFromLargeFolder(key) => {
                self.settings.toggle_large_folder(&key);
                self.status = "Uygulama büyük klasörden çıkarıldı".to_owned();
                self.persist_after_change();
            }
        }
    }

    fn complete_drag(&mut self) {
        let (Some(source), Some(target)) = (self.dragging.take(), self.drag_target.take()) else {
            self.drag_position = None;
            return;
        };
        if source == target {
            self.drag_position = None;
            return;
        }

        let target_rect = self.drag_target_rect.take();
        let next = if let Some(folder_id) = target.strip_prefix(HOME_FOLDER_ITEM_PREFIX) {
            PendingDrop::AddToFolder { source, folder_id: folder_id.to_owned() }
        } else if let (Some(position), Some(rect)) = (self.drag_position, target_rect) {
            let centered = (position.x - rect.center().x).abs() <= rect.width() * 0.23
                && (position.y - rect.center().y).abs() <= rect.height() * 0.23;
            if centered {
                PendingDrop::CreateFolder { source, target }
            } else {
                let after = position.y > rect.center().y
                    || ((position.y - rect.center().y).abs() <= rect.height() * 0.18 && position.x > rect.center().x);
                PendingDrop::Reorder { source, target, after }
            }
        } else {
            PendingDrop::Reorder { source, target, after: true }
        };

        match next {
            PendingDrop::AddToFolder { source, folder_id } => {
                if self.settings.add_to_home_folder(&source, &folder_id) {
                    self.status = "Uygulama klasöre eklendi".to_owned();
                    android::haptic_click();
                }
            }
            PendingDrop::CreateFolder { source, target } => {
                if self.settings.create_home_folder(&source, &target) {
                    self.status = "Yeni klasör oluşturuldu".to_owned();
                    android::haptic_click();
                }
            }
            PendingDrop::Reorder { source, target, after } => {
                if self.settings.move_home_item(&source, &target, after) {
                    self.status = "Ana ekran sırası güncellendi".to_owned();
                    android::haptic_click();
                }
            }
        }
        self.drag_position = None;
        self.drag_target_rect = None;
        self.persist_after_change();
    }

    fn draw_wallpaper(&self, ui: &egui::Ui, rect: Rect) {
        if let Some(texture) = &self.wallpaper {
            ui.painter().image(
                texture.id(),
                rect,
                Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)),
                Color32::from_white_alpha(112),
            );
        }
        ui.painter().rect_filled(rect, egui::CornerRadius::ZERO, Color32::from_rgba_unmultiplied(10, 15, 23, 166));
        let accent_a = Rect::from_min_size(rect.left_top() + Vec2::new(rect.width() * 0.58, 18.0), Vec2::new(180.0, 180.0));
        ui.painter().circle_filled(accent_a.center(), 104.0, Color32::from_rgba_unmultiplied(60, 155, 170, 28));
        let accent_b = Rect::from_min_size(rect.left_bottom() + Vec2::new(0.0, -190.0), Vec2::new(190.0, 190.0));
        ui.painter().circle_filled(accent_b.center(), 100.0, Color32::from_rgba_unmultiplied(195, 125, 145, 24));
    }

    fn draw_home(&mut self, ui: &mut egui::Ui, ctx: &egui::Context) {
        let screen = ui.max_rect();
        let footer_height = 142.0_f32.min(screen.height() * 0.28);
        let header_height = 22.0;
        let content_rect = Rect::from_min_max(
            Pos2::new(screen.left() + 14.0, screen.top() + 26.0 + header_height),
            Pos2::new(screen.right() - 14.0, screen.bottom() - footer_height),
        );
        let footer_rect = Rect::from_min_max(
            Pos2::new(screen.left() + 14.0, screen.bottom() - footer_height + 2.0),
            Pos2::new(screen.right() - 14.0, screen.bottom() - 8.0),
        );

        ui.painter().text(
            Pos2::new(screen.left() + 18.0, screen.top() + 8.0),
            Align2::LEFT_TOP,
            "ASTRA",
            FontId::proportional(13.0),
            Color32::from_white_alpha(180),
        );

        let all_keys = self.entries.iter().map(AppEntry::key).collect::<Vec<_>>();
        let desktop_keys = self.settings.desktop_keys_from_source(&all_keys);
        let pages = split_home_pages(&desktop_keys, self.settings.first_page_capacity());
        let page_items = pages.get(self.page).cloned().unwrap_or_default();
        let indices = page_items.iter().filter_map(|key| self.entries.iter().position(|entry| entry.key() == *key)).collect::<Vec<_>>();
        self.page_count = pages.len().max(1);

        ui.scope_builder(egui::UiBuilder::new().max_rect(content_rect), |ui| {
            ui.set_clip_rect(content_rect);
            if self.page == 0 {
                self.draw_service_cards(ui);
                if !self.settings.home.folders.is_empty() {
                    self.draw_home_folders(ui, ctx);
                }
                if !self.settings.large_folder_apps.is_empty() {
                    self.draw_large_folders(ui, ctx);
                }
            }

            if indices.is_empty() && self.page == 0
                && self.settings.home.folders.is_empty()
                && self.settings.large_folder_apps.is_empty() {
                ui.add_space(12.0);
                ui.vertical_centered(|ui| {
                    ui.add_space(15.0);
                    ui.label(RichText::new("UYGULAMA EKLE").color(TEXT).strong());
                    ui.label(RichText::new("Çekmeceyi açıp bir uygulamaya basılı tutarak ana ekrana sabitle").size(11.0).color(MUTED));
                    if ui.add_sized([160.0, 38.0], Button::new("Uygulamaları aç")).clicked() {
                        self.open_drawer(false);
                    }
                });
            } else {
                if self.page == 0 {
                    self.draw_app_grid(ui, ctx, &indices, false, Some(self.page));
                } else {
                    ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
                        self.draw_app_grid(ui, ctx, &indices, false, Some(self.page));
                    });
                }
            }
        });

        ui.scope_builder(egui::UiBuilder::new().max_rect(footer_rect), |ui| {
            self.draw_footer(ui, ctx);
        });

        if self.dragging.is_some() {
            if let (Some(key), Some(position)) = (&self.dragging, self.drag_position) {
                if let Some(entry) = self.app_by_key(key) {
                    if let Some(texture) = &entry.icon {
                        let rect = Rect::from_center_size(position, Vec2::splat(68.0));
                        ui.painter().image(texture.id(), rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::WHITE);
                    }
                }
            }
        }
    }

    fn draw_service_cards(&mut self, ui: &mut egui::Ui) {
        let now = Local::now();
        let month_names = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"];
        let weekday_names = ["Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"];
        let time = now.format("%H:%M").to_string();
        let date = format!("{} {}", now.day(), month_names[(now.month0()) as usize]);
        let weekday = weekday_names[now.weekday().num_days_from_monday() as usize];
        let greeting = greeting_for_hour(now.hour());

        ui.horizontal(|ui| {
            let width = ((ui.available_width() - 12.0) / 2.0).max(110.0);
            draw_card(ui, Vec2::new(width, 132.0), |ui| {
                ui.vertical(|ui| {
                    ui.horizontal(|ui| {
                        ui.colored_label(TEAL, "●");
                        ui.label(RichText::new(greeting).size(10.0).strong().color(MUTED));
                        ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                            ui.label(RichText::new("YEREL SAAT").size(8.0).color(MUTED));
                        });
                    });
                    ui.add_space(12.0);
                    ui.label(RichText::new(time).size(39.0).monospace().color(TEAL));
                    ui.label(RichText::new(date).size(12.0).strong().color(TEXT));
                });
            });
            ui.add_space(10.0);
            draw_card(ui, Vec2::new(width, 132.0), |ui| {
                ui.vertical(|ui| {
                    ui.label(RichText::new(weekday.to_uppercase()).size(11.0).strong().color(ROSE));
                    ui.add_space(1.0);
                    ui.label(RichText::new(now.day().to_string()).size(52.0).monospace().color(TEXT));
                    ui.label(RichText::new(month_names[now.month0() as usize]).size(12.0).color(MUTED));
                });
            });
        });
        ui.add_space(8.0);
    }

    fn draw_home_folders(&mut self, ui: &mut egui::Ui, _ctx: &egui::Context) {
        let folders = self.settings.home.folders.clone();
        let mut folder_to_open = None;
        let mut rename = None;
        ScrollArea::horizontal().auto_shrink([false, true]).show(ui, |ui| {
            ui.horizontal(|ui| {
                for folder in &folders {
                    let (rect, response) = ui.allocate_exact_size(Vec2::new(82.0, 82.0), Sense::click());
                    ui.painter().rect_filled(rect.shrink(2.0), egui::CornerRadius::same(18), glass());
                    let preview = folder.app_keys.iter().take(4).collect::<Vec<_>>();
                    for (index, key) in preview.iter().enumerate() {
                        let x = rect.left() + 9.0 + (index % 2) as f32 * 32.0;
                        let y = rect.top() + 8.0 + (index / 2) as f32 * 30.0;
                        if let Some(entry) = self.app_by_key(key) {
                            if let Some(texture) = &entry.icon {
                                let image_rect = Rect::from_min_size(Pos2::new(x, y), Vec2::splat(27.0));
                                ui.painter().image(texture.id(), image_rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::WHITE);
                            }
                        }
                    }
                    ui.painter().text(rect.center_bottom() - Vec2::new(0.0, 8.0), Align2::CENTER_BOTTOM, &folder.name, FontId::proportional(10.0), TEXT);
                    if response.clicked() {
                        folder_to_open = Some(folder.id.clone());
                    }
                    response.context_menu(|ui| {
                        if ui.button("Klasör adını değiştir").clicked() {
                            rename = Some((folder.id.clone(), folder.name.clone()));
                            ui.close();
                        }
                    });
                    if self.dragging.is_some() && response.hovered() {
                        self.drag_target = Some(home_folder_item_key(&folder.id));
                        self.drag_target_rect = Some(rect);
                        self.drag_position = ui.ctx().input(|input| input.pointer.interact_pos());
                    }
                }
            });
        });
        if let Some(folder_id) = folder_to_open { self.open_folder = Some(folder_id); }
        if let Some(value) = rename { self.rename_home_folder = Some(value); }
    }

    fn draw_large_folders(&mut self, ui: &mut egui::Ui, _ctx: &egui::Context) {
        let apps = self.settings.large_folder_apps.clone();
        let groups = split_into_large_folders(&apps);
        ui.horizontal(|ui| {
            let width = ((ui.available_width() - 12.0) / 2.0).max(120.0);
            for folder_index in 0..2 {
                let keys = groups.get(folder_index).cloned().unwrap_or_default();
                let name = self.settings.large_folder_names[folder_index].clone();
                draw_card(ui, Vec2::new(width, 120.0), |ui| {
                    ui.horizontal(|ui| {
                        ui.label(RichText::new(name.clone()).size(11.0).strong().color(TEXT));
                        if ui.small_button("✎").clicked() {
                            self.rename_large_folder = Some((folder_index, name.clone()));
                        }
                    });
                    ui.add_space(4.0);
                    Grid::new(("large-folder-grid", folder_index)).num_columns(3).spacing(Vec2::new(5.0, 4.0)).show(ui, |ui| {
                        for (position, key) in keys.iter().enumerate() {
                            let entry = self.entries.iter().find(|entry| entry.key() == *key);
                            if let Some(entry) = entry {
                                let (rect, response) = ui.allocate_exact_size(Vec2::splat(29.0), Sense::click());
                                if let Some(texture) = &entry.icon {
                                    ui.painter().image(texture.id(), rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::WHITE);
                                } else {
                                    ui.painter().rect_filled(rect, egui::CornerRadius::same(8), RAISED);
                                    ui.painter().text(rect.center(), Align2::CENTER_CENTER, entry.app.label.chars().next().unwrap_or('•').to_string(), FontId::proportional(13.0), TEXT);
                                }
                                if response.clicked() {
                                    let _ = android::launch_app(&entry.app.package_name, &entry.app.activity_name, Some([rect.left(), rect.top(), rect.right(), rect.bottom()]));
                                }
                                response.context_menu(|ui| {
                                    if ui.button("Klasörden çıkar").clicked() {
                                        self.settings.toggle_large_folder(key);
                                        self.persist_after_change();
                                        ui.close();
                                    }
                                });
                            } else {
                                ui.allocate_space(Vec2::splat(29.0));
                            }
                            if (position + 1) % 3 == 0 { ui.end_row(); }
                        }
                    });
                });
                if folder_index == 0 { ui.add_space(8.0); }
            }
        });
        ui.add_space(7.0);
    }

    fn draw_app_grid(&mut self, ui: &mut egui::Ui, ctx: &egui::Context, indices: &[usize], in_drawer: bool, page: Option<usize>) {
        let columns = ((ui.available_width() + 8.0) / 84.0).floor().clamp(3.0, 5.0) as usize;
        let tile_width = ((ui.available_width() - (columns as f32 - 1.0) * 8.0) / columns as f32).max(58.0);
        let mut actions = Vec::new();

        Grid::new(if in_drawer { "astra-rust-drawer-grid" } else { "astra-rust-home-grid" })
            .num_columns(columns)
            .spacing(Vec2::new(8.0, 6.0))
            .show(ui, |ui| {
                for (position, index) in indices.iter().enumerate() {
                    if let Some(entry) = self.entries.get(*index) {
                        let key = entry.key();
                        let flags = TileFlags {
                            favorite: self.settings.favorites.contains(&key),
                            pinned: self.settings.pinned_apps.contains(&key),
                            in_large_folder: self.settings.large_folder_apps.contains(&key),
                            home_folder_id: self.settings.home.folders.iter().find(|folder| folder.app_keys.contains(&key)).map(|folder| folder.id.as_str()),
                            show_pin: self.settings.launcher_mode == LauncherMode::Drawer && in_drawer,
                            draggable: !in_drawer && page == Some(self.page),
                        };
                        let delay = if in_drawer {
                            self.drawer_opened_at.map(|start| Instant::now().saturating_duration_since(start).as_millis() as usize).map(|elapsed| {
                                let wait = entrance_delay_ms(position) as usize;
                                ((elapsed.saturating_sub(wait)) as f32 / 260.0).clamp(0.0, 1.0)
                            }).unwrap_or(1.0)
                        } else if let Some(start) = self.home_wave_started {
                            let elapsed = Instant::now().saturating_duration_since(start).as_millis() as usize;
                            let wait = (position / 4).min(5) * 14;
                            ((elapsed.saturating_sub(wait)) as f32 / 360.0).clamp(0.0, 1.0)
                        } else { 1.0 };

                        if let Some(action) = draw_app_tile(
                            ui,
                            entry,
                            tile_width,
                            &flags,
                            delay,
                            self.page_turn_progress,
                            self.page_turn_direction,
                            &mut self.dragging,
                            &mut self.drag_target,
                            &mut self.drag_target_rect,
                            &mut self.drag_position,
                        ) {
                            actions.push(action);
                        }
                    } else {
                        ui.allocate_space(Vec2::new(tile_width, TILE_HEIGHT));
                    }
                    if (position + 1) % columns == 0 { ui.end_row(); }
                }
            });

        for action in actions {
            self.apply_tile_action(action);
        }

        if self.dragging.is_some() {
            if let Some(position) = ctx.input(|input| input.pointer.interact_pos()) {
                self.drag_position = Some(position);
            }
        }
    }

    fn draw_footer(&mut self, ui: &mut egui::Ui, ctx: &egui::Context) {
        ui.vertical_centered(|ui| {
            ui.horizontal(|ui| {
                if self.page_count > 1 {
                    if ui.small_button("‹").clicked() { self.start_page_turn(-1.0); }
                    for page in 0..self.page_count.min(9) {
                        let selected = page == self.page;
                        let color = if selected { TEAL } else { Color32::from_white_alpha(90) };
                        let (rect, response) = ui.allocate_exact_size(Vec2::new(if selected { 16.0 } else { 7.0 }, 7.0), Sense::click());
                        ui.painter().rect_filled(rect, egui::CornerRadius::same(4), color);
                        if response.clicked() {
                            self.page_turn_direction = if page >= self.page { 1.0 } else { -1.0 };
                            self.page = page;
                            self.page_turn_progress = 0.0;
                            self.page_turn_started = Some(Instant::now());
                        }
                    }
                    if ui.small_button("›").clicked() { self.start_page_turn(1.0); }
                } else {
                    ui.label(RichText::new("●").size(8.0).color(TEAL));
                }
            });
            ui.add_space(5.0);
            ui.horizontal(|ui| {
                if ui.add_sized([40.0, 32.0], Button::new("⌕")).clicked() {
                    self.open_drawer(true);
                }
                if ui.add_sized([170.0, 32.0], Button::new(RichText::new("⌕  Uygulama ara").size(12.0))).clicked() {
                    self.open_drawer(true);
                }
                if ui.add_sized([40.0, 32.0], Button::new("⚙")).clicked() {
                    self.show_settings = true;
                }
            });
            ui.add_space(6.0);
            self.draw_favorite_dock(ui, ctx);
        });
    }

    fn draw_favorite_dock(&mut self, ui: &mut egui::Ui, _ctx: &egui::Context) {
        let favorites = self.settings.favorites.clone();
        let mut actions = Vec::new();
        ui.horizontal(|ui| {
            ui.add_space(2.0);
            for index in 0..FAVORITE_LIMIT {
                let key = favorites.get(index);
                let entry = key.and_then(|key| self.app_by_key(key));
                let (rect, response) = ui.allocate_exact_size(Vec2::new(58.0, 58.0), Sense::click());
                ui.painter().rect_filled(rect, egui::CornerRadius::same(17), glass());
                if let Some(entry) = entry {
                    if let Some(texture) = &entry.icon {
                        let image_rect = Rect::from_center_size(rect.center(), Vec2::splat(48.0));
                        ui.painter().image(texture.id(), image_rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::WHITE);
                    } else {
                        ui.painter().text(rect.center(), Align2::CENTER_CENTER, entry.app.label.chars().next().unwrap_or('•').to_string(), FontId::proportional(19.0), TEXT);
                    }
                    if response.clicked() {
                        actions.push(TileAction::Launch(entry.key(), Some([rect.left(), rect.top(), rect.right(), rect.bottom()])));
                    }
                    let app_key = entry.key();
                    response.context_menu(|ui| {
                        if index > 0 && ui.button("Sola taşı").clicked() {
                            actions.push(TileAction::MoveFavorite(app_key.clone(), -1));
                            ui.close();
                        }
                        if index < favorites.len().saturating_sub(1) && ui.button("Sağa taşı").clicked() {
                            actions.push(TileAction::MoveFavorite(app_key.clone(), 1));
                            ui.close();
                        }
                        if ui.button("Dock'tan kaldır").clicked() {
                            actions.push(TileAction::ToggleFavorite(app_key.clone()));
                            ui.close();
                        }
                    });
                    response.on_hover_text(&entry.app.label);
                } else {
                    ui.painter().text(rect.center(), Align2::CENTER_CENTER, "+", FontId::proportional(28.0), TEXT);
                    if response.clicked() { self.open_drawer(false); }
                }
            }
            ui.add_space(2.0);
        });
        for action in actions { self.apply_tile_action(action); }
    }

    fn draw_drawer(&mut self, ctx: &egui::Context, screen: Rect) {
        let y_offset = (1.0 - self.drawer_progress) * screen.height();
        egui::Area::new(Id::new("astra-rust-drawer"))
            .order(Order::Foreground)
            .fixed_pos(Pos2::new(screen.left(), screen.top() + y_offset))
            .show(ctx, |ui| {
                ui.set_min_size(screen.size());
                ui.set_max_size(screen.size());
                egui::Frame::new()
                    .fill(Color32::from_rgba_unmultiplied(17, 23, 33, 248))
                    .inner_margin(egui::Margin::same(18))
                    .show(ui, |ui| {
                        ui.add_space(26.0);
                        ui.horizontal(|ui| {
                            if ui.button("‹").clicked() { self.close_drawer(); }
                            ui.vertical(|ui| {
                                ui.heading(RichText::new("Uygulama çekmecesi").size(20.0).color(TEXT));
                                ui.label(RichText::new(format!("{} uygulama", self.entries.len())).size(11.0).color(MUTED));
                            });
                            ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                                if ui.button("⚙").clicked() { self.show_settings = true; }
                            });
                        });
                        ui.add_space(12.0);
                        let edit = ui.add_sized(
                            [ui.available_width(), 46.0],
                            TextEdit::singleline(&mut self.query).hint_text("Uygulama veya paket adı ara"),
                        );
                        if self.focus_search {
                            edit.request_focus();
                            self.focus_search = false;
                        }
                        if edit.lost_focus() && ui.input(|input| input.key_pressed(egui::Key::Enter)) {
                            let first = matching_indices(&self.entries.iter().map(|entry| entry.app.clone()).collect::<Vec<_>>(), &self.query).first().copied();
                            if let Some(index) = first {
                                let key = self.entries[index].key();
                                self.apply_tile_action(TileAction::Launch(key, None));
                            }
                        }
                        ui.add_space(12.0);
                        ui.label(RichText::new(if self.query.trim().is_empty() { "TÜM UYGULAMALAR" } else { "ARAMA SONUÇLARI" }).size(11.0).strong().color(ROSE));

                        let models = self.entries.iter().map(|entry| entry.app.clone()).collect::<Vec<_>>();
                        let indices = matching_indices(&models, &self.query);
                        if indices.is_empty() {
                            ui.vertical_centered(|ui| {
                                ui.add_space(55.0);
                                ui.label(RichText::new(if self.entries.is_empty() { "Uygulamalar yüklenemedi" } else { "Eşleşen uygulama yok" }).color(MUTED));
                                ui.label(RichText::new("Başka bir ad veya paket adı dene").size(11.0).color(MUTED));
                                if ui.button("Yenile").clicked() { self.refresh(ctx); }
                            });
                        } else {
                            ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
                                self.draw_app_grid(ui, ctx, &indices, true, None);
                            });
                        }
                        ui.add_space(6.0);
                        ui.horizontal(|ui| {
                            ui.label(RichText::new(&self.status).size(10.0).color(MUTED));
                            ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                                if ui.button("Yenile").clicked() { self.refresh(ctx); }
                            });
                        });
                    });
            });
    }

    fn draw_settings(&mut self, ctx: &egui::Context) {
        if !self.show_settings { return; }
        let mut open = self.show_settings;
        egui::Window::new("Astra ayarları")
            .id(Id::new("astra-settings-window"))
            .open(&mut open)
            .collapsible(false)
            .resizable(false)
            .default_width(320.0)
            .show(ctx, |ui| {
                ui.label(RichText::new("ANA EKRAN MODU").size(10.0).strong().color(MUTED));
                let previous_mode = self.settings.launcher_mode;
                ComboBox::from_id_salt("astra-launcher-mode")
                    .selected_text(match self.settings.launcher_mode {
                        LauncherMode::Standard => "Standart",
                        LauncherMode::Drawer => "Çekmece",
                    })
                    .show_ui(ui, |ui| {
                        ui.selectable_value(&mut self.settings.launcher_mode, LauncherMode::Standard, "Standart");
                        ui.selectable_value(&mut self.settings.launcher_mode, LauncherMode::Drawer, "Çekmece");
                    });
                if previous_mode != self.settings.launcher_mode {
                    self.page = 0;
                    self.persist_after_change();
                }
                ui.add_space(8.0);
                ui.label(RichText::new("Standart mod tüm uygulamaları masaüstünde gösterir. Çekmece modunda yalnızca sabitlediklerin masaüstünde görünür.").size(11.0).color(MUTED));
                ui.separator();
                if ui.button("Varsayılan ana ekran yap").clicked() {
                    match android::request_home_role() {
                        Ok(()) => self.status = "Android HOME rolü için izin ekranı açıldı".to_owned(),
                        Err(error) => self.status = error,
                    }
                }
                if ui.button("Uygulamaları yeniden tara").clicked() {
                    self.refresh(ctx);
                }
                if let Some(error) = &self.wallpaper_error {
                    ui.label(RichText::new(format!("Duvar kâğıdı: {error}")).size(9.0).color(MUTED));
                }
                ui.label(RichText::new("Ayarlar bu uygulamanın özel depolama alanında saklanır.").size(10.0).color(MUTED));
            });
        self.show_settings = open;
    }

    fn draw_open_folder(&mut self, ctx: &egui::Context) {
        let Some(folder_id) = self.open_folder.clone() else { return; };
        let Some(folder) = self.settings.home.folders.iter().find(|folder| folder.id == folder_id).cloned() else {
            self.open_folder = None;
            return;
        };
        let mut open = true;
        egui::Window::new(&folder.name)
            .id(Id::new(("astra-home-folder", folder.id.clone())))
            .open(&mut open)
            .collapsible(false)
            .resizable(true)
            .default_width(340.0)
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new(format!("{} uygulama", folder.app_keys.len())).size(11.0).color(MUTED));
                    if ui.small_button("✎").clicked() {
                        self.rename_home_folder = Some((folder.id.clone(), folder.name.clone()));
                    }
                });
                let mut indices = folder.app_keys.iter().filter_map(|key| self.entries.iter().position(|entry| entry.key() == *key)).collect::<Vec<_>>();
                let columns = ((ui.available_width() + 8.0) / 84.0).floor().clamp(3.0, 5.0) as usize;
                let width = ((ui.available_width() - (columns as f32 - 1.0) * 8.0) / columns as f32).max(58.0);
                let mut actions = Vec::new();
                Grid::new(("astra-open-folder-grid", &folder.id)).num_columns(columns).spacing(Vec2::new(8.0, 8.0)).show(ui, |ui| {
                    for (position, index) in indices.drain(..).enumerate() {
                        if let Some(entry) = self.entries.get(index) {
                            let key = entry.key();
                            let flags = TileFlags {
                                favorite: self.settings.favorites.contains(&key),
                                pinned: self.settings.pinned_apps.contains(&key),
                                in_large_folder: self.settings.large_folder_apps.contains(&key),
                                home_folder_id: Some(folder.id.as_str()),
                                show_pin: false,
                                draggable: false,
                            };
                            if let Some(action) = draw_app_tile(ui, entry, width, &flags, 1.0, 1.0, 1.0, &mut None, &mut None, &mut None, &mut None) {
                                actions.push(action);
                            }
                        }
                        if (position + 1) % columns == 0 { ui.end_row(); }
                    }
                });
                for action in actions { self.apply_tile_action(action); }
            });
        if !open { self.open_folder = None; }
    }

    fn draw_rename_windows(&mut self, ctx: &egui::Context) {
        if let Some((id, mut name)) = self.rename_home_folder.clone() {
            let mut open = true;
            egui::Window::new("Klasör adını değiştir")
                .id(Id::new("astra-rename-home-folder"))
                .collapsible(false)
                .resizable(false)
                .open(&mut open)
                .show(ctx, |ui| {
                    ui.add(TextEdit::singleline(&mut name).hint_text("Klasör adı"));
                    ui.horizontal(|ui| {
                        if ui.button("Kaydet").clicked() {
                            self.settings.rename_home_folder(&id, &name);
                            self.rename_home_folder = None;
                            self.persist_after_change();
                        }
                        if ui.button("İptal").clicked() { self.rename_home_folder = None; }
                    });
                });
            if open {
                if let Some(value) = self.rename_home_folder.as_mut() { value.1 = name; }
            } else {
                self.rename_home_folder = None;
            }
        }

        if let Some((index, mut name)) = self.rename_large_folder.clone() {
            let mut open = true;
            egui::Window::new("Büyük klasör adını değiştir")
                .id(Id::new("astra-rename-large-folder"))
                .collapsible(false)
                .resizable(false)
                .open(&mut open)
                .show(ctx, |ui| {
                    ui.add(TextEdit::singleline(&mut name).hint_text("Klasör adı"));
                    ui.horizontal(|ui| {
                        if ui.button("Kaydet").clicked() {
                            self.settings.rename_large_folder(index, &name);
                            self.rename_large_folder = None;
                            self.persist_after_change();
                        }
                        if ui.button("İptal").clicked() { self.rename_large_folder = None; }
                    });
                });
            if open {
                if let Some(value) = self.rename_large_folder.as_mut() { value.1 = name; }
            } else {
                self.rename_large_folder = None;
            }
        }
    }
}

impl eframe::App for AstraApp {
    fn ui(&mut self, ui: &mut egui::Ui, _frame: &mut eframe::Frame) {
        let ctx = ui.ctx().clone();
        let now = Instant::now();
        self.update_animation_state(&ctx, now);
        self.handle_back(&ctx);
        self.handle_swipe(&ctx);

        if now.saturating_duration_since(self.last_refresh) > Duration::from_secs(90)
            && !self.drawer_open
            && self.dragging.is_none() {
            self.refresh(&ctx);
        }
        let minute = Local::now().timestamp() / 60;
        if minute != self.last_clock_minute {
            self.last_clock_minute = minute;
            ctx.request_repaint_after(Duration::from_secs(1));
        }
        if self.drawer_progress > 0.001 || self.page_turn_progress < 1.0 || self.home_wave_started.is_some() {
            ctx.request_repaint();
        } else {
            ctx.request_repaint_after(Duration::from_secs(30));
        }

        let screen = ui.max_rect();
        self.draw_wallpaper(ui, screen);
        self.draw_home(ui, &ctx);

        if self.drawer_progress > 0.005 {
            ui.painter().rect_filled(
                screen,
                egui::CornerRadius::ZERO,
                Color32::from_rgba_unmultiplied(9, 13, 19, (self.drawer_progress * 185.0) as u8),
            );
            self.draw_drawer(&ctx, screen);
        }

        self.draw_open_folder(&ctx);
        self.draw_settings(&ctx);
        self.draw_rename_windows(&ctx);
        self.finish_drag_if_released(&ctx);

        if self.home_presence < 1.0 && self.home_wave_started.is_none() {
            self.home_wave_started = Some(now);
        }
        self.last_frame = now;
    }
}

impl AstraApp {
    fn finish_drag_if_released(&mut self, ctx: &egui::Context) {
        let released = ctx.input(|input| input.pointer.button_released(egui::PointerButton::Primary));
        if released && self.dragging.is_some() {
            self.complete_drag();
        }
    }
}

fn draw_card(ui: &mut egui::Ui, size: Vec2, add_contents: impl FnOnce(&mut egui::Ui)) {
    egui::Frame::new()
        .fill(Color32::from_rgba_unmultiplied(27, 32, 43, 235))
        .stroke(Stroke::new(1.0, glass_edge()))
        .corner_radius(egui::CornerRadius::same(22))
        .inner_margin(egui::Margin::same(12))
        .show(ui, |ui| {
            ui.set_min_size(size);
            ui.set_max_size(size);
            add_contents(ui);
        });
}

fn load_entries(ctx: &egui::Context, apps: Vec<LauncherApp>) -> Vec<AppEntry> {
    apps.into_iter().map(|app| {
        let key = app.component_key();
        let icon = decode_texture(ctx, &format!("astra-app-{key}"), &app.icon_png);
        AppEntry { app, icon }
    }).collect()
}

fn decode_texture(ctx: &egui::Context, name: &str, bytes: &[u8]) -> Option<TextureHandle> {
    if bytes.is_empty() { return None; }
    let image = image::load_from_memory(bytes).ok()?.to_rgba8();
    let size = [image.width() as usize, image.height() as usize];
    if size[0] == 0 || size[1] == 0 { return None; }
    let color_image = egui::ColorImage::from_rgba_unmultiplied(size, image.as_raw());
    Some(ctx.load_texture(name, color_image, TextureOptions::LINEAR))
}

fn draw_app_tile(
    ui: &mut egui::Ui,
    entry: &AppEntry,
    width: f32,
    flags: &TileFlags<'_>,
    entrance: f32,
    page_turn: f32,
    _page_direction: f32,
    dragging: &mut Option<String>,
    drag_target: &mut Option<String>,
    drag_target_rect: &mut Option<Rect>,
    drag_position: &mut Option<Pos2>,
) -> Option<TileAction> {
    let (rect, response) = ui.allocate_exact_size(Vec2::new(width, TILE_HEIGHT), Sense::click_and_drag());
    let key = entry.key();
    let is_dragged = dragging.as_deref() == Some(key.as_str());
    if flags.draggable && response.drag_started() {
        *dragging = Some(key.clone());
        *drag_target = None;
        android::haptic_click();
    }
    if flags.draggable && dragging.is_some() && !is_dragged && response.hovered() {
        *drag_target = Some(key.clone());
        *drag_target_rect = Some(rect);
        *drag_position = ui.ctx().input(|input| input.pointer.interact_pos());
    }
    if is_dragged {
        *drag_position = ui.ctx().input(|input| input.pointer.interact_pos());
    }

    let press_scale = if response.is_pointer_button_down_on() { 0.96 } else { 1.0 };
    let item_progress = entrance.clamp(0.0, 1.0);
    let lift = (1.0 - item_progress) * 12.0;
    let icon_size = TILE_ICON * press_scale * (0.92 + 0.08 * item_progress);
    let icon_rect = Rect::from_center_size(
        Pos2::new(rect.center().x, rect.top() + 29.0 - lift),
        Vec2::splat(icon_size),
    );
    let fill = if drag_target.as_deref() == Some(key.as_str()) {
        Color32::from_rgba_unmultiplied(50, 100, 112, 210)
    } else {
        Color32::from_rgba_unmultiplied(27, 32, 43, (176.0 * item_progress) as u8)
    };
    ui.painter().rect_filled(rect.shrink(2.0), egui::CornerRadius::same(17), fill);

    if let Some(texture) = &entry.icon {
        if page_turn < 1.0 {
            let distance = (1.0 - page_turn).clamp(0.0, 1.0);
            let fold = split_fold(distance);
            if fold > 0.001 {
                let half = icon_rect.width() * 0.5;
                let center = icon_rect.center().x;
                let left_rect = Rect::from_min_max(icon_rect.left_top(), Pos2::new(center - half * fold, icon_rect.bottom()));
                let right_rect = Rect::from_min_max(Pos2::new(center + half * fold, icon_rect.top()), icon_rect.right_bottom());
                let painter = ui.painter();
                painter.with_clip_rect(Rect::from_min_max(icon_rect.left_top(), Pos2::new(center, icon_rect.bottom())))
                    .image(texture.id(), left_rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(0.5, 1.0)), Color32::from_white_alpha((255.0 * item_progress) as u8));
                painter.with_clip_rect(Rect::from_min_max(Pos2::new(center, icon_rect.top()), icon_rect.right_bottom()))
                    .image(texture.id(), right_rect, Rect::from_min_max(Pos2::new(0.5, 0.0), Pos2::new(1.0, 1.0)), Color32::from_white_alpha((255.0 * item_progress) as u8));
            } else {
                ui.painter().image(texture.id(), icon_rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::from_white_alpha((255.0 * item_progress) as u8));
            }
        } else {
            ui.painter().image(texture.id(), icon_rect, Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)), Color32::from_white_alpha((255.0 * item_progress) as u8));
        }
    } else {
        ui.painter().rect_filled(icon_rect, egui::CornerRadius::same(14), RAISED);
        let letter = entry.app.label.chars().next().unwrap_or('•').to_uppercase().to_string();
        ui.painter().text(icon_rect.center(), Align2::CENTER_CENTER, letter, FontId::proportional(24.0), TEXT);
    }

    if flags.favorite {
        let badge_rect = Rect::from_center_size(Pos2::new(icon_rect.right() - 1.0, icon_rect.top() + 2.0), Vec2::splat(16.0));
        ui.painter().circle_filled(badge_rect.center(), 8.0, GOLD);
        ui.painter().text(badge_rect.center(), Align2::CENTER_CENTER, "★", FontId::proportional(10.0), BG);
    }
    if flags.pinned {
        ui.painter().circle_filled(Pos2::new(rect.right() - 9.0, rect.top() + 9.0), 3.0, TEAL);
    }
    let label = if entry.app.label.chars().count() > 16 {
        format!("{}…", entry.app.label.chars().take(15).collect::<String>())
    } else {
        entry.app.label.clone()
    };
    ui.painter().text(
        Pos2::new(rect.center().x, rect.bottom() - 8.0),
        Align2::CENTER_BOTTOM,
        label,
        FontId::proportional(10.5),
        Color32::from_white_alpha((255.0 * item_progress) as u8),
    );

    let mut action = None;
    if response.clicked() {
        action = Some(TileAction::Launch(key.clone(), Some([icon_rect.left(), icon_rect.top(), icon_rect.right(), icon_rect.bottom()])));
    }
    response.context_menu(|ui| {
        if flags.show_pin {
            let title = if flags.pinned { "Ana ekrandan kaldır" } else { "Ana ekrana sabitle" };
            if ui.button(title).clicked() {
                action = Some(TileAction::TogglePinned(key.clone()));
                ui.close();
            }
        }
        if ui.button(if flags.favorite { "Dock'tan kaldır" } else { "Favori dock'a ekle" }).clicked() {
            action = Some(TileAction::ToggleFavorite(key.clone()));
            ui.close();
        }
        if let Some(folder_id) = flags.home_folder_id {
            if ui.button("Klasörden çıkar").clicked() {
                action = Some(TileAction::RemoveFromHomeFolder(key.clone(), folder_id.to_owned()));
                ui.close();
            }
        } else if ui.button(if flags.in_large_folder { "Büyük klasörden çıkar" } else { "Büyük klasöre ekle" }).clicked() {
            action = Some(TileAction::ToggleLargeFolder(key.clone()));
            ui.close();
        }
        ui.label(RichText::new(&entry.app.package_name).size(9.0).color(MUTED));
    });
    response.on_hover_text(&entry.app.label);
    action
}

#[cfg(test)]
mod tests {
    use crate::catalog::{LauncherMode, LauncherSettings, ToggleResult};

    #[test]
    fn launcher_modes_have_different_desktop_sources() {
        let apps = vec![
            crate::catalog::LauncherApp { label:"One".into(), package_name:"one".into(), activity_name:"one.Main".into(), icon_png:Vec::new() },
            crate::catalog::LauncherApp { label:"Two".into(), package_name:"two".into(), activity_name:"two.Main".into(), icon_png:Vec::new() },
        ];
        let mut settings = LauncherSettings::default();
        assert_eq!(settings.desktop_app_keys(&apps).len(), 2);
        settings.launcher_mode = LauncherMode::Drawer;
        assert!(settings.desktop_app_keys(&apps).is_empty());
        settings.toggle_pinned(&apps[1].component_key());
        assert_eq!(settings.desktop_app_keys(&apps), vec![apps[1].component_key()]);
    }

    #[test]
    fn large_folder_and_favorite_membership_are_independent() {
        let mut settings = LauncherSettings::default();
        assert_eq!(settings.toggle_large_folder("app.A"), ToggleResult::Added);
        assert_eq!(settings.toggle_favorite("app.A"), ToggleResult::Added);
        assert_eq!(settings.favorites, vec!["app.A"]);
        assert_eq!(settings.large_folder_apps, vec!["app.A"]);
    }
}
