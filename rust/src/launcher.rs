//! First native Rust launcher surface.

use eframe::egui::{
    self, Align, Button, Color32, Grid, Layout, RichText, ScrollArea, TextEdit,
};

use crate::android;
use crate::catalog::{
    DESKTOP_PAGE_SIZE, LauncherApp, matching_indices, page_bounds,
};

pub struct AstraApp {
    apps: Vec<LauncherApp>,
    query: String,
    page: usize,
    status: String,
}

impl AstraApp {
    pub fn new() -> Self {
        match android::load_launcher_apps() {
            Ok(apps) => {
                let total = apps.len();
                Self {
                    apps,
                    query: String::new(),
                    page: 0,
                    status: format!("{total} uygulama bulundu"),
                }
            }
            Err(error) => Self {
                apps: Vec::new(),
                query: String::new(),
                page: 0,
                status: format!("Uygulama listesi okunamadı: {error}"),
            },
        }
    }

    fn refresh(&mut self) {
        match android::load_launcher_apps() {
            Ok(apps) => {
                let total = apps.len();
                self.apps = apps;
                self.page = 0;
                self.status = format!("{total} uygulama bulundu");
            }
            Err(error) => self.status = format!("Yenileme başarısız: {error}"),
        }
    }
}

impl Default for AstraApp {
    fn default() -> Self {
        Self::new()
    }
}

impl eframe::App for AstraApp {
    fn ui(&mut self, ui: &mut egui::Ui, _frame: &mut eframe::Frame) {
        ui.ctx().request_repaint_after(std::time::Duration::from_secs(30));

        let surface = egui::Frame::new()
            .fill(Color32::from_rgb(11, 16, 24))
            .inner_margin(egui::Margin::same(18));

        surface.show(ui, |ui| {
            // NativeActivity currently needs reserved space above the content
            // for Android's status bar on edge-to-edge devices.
            ui.add_space(30.0);

            ui.horizontal(|ui| {
                ui.heading(
                    RichText::new("ASTRA")
                        .size(30.0)
                        .strong()
                        .color(Color32::from_rgb(237, 243, 248)),
                );
                ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                    ui.label(
                        RichText::new("RUST NATIVE")
                            .size(11.0)
                            .strong()
                            .color(Color32::from_rgb(91, 208, 198)),
                    );
                });
            });

            ui.label(
                RichText::new("Ana ekran · Uygulamalar")
                    .size(13.0)
                    .color(Color32::from_rgb(156, 171, 187)),
            );
            ui.add_space(12.0);

            ui.horizontal(|ui| {
                let search_width = (ui.available_width() - 112.0).max(80.0);
                let old_query = self.query.clone();
                ui.add_sized(
                    [search_width, 42.0],
                    TextEdit::singleline(&mut self.query).hint_text("Uygulama ara"),
                );
                if old_query != self.query {
                    self.page = 0;
                }

                if ui.add_sized([54.0, 42.0], Button::new("Ara")).clicked() {
                    self.page = 0;
                }
                if ui.add_sized([42.0, 42.0], Button::new("↻")).clicked() {
                    self.refresh();
                }
            });

            let matches = matching_indices(&self.apps, &self.query);
            let page_count = matches.len().div_ceil(DESKTOP_PAGE_SIZE);
            if page_count == 0 {
                self.page = 0;
            } else {
                self.page = self.page.min(page_count - 1);
            }

            ui.add_space(10.0);
            ui.horizontal(|ui| {
                ui.label(
                    RichText::new(format!("{} uygulama", matches.len()))
                        .color(Color32::from_rgb(156, 171, 187)),
                );
                ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                    if ui
                        .add_enabled(self.page + 1 < page_count, Button::new("Sonraki  ›"))
                        .clicked()
                    {
                        self.page += 1;
                    }
                    if ui
                        .add_enabled(self.page > 0, Button::new("‹  Önceki"))
                        .clicked()
                    {
                        self.page = self.page.saturating_sub(1);
                    }
                    if page_count > 0 {
                        ui.label(format!("{}/{}", self.page + 1, page_count));
                    } else {
                        ui.label("0/0");
                    }
                });
            });

            ui.separator();
            ui.add_space(8.0);

            ScrollArea::vertical()
                .auto_shrink([false, false])
                .show(ui, |ui| {
                    let available = ui.available_width();
                    let tile_width = ((available - 3.0 * 8.0) / 4.0).max(54.0);
                    let visible = page_bounds(matches.len(), self.page, DESKTOP_PAGE_SIZE);
                    let page_indices = &matches[visible];

                    Grid::new("astra_rust_app_grid")
                        .num_columns(4)
                        .spacing([8.0, 12.0])
                        .show(ui, |ui| {
                            for (position, app_index) in page_indices.iter().enumerate() {
                                let app = &self.apps[*app_index];
                                let initial = app.label.chars().next().unwrap_or('•');
                                let tile_text = RichText::new(format!(
                                    "{}\n{}",
                                    initial.to_uppercase(),
                                    app.label
                                ))
                                .size(12.0)
                                .color(Color32::from_rgb(232, 238, 244));

                                if ui
                                    .add_sized([tile_width, 78.0], Button::new(tile_text))
                                    .clicked()
                                {
                                    self.status = match android::launch_app(
                                        &app.package_name,
                                        &app.activity_name,
                                    ) {
                                        Ok(()) => format!("Açılıyor: {}", app.label),
                                        Err(error) => format!("{} açılamadı: {error}", app.label),
                                    };
                                }

                                if (position + 1) % 4 == 0 {
                                    ui.end_row();
                                }
                            }
                        });
                });

            ui.add_space(10.0);
            ui.label(
                RichText::new(&self.status)
                    .size(11.0)
                    .color(Color32::from_rgb(111, 190, 184)),
            );
        });
    }
}
