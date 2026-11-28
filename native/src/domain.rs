use std::collections::HashSet;

use serde::{Deserialize, Serialize};
use unicode_normalization::{UnicodeNormalization, char::is_combining_mark};

pub const MAX_FAVORITES: usize = 5;
pub const MAX_HOME_SHORTCUTS: usize = 48;
pub const MAX_LARGE_FOLDERS: usize = 2;
pub const LARGE_FOLDER_CAPACITY: usize = 9;
pub const MAX_FOLDER_APPS: usize = MAX_LARGE_FOLDERS * LARGE_FOLDER_CAPACITY;
pub const HOME_PAGE_CAPACITY: usize = 16;
pub const HOME_WIDGET_PAGE_CAPACITY: usize = 12;
pub const HOME_WIDGET_FOLDER_PAGE_CAPACITY: usize = 4;
pub const ICON_SIZE: usize = 64;

#[derive(Clone, Debug, Default, PartialEq, Eq)]
pub struct AppInfo {
    pub key: String,
    pub label: String,
    pub icon_rgba: Vec<u8>,
}

#[derive(Clone, Debug, Serialize, Deserialize, PartialEq, Eq)]
#[serde(default)]
pub struct LauncherSettings {
    pub favorites: Vec<String>,
    pub pinned: Vec<String>,
    pub folder_apps: Vec<String>,
    pub folder_names: Vec<String>,
    pub mode: String,
}

impl Default for LauncherSettings {
    fn default() -> Self {
        Self {
            favorites: Vec::new(),
            pinned: Vec::new(),
            folder_apps: Vec::new(),
            folder_names: vec!["Klasör 1".to_owned(), "Klasör 2".to_owned()],
            mode: "standard".to_owned(),
        }
    }
}

impl LauncherSettings {
    pub fn normalize(&mut self) {
        self.favorites = normalize_keys(&self.favorites, MAX_FAVORITES);
        self.pinned = normalize_keys(&self.pinned, MAX_HOME_SHORTCUTS);
        self.folder_apps = normalize_keys(&self.folder_apps, MAX_FOLDER_APPS);
        self.folder_names = (0..MAX_LARGE_FOLDERS)
            .map(|index| {
                self.folder_names
                    .get(index)
                    .map(|name| normalize_folder_name(index, name))
                    .unwrap_or_else(|| default_folder_name(index))
            })
            .collect();
        if self.mode != "drawer" {
            self.mode = "standard".to_owned();
        }
    }
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct ToggleResult {
    pub pinned: bool,
    pub limit_reached: bool,
}

pub fn normalize_keys(keys: &[String], limit: usize) -> Vec<String> {
    let mut seen = HashSet::new();
    keys.iter()
        .filter(|key| !key.trim().is_empty())
        .filter(|key| seen.insert((*key).clone()))
        .take(limit)
        .cloned()
        .collect()
}

pub fn toggle_key(keys: &mut Vec<String>, key: &str, limit: usize) -> ToggleResult {
    if key.trim().is_empty() || limit == 0 {
        return ToggleResult {
            pinned: false,
            limit_reached: false,
        };
    }

    *keys = normalize_keys(keys, limit);
    if let Some(index) = keys.iter().position(|candidate| candidate == key) {
        keys.remove(index);
        ToggleResult {
            pinned: false,
            limit_reached: false,
        }
    } else if keys.len() >= limit {
        ToggleResult {
            pinned: false,
            limit_reached: true,
        }
    } else {
        keys.push(key.to_owned());
        ToggleResult {
            pinned: true,
            limit_reached: false,
        }
    }
}

pub fn move_key(keys: &mut Vec<String>, key: &str, offset: i32, limit: usize) {
    *keys = normalize_keys(keys, limit);
    if !(-1..=1).contains(&offset) || offset == 0 || keys.len() < 2 {
        return;
    }

    let Some(from) = keys.iter().position(|candidate| candidate == key) else {
        return;
    };
    let to = (from as i32 + offset).clamp(0, keys.len() as i32 - 1) as usize;
    if to != from {
        let moved = keys.remove(from);
        keys.insert(to, moved);
    }
}

pub fn retain_launchable(keys: &[String], available: &HashSet<String>, limit: usize) -> Vec<String> {
    normalize_keys(
        &keys
            .iter()
            .filter(|key| available.contains(*key))
            .cloned()
            .collect::<Vec<_>>(),
        limit,
    )
}

pub fn select_desktop_keys(
    mode: &str,
    all_keys: &[String],
    pinned_keys: &[String],
    folder_keys: &[String],
) -> Vec<String> {
    let source = if mode == "drawer" {
        pinned_keys
    } else {
        all_keys
    };
    let folders: HashSet<&str> = folder_keys.iter().map(String::as_str).collect();
    let mut seen = HashSet::new();
    source
        .iter()
        .filter(|key| !key.trim().is_empty())
        .filter(|key| !folders.contains(key.as_str()))
        .filter(|key| seen.insert(key.as_str()))
        .cloned()
        .collect()
}

pub fn split_home_pages(keys: &[String], first_page_size: usize) -> Vec<Vec<String>> {
    if keys.is_empty() {
        return Vec::new();
    }
    let mut pages = vec![keys.iter().take(first_page_size).cloned().collect::<Vec<_>>()];
    let mut remaining = keys.iter().skip(first_page_size);
    loop {
        let page = remaining
            .by_ref()
            .take(HOME_PAGE_CAPACITY)
            .cloned()
            .collect::<Vec<_>>();
        if page.is_empty() {
            break;
        }
        pages.push(page);
    }
    pages
}

pub fn normalize_search(text: &str) -> String {
    let mut folded = String::with_capacity(text.len());
    for character in text.chars() {
        match character {
            'İ' | 'ı' => folded.push('i'),
            _ => folded.extend(character.to_lowercase()),
        }
    }
    folded.nfd().filter(|character| !is_combining_mark(*character)).collect()
}

pub fn matches_app_query(app: &AppInfo, raw_query: &str) -> bool {
    let query = normalize_search(raw_query.trim());
    query.is_empty()
        || normalize_search(&app.label).contains(&query)
        || normalize_search(&app.key).contains(&query)
}

fn turkish_character_rank(character: char) -> u16 {
    match character {
        'a' => 1, 'b' => 2, 'c' => 3, 'ç' => 4, 'd' => 5,
        'e' => 6, 'f' => 7, 'g' => 8, 'ğ' => 9, 'h' => 10,
        'ı' => 11, 'i' => 12, 'j' => 13, 'k' => 14, 'l' => 15,
        'm' => 16, 'n' => 17, 'o' => 18, 'ö' => 19, 'p' => 20,
        'r' => 21, 's' => 22, 'ş' => 23, 't' => 24, 'u' => 25,
        'ü' => 26, 'v' => 27, 'y' => 28, 'z' => 29,
        other => 100 + other as u16,
    }
}

pub fn sort_apps_turkish(apps: &mut [AppInfo]) {
    apps.sort_by_cached_key(|app| {
        let mut lowercase = String::with_capacity(app.label.len());
        for character in app.label.chars() {
            match character {
                'I' => lowercase.push('ı'),
                'İ' => lowercase.push('i'),
                _ => lowercase.extend(character.to_lowercase()),
            }
        }
        lowercase.chars().map(turkish_character_rank).collect::<Vec<_>>()
    });
}

pub fn default_folder_name(index: usize) -> String {
    format!("Klasör {}", index + 1)
}

pub fn normalize_folder_name(index: usize, raw: &str) -> String {
    let collapsed = raw.split_whitespace().collect::<Vec<_>>().join(" ");
    let name = collapsed.chars().take(18).collect::<String>();
    if name.is_empty() {
        default_folder_name(index)
    } else {
        name
    }
}

pub fn greeting_for_hour(hour: u32) -> &'static str {
    match hour {
        5..=11 => "GÜNAYDIN",
        12..=17 => "İYİ GÜNLER",
        _ => "İYİ AKŞAMLAR",
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn keys(values: &[&str]) -> Vec<String> {
        values.iter().map(|value| (*value).to_owned()).collect()
    }

    fn app(label: &str, key: &str) -> AppInfo {
        AppInfo { label: label.to_owned(), key: key.to_owned(), icon_rgba: Vec::new() }
    }

    #[test]
    fn favorites_toggle_preserves_order_and_limit() {
        let mut current = keys(&["a", "b", "c", "d", "e"]);
        let result = toggle_key(&mut current, "f", MAX_FAVORITES);
        assert!(result.limit_reached);
        assert_eq!(current, keys(&["a", "b", "c", "d", "e"]));

        let removed = toggle_key(&mut current, "c", MAX_FAVORITES);
        assert!(!removed.pinned);
        assert_eq!(current, keys(&["a", "b", "d", "e"]));
    }

    #[test]
    fn move_key_only_changes_one_neighbor() {
        let mut current = keys(&["a", "b", "c"]);
        move_key(&mut current, "c", -1, 5);
        assert_eq!(current, keys(&["a", "c", "b"]));
        move_key(&mut current, "a", -1, 5);
        assert_eq!(current, keys(&["a", "c", "b"]));
    }

    #[test]
    fn settings_normalize_limits_and_names() {
        let mut settings = LauncherSettings {
            favorites: keys(&["a", "a", "b", "c", "d", "e", "f"]),
            pinned: keys(&["a", "a", "b"]),
            folder_apps: keys(&["f1", "f2"]),
            folder_names: vec!["".to_owned()],
            mode: "invalid".to_owned(),
        };
        settings.normalize();
        assert_eq!(settings.favorites.len(), MAX_FAVORITES);
        assert_eq!(settings.pinned, keys(&["a", "b"]));
        assert_eq!(settings.folder_names, vec!["Klasör 1", "Klasör 2"]);
        assert_eq!(settings.mode, "standard");
    }

    #[test]
    fn standard_and_drawer_desktop_projection() {
        let all = keys(&["a", "b", "c"]);
        let pinned = keys(&["c", "a"]);
        let folders = keys(&["b"]);
        assert_eq!(select_desktop_keys("standard", &all, &pinned, &folders), keys(&["a", "c"]));
        assert_eq!(select_desktop_keys("drawer", &all, &pinned, &folders), keys(&["c", "a"]));
    }

    #[test]
    fn search_handles_turkish_i_and_combining_marks() {
        assert_eq!(normalize_search("İLETİLER"), "iletiler");
        assert_eq!(normalize_search("ÇAĞRI"), "cagri");
        assert!(matches_app_query(&app("Müzik", "com.example.player"), "muzik"));
        assert!(matches_app_query(&app("Müzik", "com.example.player"), "Müzik"));
        assert!(!matches_app_query(&app("Kamera", "com.android.camera"), "takvim"));
    }

    #[test]
    fn folder_name_is_trimmed_and_limited_by_unicode_scalar() {
        assert_eq!(normalize_folder_name(0, "   Oyunlar   ve   Araçlar  "), "Oyunlar ve Araçlar");
        assert_eq!(normalize_folder_name(0, "😀".repeat(25).as_str()).chars().count(), 18);
        assert_eq!(normalize_folder_name(1, "  "), "Klasör 2");
    }

    #[test]
    fn split_pages_keep_first_page_compact() {
        let apps = (0..40).map(|index| index.to_string()).collect::<Vec<_>>();
        let pages = split_home_pages(&apps, HOME_WIDGET_PAGE_CAPACITY);
        assert_eq!(pages[0].len(), HOME_WIDGET_PAGE_CAPACITY);
        assert_eq!(pages[1].len(), HOME_PAGE_CAPACITY);
        assert_eq!(pages[2].len(), HOME_PAGE_CAPACITY - 4);
    }

    #[test]
    fn turkish_sort_uses_dotted_and_dotless_i_order() {
        let mut apps = vec![app("İzmir", "c"), app("Iğdır", "b"), app("Adana", "a")];
        sort_apps_turkish(&mut apps);
        assert_eq!(apps[0].label, "Adana");
        assert_eq!(apps[1].label, "Iğdır");
        assert_eq!(apps[2].label, "İzmir");
    }

    #[test]
    fn greeting_has_expected_boundaries() {
        assert_eq!(greeting_for_hour(4), "İYİ AKŞAMLAR");
        assert_eq!(greeting_for_hour(5), "GÜNAYDIN");
        assert_eq!(greeting_for_hour(12), "İYİ GÜNLER");
        assert_eq!(greeting_for_hour(18), "İYİ AKŞAMLAR");
    }
}
