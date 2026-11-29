use std::{
    collections::HashMap,
    sync::{mpsc, Arc},
    thread,
    time::{Duration, Instant},
};

use chrono::{Datelike, Local, Timelike};
use eframe::{
    CreationContext,
    egui::{self, Color32, FontId, RichText, Vec2},
};

use crate::domain::{
    AppInfo, HOME_WIDGET_PAGE_CAPACITY, LauncherSettings,
    MAX_FAVORITES, MAX_FOLDER_APPS, MAX_HOME_SHORTCUTS, HOME_WIDGET_FOLDER_PAGE_CAPACITY, LARGE_FOLDER_CAPACITY,
    normalize_search,
    select_desktop_keys, sort_apps_turkish, split_home_pages, toggle_key, move_key,
};
use crate::platform::LauncherPlatform;

const BG: Color32 = Color32::from_rgb(13, 17, 25);
const PANEL: Color32 = Color32::from_rgb(27, 33, 45);
const PANEL_LIGHT: Color32 = Color32::from_rgb(36, 43, 57);
const TEXT: Color32 = Color32::from_rgb(237, 241, 247);
const MUTED: Color32 = Color32::from_rgb(148, 160, 178);
const TEAL: Color32 = Color32::from_rgb(118, 196, 215);
const GOLD: Color32 = Color32::from_rgb(226, 184, 107);

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Surface {
    Home,
    Drawer,
    Folder(usize),
    Settings,
}

struct AppLoad {
    receiver: mpsc::Receiver<Result<Vec<AppInfo>, String>>,
}

pub struct AstraLauncher {
    platform: Arc<dyn LauncherPlatform>,
    apps: Vec<AppInfo>,
    filtered_keys: Vec<String>,
    settings: LauncherSettings,
    surface: Surface,
    page: usize,
    query: String,
    role_held: bool,
    app_load: Option<AppLoad>,
    textures: HashMap<String, egui::TextureHandle>,
    message: Option<(String, Instant)>,
}

impl AstraLauncher {
    pub fn new(
        cc: &CreationContext<'_>,
        platform: Arc<dyn LauncherPlatform>,
    ) -> Self {
        let mut style = (*cc.egui_ctx.global_style()).clone();
        style.visuals = egui::Visuals::dark();
        style.visuals.window_fill = BG;
        style.visuals.panel_fill = BG;
        style.visuals.widgets.inactive.bg_fill = PANEL;
        style.visuals.widgets.hovered.bg_fill = PANEL_LIGHT;
        style.visuals.widgets.active.bg_fill = Color32::from_rgb(49, 75, 91);
        style.spacing.item_spacing = Vec2::new(8.0, 8.0);
        cc.egui_ctx.set_global_style(style);

        let settings = platform.load_settings().unwrap_or_default();
        let role_held = platform.is_home_role_held().unwrap_or(false);
        let mut launcher = Self {
            platform,
            apps: Vec::new(),
            filtered_keys: Vec::new(),
            settings,
            surface: Surface::Home,
            page: 0,
            query: String::new(),
            role_held,
            app_load: None,
            textures: HashMap::new(),
            message: None,
        };
        launcher.queue_app_load();
        launcher
    }

    fn queue_app_load(&mut self) {
        let (sender, receiver) = mpsc::channel();
        let platform = Arc::clone(&self.platform);
        thread::spawn(move || {
            let result = platform.load_apps();
            let _ = sender.send(result);
        });
        self.app_load = Some(AppLoad { receiver });
    }

    fn update_load_result(&mut self) {
        let Some(load) = &self.app_load else {
            return;
        };
        match load.receiver.try_recv() {
            Ok(Ok(mut apps)) => {
                sort_apps_turkish(&mut apps);
                let available = apps.iter().map(|app| app.key.clone()).collect::<std::collections::HashSet<_>>();
                self.settings.favorites.retain(|key| available.contains(key));
                self.settings.pinned.retain(|key| available.contains(key));
                self.settings.folder_apps.retain(|key| available.contains(key));
                self.apps = apps;
                self.textures.clear();
                self.app_load = None;
                self.rebuild_filtered();
                self.persist();
            }
            Ok(Err(error)) => {
                self.set_message(format!("Uygulamalar okunamadı: {error}"));
                self.app_load = None;
            }
            Err(mpsc::TryRecvError::Empty) => {}
            Err(mpsc::TryRecvError::Disconnected) => {
                self.app_load = None;
                self.set_message("Uygulama taraması beklenmedik şekilde sonlandı".to_owned());
            }
        }
    }

    fn rebuild_filtered(&mut self) {
        let normalized = normalize_search(self.query.trim());
        self.filtered_keys = self
            .apps
            .iter()
            .filter(|app| {
                normalized.is_empty()
                    || normalize_search(&app.label).contains(&normalized)
                    || normalize_search(&app.key).contains(&normalized)
            })
            .map(|app| app.key.clone())
            .collect();
    }

    fn persist(&mut self) {
        self.settings.normalize();
        let platform = Arc::clone(&self.platform);
        let settings = self.settings.clone();
        thread::spawn(move || {
            if let Err(error) = platform.save_settings(&settings) {
                log::warn!("Could not save launcher preferences: {error}");
            }
        });
    }

    fn toggle_folder_app(&mut self, folder_index: usize, key: &str) {
        let start = folder_index * LARGE_FOLDER_CAPACITY;
        let end = start + LARGE_FOLDER_CAPACITY;
        if let Some(existing) = self.settings.folder_apps.iter().position(|saved| saved == key) {
            self.settings.folder_apps.remove(existing);
            self.set_message("Uygulama klasörden kaldırıldı".to_owned());
        } else {
            let group_len = self.settings.folder_apps.iter().skip(start).take(LARGE_FOLDER_CAPACITY).count();
            if group_len >= LARGE_FOLDER_CAPACITY {
                self.set_message(format!("Klasör {} en fazla 9 uygulama tutabilir", folder_index + 1));
                return;
            }
            let insert_at = end.min(self.settings.folder_apps.len()).max(start.min(self.settings.folder_apps.len()));
            self.settings.folder_apps.insert(insert_at, key.to_owned());
            self.set_message(format!("Klasör {} içine eklendi", folder_index + 1));
        }
        self.persist();
    }

    fn set_message(&mut self, message: String) {
        self.message = Some((message, Instant::now()));
    }

    fn request_home_role(&mut self) {
        let platform = Arc::clone(&self.platform);
        thread::spawn(move || {
            if let Err(error) = platform.request_home_role() {
                log::warn!("Could not open Android HOME role request: {error}");
            }
        });
        self.set_message("Varsayılan ana ekran seçimi açılıyor".to_owned());
    }

    fn launch(&mut self, key: String, bounds: Option<[f32; 4]>) {
        let platform = Arc::clone(&self.platform);
        thread::spawn(move || {
            if let Err(error) = platform.launch_app(&key, bounds) {
                log::warn!("Could not launch {key}: {error}");
            }
        });
    }

    fn app(&self, key: &str) -> Option<&AppInfo> {
        self.apps.iter().find(|app| app.key == key)
    }

    fn tile_color(key: &str) -> Color32 {
        let hash = key.bytes().fold(0x811c9dc5_u32, |state, byte| {
            (state ^ u32::from(byte)).wrapping_mul(0x01000193)
        });
        Color32::from_rgb(
            58 + ((hash >> 16) & 0x3f) as u8,
            65 + ((hash >> 8) & 0x3f) as u8,
            82 + (hash & 0x3f) as u8,
        )
    }

    fn icon_texture(&mut self, ctx: &egui::Context, app: &AppInfo) -> Option<egui::TextureHandle> {
        if app.icon_rgba.len() != 64 * 64 * 4 {
            return None;
        }
        if let Some(texture) = self.textures.get(&app.key) {
            return Some(texture.clone());
        }
        let image = egui::ColorImage::from_rgba_unmultiplied([64, 64], &app.icon_rgba);
        let texture = ctx.load_texture(
            format!("astra-icon:{}", app.key),
            image,
            egui::TextureOptions::LINEAR,
        );
        self.textures.insert(app.key.clone(), texture.clone());
        Some(texture)
    }

    fn draw_header(&mut self, ui: &mut egui::Ui) {
        let now = Local::now();
        let greeting = match now.hour() {
            5..=11 => "GÜNAYDIN",
            12..=17 => "İYİ GÜNLER",
            _ => "İYİ AKŞAMLAR",
        };
        let months = [
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
        ];
        let month = months[(now.month0() as usize).min(11)];
        let date = format!("{} {} {}", now.day(), month, now.year());

        egui::Frame::new()
            .fill(PANEL)
            .corner_radius(egui::CornerRadius::same(26))
            .inner_margin(egui::Margin::symmetric(20, 18))
            .show(ui, |ui| {
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.label(RichText::new(greeting).size(11.0).strong().color(TEAL));
                        ui.add_space(3.0);
                        ui.label(RichText::new(now.format("%H:%M").to_string()).size(48.0).strong().color(TEXT));
                        ui.label(RichText::new(date).size(14.0).color(MUTED));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.vertical(|ui| {
                            ui.label(RichText::new("ASTRA").size(18.0).strong().color(TEAL));
                            ui.label(RichText::new("HOME").size(10.0).strong().color(MUTED));
                            ui.add_space(12.0);
                            ui.label(RichText::new(format!("{:02}:{:02}", now.second(), now.timestamp_subsec_millis() / 10)).size(13.0).color(MUTED));
                        });
                    });
                });
            });
    }

    fn draw_search(&mut self, ui: &mut egui::Ui) {
        ui.horizontal(|ui| {
            ui.label(RichText::new("⌕").size(22.0).color(TEAL));
            let response = ui.add(
                egui::TextEdit::singleline(&mut self.query)
                    .hint_text("Uygulama ara")
                    .desired_width(f32::INFINITY)
                    .margin(egui::Margin::symmetric(4, 9)),
            );
            if response.changed() {
                self.rebuild_filtered();
                if !self.query.trim().is_empty() {
                    self.surface = Surface::Drawer;
                }
            }
            if ui.button("☷").on_hover_text("Uygulama çekmecesi").clicked() {
                self.surface = if self.surface == Surface::Drawer { Surface::Home } else { Surface::Drawer };
                self.query.clear();
                self.rebuild_filtered();
            }
        });
    }

    fn draw_app_grid(&mut self, ui: &mut egui::Ui, ctx: &egui::Context, keys: &[String], columns: usize) {
        let rows = keys.chunks(columns.max(1));
        for row in rows {
            ui.horizontal(|ui| {
                for key in row {
                    let Some(app) = self.app(key).cloned() else {
                        continue;
                    };
                    let tile = ui.allocate_ui_with_layout(
                        Vec2::new(ui.available_width() / columns as f32 - 4.0, 94.0),
                        egui::Layout::top_down(egui::Align::Center),
                        |ui| {
                            let response = ui.allocate_response(Vec2::new(72.0, 72.0), egui::Sense::click());
                            if let Some(texture) = self.icon_texture(ctx, &app) {
                                ui.painter().image(
                                    texture.id(),
                                    response.rect,
                                    egui::Rect::from_min_max(egui::pos2(0.0, 0.0), egui::pos2(1.0, 1.0)),
                                    Color32::WHITE,
                                );
                            } else {
                                ui.painter().rect_filled(response.rect, egui::CornerRadius::same(19), Self::tile_color(&app.key));
                                ui.painter().text(
                                    response.rect.center(),
                                    egui::Align2::CENTER_CENTER,
                                    app.label.chars().next().unwrap_or('?').to_uppercase().to_string(),
                                    FontId::proportional(28.0),
                                    TEXT,
                                );
                            }
                            if response.clicked() {
                                let bounds = response.rect;
                                self.launch(app.key.clone(), Some([
                                    bounds.min.x,
                                    bounds.min.y,
                                    bounds.width(),
                                    bounds.height(),
                                ]));
                            }
                            response.context_menu(|ui| {
                                if ui.button("Favorilere ekle / kaldır").clicked() {
                                    let result = toggle_key(&mut self.settings.favorites, &app.key, MAX_FAVORITES);
                                    self.persist();
                                    self.set_message(if result.limit_reached {
                                        "Dock en fazla 5 uygulama tutabilir".to_owned()
                                    } else if result.pinned {
                                        "Favorilere eklendi".to_owned()
                                    } else {
                                        "Favorilerden kaldırıldı".to_owned()
                                    });
                                    ui.close();
                                }
                                if ui.button("Ana ekrana sabitle / kaldır").clicked() {
                                    let result = toggle_key(&mut self.settings.pinned, &app.key, MAX_HOME_SHORTCUTS);
                                    self.persist();
                                    self.set_message(if result.limit_reached {
                                        "Ana ekranda en fazla 48 kısayol olabilir".to_owned()
                                    } else if result.pinned {
                                        "Ana ekrana eklendi".to_owned()
                                    } else {
                                        "Ana ekrandan kaldırıldı".to_owned()
                                    });
                                    ui.close();
                                }
                                for folder_index in 0..2 {
                                    let action = format!("Klasör {}'e ekle / kaldır", folder_index + 1);
                                    if ui.button(action).clicked() {
                                        self.toggle_folder_app(folder_index, &app.key);
                                        ui.close();
                                    }
                                }
                            });
                            ui.add_space(4.0);
                            ui.label(RichText::new(&app.label).size(11.0).color(TEXT).strong());
                        },
                    );
                    let _ = tile;
                }
            });
        }
    }

    fn home_keys(&self) -> Vec<String> {
        let all = self.apps.iter().map(|app| app.key.clone()).collect::<Vec<_>>();
        select_desktop_keys(
            &self.settings.mode,
            &all,
            &self.settings.pinned,
            &self.settings.folder_apps,
        )
    }

    fn draw_home(&mut self, ui: &mut egui::Ui, ctx: &egui::Context) {
        self.draw_header(ui);
        ui.add_space(10.0);
        self.draw_search(ui);

        if !self.role_held {
            ui.add_space(8.0);
            if ui.button(RichText::new("Astra'yı varsayılan ana ekran yap").color(GOLD).strong()).clicked() {
                self.request_home_role();
            }
        }

        ui.add_space(10.0);
        ui.horizontal(|ui| {
            ui.label(RichText::new("UYGULAMALAR").size(11.0).strong().color(MUTED));
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if ui.small_button(if self.settings.mode == "standard" { "Standart" } else { "Çekmece" }).clicked() {
                    self.settings.mode = if self.settings.mode == "standard" { "drawer".to_owned() } else { "standard".to_owned() };
                    self.persist();
                }
                if ui.small_button("⚙").clicked() {
                    self.surface = Surface::Settings;
                }
            });
        });
        ui.add_space(5.0);

        let keys = self.home_keys();
        let page_size = if self.settings.folder_apps.is_empty() {
            HOME_WIDGET_PAGE_CAPACITY
        } else {
            HOME_WIDGET_FOLDER_PAGE_CAPACITY
        };
        let pages = split_home_pages(&keys, page_size);
        let page_count = pages.len().max(1);
        self.page = self.page.min(page_count - 1);

        let desired_page = self.page;
        let mut next_page: Option<usize> = None;
        ui.horizontal(|ui| {
            if ui.add_enabled(desired_page > 0, egui::Button::new("‹")).clicked() {
                next_page = Some(desired_page - 1);
            }
            ui.label(RichText::new(format!("{} / {}", desired_page + 1, page_count)).color(MUTED).size(11.0));
            if ui.add_enabled(desired_page + 1 < page_count, egui::Button::new("›")).clicked() {
                next_page = Some(desired_page + 1);
            }
        });
        self.page = next_page.unwrap_or(self.page);

        let visible_page = pages.get(self.page).cloned().unwrap_or_default();
        self.draw_app_grid(ui, ctx, &visible_page, 4);

        if !self.settings.folder_apps.is_empty() {
            ui.add_space(9.0);
            ui.horizontal(|ui| {
                for index in 0..2 {
                    let name = self.settings.folder_names.get(index).cloned().unwrap_or_else(|| format!("Klasör {}", index + 1));
                    if ui.add_sized([ui.available_width() / 2.0 - 4.0, 42.0], egui::Button::new(RichText::new(format!("▦  {name}")).color(TEAL))).clicked() {
                        self.surface = Surface::Folder(index);
                    }
                }
            });
        }
        self.draw_dock(ui);
    }

    fn draw_dock(&mut self, ui: &mut egui::Ui) {
        ui.add_space(10.0);
        egui::Frame::new()
            .fill(PANEL_LIGHT)
            .corner_radius(egui::CornerRadius::same(24))
            .inner_margin(egui::Margin::symmetric(12, 9))
            .show(ui, |ui| {
                ui.horizontal(|ui| {
                    let favorites = self.settings.favorites.clone();
                    for (index, key) in favorites.iter().enumerate() {
                        let label = self.app(key).map(|app| app.label.clone()).unwrap_or_default();
                        let initial = label.chars().next().unwrap_or('·').to_uppercase().to_string();
                        let response = ui.add_sized([48.0, 48.0], egui::Button::new(RichText::new(initial).size(20.0).color(TEXT)).fill(Self::tile_color(key)));
                        if response.clicked() {
                            self.launch(key.clone(), None);
                        }
                        response.context_menu(|ui| {
                            if index > 0 && ui.button("Sola taşı").clicked() {
                                move_key(&mut self.settings.favorites, key, -1, MAX_FAVORITES);
                                self.persist();
                                ui.close();
                            }
                            if index + 1 < favorites.len() && ui.button("Sağa taşı").clicked() {
                                move_key(&mut self.settings.favorites, key, 1, MAX_FAVORITES);
                                self.persist();
                                ui.close();
                            }
                            if ui.button("Dock'tan kaldır").clicked() {
                                toggle_key(&mut self.settings.favorites, key, MAX_FAVORITES);
                                self.persist();
                                ui.close();
                            }
                        });
                    }
                    if favorites.is_empty() {
                        ui.label(RichText::new("Favori uygulamalar burada").color(MUTED).size(11.0));
                    }
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button("⌕").on_hover_text("Tüm uygulamalar").clicked() {
                            self.surface = Surface::Drawer;
                            self.query.clear();
                            self.rebuild_filtered();
                        }
                    });
                });
            });
    }

    fn draw_drawer(&mut self, ui: &mut egui::Ui, ctx: &egui::Context) {
        ui.horizontal(|ui| {
            if ui.button("← Ana ekran").clicked() {
                self.surface = Surface::Home;
                self.query.clear();
                self.rebuild_filtered();
            }
            ui.label(RichText::new("UYGULAMALAR").strong().color(TEAL));
        });
        self.draw_search(ui);
        ui.add_space(8.0);
        let keys = if self.query.trim().is_empty() {
            self.apps.iter().map(|app| app.key.clone()).collect::<Vec<_>>()
        } else {
            self.filtered_keys.clone()
        };
        ui.label(RichText::new(format!("{} uygulama", keys.len())).size(11.0).color(MUTED));
        egui::ScrollArea::vertical()
            .auto_shrink([false, false])
            .show(ui, |ui| self.draw_app_grid(ui, ctx, &keys, 4));
    }

    fn draw_folder(&mut self, ui: &mut egui::Ui, ctx: &egui::Context, index: usize) {
        let name = self.settings.folder_names.get(index).cloned().unwrap_or_else(|| format!("Klasör {}", index + 1));
        ui.horizontal(|ui| {
            if ui.button("←").clicked() {
                self.surface = Surface::Home;
            }
            ui.label(RichText::new(&name).size(20.0).strong().color(TEXT));
        });
        let start = index * LARGE_FOLDER_CAPACITY;
        let end = start + LARGE_FOLDER_CAPACITY;
        let folder_keys = self.settings.folder_apps
            .iter()
            .skip(start)
            .take(end - start)
            .filter(|key| self.app(key).is_some())
            .cloned()
            .collect::<Vec<_>>();
        self.draw_app_grid(ui, ctx, &folder_keys, 3);
    }

    fn draw_settings(&mut self, ui: &mut egui::Ui) {
        ui.horizontal(|ui| {
            if ui.button("← Ana ekran").clicked() {
                self.surface = Surface::Home;
            }
            ui.heading("Ayarlar");
        });
        ui.add_space(12.0);
        ui.label(RichText::new("Ana ekran düzeni").strong().color(TEAL));
        let mut drawer = self.settings.mode == "drawer";
        if ui.checkbox(&mut drawer, "Çekmece düzeni kullan").changed() {
            self.settings.mode = if drawer { "drawer".to_owned() } else { "standard".to_owned() };
            self.persist();
        }
        ui.separator();
        ui.label(RichText::new("Büyük klasör adları").strong().color(TEAL));
        let mut folder_names_changed = false;
        for index in 0..2 {
            let mut value = self.settings.folder_names[index].clone();
            if ui.text_edit_singleline(&mut value).changed() {
                self.settings.folder_names[index] =
                    crate::domain::normalize_folder_name(index, &value);
                folder_names_changed = true;
            }
        }
        if folder_names_changed {
            self.persist();
        }
        ui.separator();
        if ui.button("Varsayılan ana ekran seçimini aç").clicked() {
            self.request_home_role();
        }
        if ui.button("Uygulama listesini yenile").clicked() {
            self.queue_app_load();
        }
        ui.label(RichText::new(format!("{} uygulama bulundu", self.apps.len())).color(MUTED).size(11.0));
    }

    fn draw_message(&mut self, ctx: &egui::Context) {
        let Some((message, started)) = self.message.clone() else {
            return;
        };
        if started.elapsed() > Duration::from_secs(3) {
            self.message = None;
            return;
        }
        egui::Area::new(egui::Id::new("astra-message"))
            .anchor(egui::Align2::CENTER_BOTTOM, Vec2::new(0.0, -22.0))
            .show(ctx, |ui| {
                egui::Frame::new()
                    .fill(PANEL_LIGHT)
                    .corner_radius(egui::CornerRadius::same(14))
                    .inner_margin(egui::Margin::symmetric(16, 10))
                    .show(ui, |ui| {
                        ui.label(RichText::new(message).color(TEXT).size(12.0));
                    });
            });
        ctx.request_repaint_after(Duration::from_millis(80));
    }
}

impl eframe::App for AstraLauncher {
    fn ui(&mut self, ui: &mut egui::Ui, _frame: &mut eframe::Frame) {
        self.update_load_result();
        let ctx = ui.ctx().clone();

        egui::CentralPanel::default()
            .frame(egui::Frame::new().fill(BG).inner_margin(egui::Margin::symmetric(16, 18)))
            .show(ui, |ui| {
                ui.add_space(22.0);
                ui.vertical(|ui| {
                    match self.surface {
                        Surface::Home => self.draw_home(ui, &ctx),
                        Surface::Drawer => self.draw_drawer(ui, &ctx),
                        Surface::Folder(index) => self.draw_folder(ui, &ctx, index),
                        Surface::Settings => self.draw_settings(ui),
                    }
                });
            });
        self.draw_message(&ctx);

        if self.app_load.is_some() {
            ctx.request_repaint_after(Duration::from_millis(160));
        } else {
            ctx.request_repaint_after(Duration::from_secs(1));
        }
    }
}
