//! Platform-independent application catalog and persistent launcher state.

use std::collections::HashSet;
use std::ops::Range;

use serde::{Deserialize, Serialize};
use unicode_normalization::{UnicodeNormalization, char::is_combining_mark};

pub const DESKTOP_PAGE_SIZE: usize = 16;
pub const HOME_WIDGET_PAGE_CAPACITY: usize = 12;
pub const HOME_WIDGET_FOLDER_PAGE_CAPACITY: usize = 4;
pub const HOME_WIDGET_USER_FOLDER_PAGE_CAPACITY: usize = 1;
pub const MAX_FAVORITES: usize = 5;
pub const MAX_HOME_SHORTCUTS: usize = 48;
pub const LARGE_FOLDER_CAPACITY: usize = 9;
pub const MAX_LARGE_FOLDERS: usize = 2;
pub const MAX_FOLDER_APPS: usize = LARGE_FOLDER_CAPACITY * MAX_LARGE_FOLDERS;
pub const MAX_HOME_FOLDERS: usize = 24;
pub const MAX_HOME_FOLDER_APPS: usize = 48;
pub const HOME_FOLDER_ITEM_PREFIX: &str = "folder:";

#[derive(Clone, Debug, Eq, PartialEq)]
pub struct LauncherApp {
    pub label: String,
    pub package_name: String,
    pub activity_name: String,
    /// Android's adaptive icon, already rasterized to PNG by PackageManager.
    pub icon_png: Vec<u8>,
}

impl LauncherApp {
    /// Same stable package/class identity used by Android ComponentName.
    pub fn component_key(&self) -> String {
        format!("{}/{}", self.package_name, self.activity_name)
    }
}

#[derive(Clone, Copy, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum LauncherMode {
    #[default]
    Standard,
    Drawer,
}

#[derive(Clone, Debug, Eq, PartialEq, Serialize, Deserialize)]
pub struct HomeFolder {
    pub id: String,
    pub name: String,
    pub app_keys: Vec<String>,
}

#[derive(Clone, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
pub struct HomeLayoutSnapshot {
    pub order_keys: Vec<String>,
    pub folders: Vec<HomeFolder>,
}

#[derive(Clone, Debug, Eq, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct LauncherSettings {
    pub schema_version: u32,
    pub launcher_mode: LauncherMode,
    pub favorites: Vec<String>,
    pub pinned_apps: Vec<String>,
    pub large_folder_apps: Vec<String>,
    pub large_folder_names: [String; MAX_LARGE_FOLDERS],
    pub home: HomeLayoutSnapshot,
    pub next_folder_id: u64,
}

impl Default for LauncherSettings {
    fn default() -> Self {
        Self {
            schema_version: 1,
            launcher_mode: LauncherMode::Standard,
            favorites: Vec::new(),
            pinned_apps: Vec::new(),
            large_folder_apps: Vec::new(),
            large_folder_names: [
                default_large_folder_name(0),
                default_large_folder_name(1),
            ],
            home: HomeLayoutSnapshot::default(),
            next_folder_id: 1,
        }
    }
}

impl LauncherSettings {
    /// Remove stale package references and repair the top-level home order.
    pub fn reconcile(&mut self, apps: &[LauncherApp]) {
        let available = apps.iter().map(LauncherApp::component_key).collect::<HashSet<_>>();
        if self.home.order_keys.is_empty() {
            self.home.order_keys = apps.iter().map(LauncherApp::component_key).collect();
        }
        self.favorites = retain_available(&self.favorites, &available, MAX_FAVORITES);
        self.pinned_apps = retain_available(&self.pinned_apps, &available, MAX_HOME_SHORTCUTS);
        self.large_folder_apps = retain_available(&self.large_folder_apps, &available, MAX_FOLDER_APPS);
        self.home = reconcile_home_layout(&self.home, &available);
        for (index, name) in self.large_folder_names.iter_mut().enumerate() {
            *name = normalize_large_folder_name(index, name);
        }
    }

    pub fn toggle_favorite(&mut self, key: &str) -> ToggleResult {
        toggle_key(&mut self.favorites, key, MAX_FAVORITES)
    }

    pub fn move_favorite(&mut self, key: &str, offset: i32) {
        if !(-1..=1).contains(&offset) {
            return;
        }
        move_key(&mut self.favorites, key, offset, MAX_FAVORITES);
    }

    pub fn toggle_pinned(&mut self, key: &str) -> ToggleResult {
        toggle_key(&mut self.pinned_apps, key, MAX_HOME_SHORTCUTS)
    }

    pub fn toggle_large_folder(&mut self, key: &str) -> ToggleResult {
        toggle_key(&mut self.large_folder_apps, key, MAX_FOLDER_APPS)
    }

    pub fn rename_large_folder(&mut self, index: usize, raw_name: &str) {
        if let Some(name) = self.large_folder_names.get_mut(index) {
            *name = normalize_large_folder_name(index, raw_name);
        }
    }

    pub fn desktop_app_keys(&self, apps: &[LauncherApp]) -> Vec<String> {
        let all_keys = apps.iter().map(LauncherApp::component_key).collect::<Vec<_>>();
        self.desktop_keys_from_source(&all_keys)
    }

    pub fn desktop_keys_from_source(&self, all_keys: &[String]) -> Vec<String> {
        let source = match self.launcher_mode {
            LauncherMode::Standard => all_keys.to_vec(),
            LauncherMode::Drawer => self.pinned_apps.clone(),
        };
        let excluded = self.large_folder_apps.iter()
            .chain(self.home.folders.iter().flat_map(|folder| folder.app_keys.iter()))
            .cloned()
            .collect::<HashSet<_>>();
        let available = source.into_iter().filter(|key| !excluded.contains(key)).collect::<Vec<_>>();
        let allowed = available.iter().cloned().collect::<HashSet<_>>();
        let mut ordered = unique(self.home.order_keys.iter().filter(|key| allowed.contains(*key)).cloned());
        for key in available {
            if !ordered.contains(&key) {
                ordered.push(key);
            }
        }
        ordered
    }

    pub fn create_home_folder(&mut self, source: &str, target: &str) -> bool {
        if source == target || source.is_empty() || target.is_empty() {
            return false;
        }
        let id = format!("home-{}", self.next_folder_id.max(1));
        self.next_folder_id = self.next_folder_id.saturating_add(1).max(1);
        let next = create_home_folder_from_drop(&self.home, source, target, &id);
        let changed = next != self.home;
        self.home = next;
        changed
    }

    pub fn add_to_home_folder(&mut self, app_key: &str, folder_id: &str) -> bool {
        let next = add_app_to_home_folder(&self.home, app_key, folder_id);
        let changed = next != self.home;
        self.home = next;
        changed
    }

    pub fn remove_from_home_folder(&mut self, app_key: &str, folder_id: &str) -> bool {
        let next = remove_app_from_home_folder(&self.home, app_key, folder_id);
        let changed = next != self.home;
        self.home = next;
        changed
    }

    pub fn rename_home_folder(&mut self, folder_id: &str, raw_name: &str) -> bool {
        let Some(index) = self.home.folders.iter().position(|folder| folder.id == folder_id) else {
            return false;
        };
        let name = normalize_home_folder_name(index, raw_name);
        if self.home.folders[index].name == name {
            return false;
        }
        self.home.folders[index].name = name;
        true
    }

    pub fn move_home_item(&mut self, source: &str, target: &str, after: bool) -> bool {
        let next = move_home_item(&self.home.order_keys, source, target, after);
        let changed = next != self.home.order_keys;
        self.home.order_keys = next;
        changed
    }

    pub fn first_page_capacity(&self) -> usize {
        if !self.home.folders.is_empty() {
            HOME_WIDGET_USER_FOLDER_PAGE_CAPACITY
        } else if !self.large_folder_apps.is_empty() {
            HOME_WIDGET_FOLDER_PAGE_CAPACITY
        } else {
            HOME_WIDGET_PAGE_CAPACITY
        }
    }
}

#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub enum ToggleResult {
    Added,
    Removed,
    LimitReached,
}

fn toggle_key(keys: &mut Vec<String>, key: &str, limit: usize) -> ToggleResult {
    if key.trim().is_empty() {
        return ToggleResult::LimitReached;
    }
    *keys = unique(keys.iter().filter(|item| !item.trim().is_empty()).cloned());
    if let Some(index) = keys.iter().position(|item| item == key) {
        keys.remove(index);
        return ToggleResult::Removed;
    }
    if keys.len() >= limit {
        return ToggleResult::LimitReached;
    }
    keys.push(key.to_owned());
    ToggleResult::Added
}

fn move_key(keys: &mut Vec<String>, key: &str, offset: i32, limit: usize) {
    *keys = unique(keys.iter().filter(|item| !item.trim().is_empty()).cloned());
    keys.truncate(limit);
    let Some(from) = keys.iter().position(|item| item == key) else {
        return;
    };
    let target = (from as i32 + offset).clamp(0, keys.len().saturating_sub(1) as i32) as usize;
    if target != from {
        let item = keys.remove(from);
        keys.insert(target, item);
    }
}

fn unique(values: impl IntoIterator<Item = String>) -> Vec<String> {
    let mut seen = HashSet::new();
    values.into_iter().filter(|value| !value.trim().is_empty() && seen.insert(value.clone())).collect()
}

fn retain_available(keys: &[String], available: &HashSet<String>, limit: usize) -> Vec<String> {
    unique(keys.iter().filter(|key| available.contains(*key)).cloned()).into_iter().take(limit).collect()
}

/// Unicode NFD folding mirrors the old Kotlin search behaviour: dotted/dotless
/// Turkish I and composed/decomposed accents compare consistently.
pub fn normalize_search(value: &str) -> String {
    value
        .replace('İ', "i")
        .to_lowercase()
        .replace('ı', "i")
        .nfd()
        .filter(|character| !is_combining_mark(*character))
        .collect()
}

pub fn matches_app_query(app: &LauncherApp, raw_query: &str) -> bool {
    let query = normalize_search(raw_query.trim());
    query.is_empty()
        || normalize_search(&app.label).contains(&query)
        || normalize_search(&app.package_name).contains(&query)
}

pub fn matching_indices(apps: &[LauncherApp], query: &str) -> Vec<usize> {
    apps.iter().enumerate()
        .filter_map(|(index, app)| matches_app_query(app, query).then_some(index))
        .collect()
}

pub fn sort_apps(apps: &mut [LauncherApp]) {
    apps.sort_by_cached_key(|app| (
        normalize_search(&app.label),
        app.package_name.clone(),
        app.activity_name.clone(),
    ));
}

pub fn page_bounds(item_count: usize, page: usize, page_size: usize) -> Range<usize> {
    if page_size == 0 {
        return 0..0;
    }
    let start = page.saturating_mul(page_size).min(item_count);
    start..start.saturating_add(page_size).min(item_count)
}

pub fn split_home_pages<T: Clone>(items: &[T], first_page_size: usize) -> Vec<Vec<T>> {
    if items.is_empty() || first_page_size == 0 {
        return Vec::new();
    }
    let mut pages = vec![items.iter().take(first_page_size).cloned().collect::<Vec<_>>()];
    pages.extend(items.iter().skip(first_page_size).cloned().collect::<Vec<_>>()
        .chunks(DESKTOP_PAGE_SIZE).map(|chunk| chunk.to_vec()));
    pages
}

pub fn split_into_large_folders<T: Clone>(items: &[T]) -> Vec<Vec<T>> {
    items.iter().take(MAX_FOLDER_APPS).cloned().collect::<Vec<_>>()
        .chunks(LARGE_FOLDER_CAPACITY).map(|chunk| chunk.to_vec()).collect()
}

pub fn default_large_folder_name(index: usize) -> String {
    format!("Klasör {}", index + 1)
}

pub fn normalize_large_folder_name(index: usize, raw_name: &str) -> String {
    let value = raw_name.split_whitespace().collect::<Vec<_>>().join(" ");
    let value = value.chars().take(18).collect::<String>();
    if value.is_empty() { default_large_folder_name(index) } else { value }
}

pub fn normalize_home_folder_name(index: usize, raw_name: &str) -> String {
    let value = raw_name.split_whitespace().collect::<Vec<_>>().join(" ")
        .replace('|', " ").replace(',', " ");
    let value = value.split_whitespace().collect::<Vec<_>>().join(" ")
        .chars().take(18).collect::<String>();
    if value.is_empty() { format!("Klasör {}", index + 1) } else { value }
}

pub fn home_folder_item_key(id: &str) -> String {
    format!("{HOME_FOLDER_ITEM_PREFIX}{id}")
}

pub fn move_home_item(current: &[String], source: &str, target: &str, after: bool) -> Vec<String> {
    if source == target {
        return unique(current.iter().cloned());
    }
    let mut ordered = unique(current.iter().cloned());
    let Some(source_index) = ordered.iter().position(|key| key == source) else { return ordered; };
    if !ordered.iter().any(|key| key == target) { return ordered; }
    ordered.remove(source_index);
    let target_index = ordered.iter().position(|key| key == target).unwrap_or(ordered.len());
    ordered.insert((target_index + usize::from(after)).min(ordered.len()), source.to_owned());
    ordered
}

fn remove_from_source_folder(snapshot: &HomeLayoutSnapshot, app_key: &str) -> HomeLayoutSnapshot {
    let mut next = snapshot.clone();
    let Some(index) = next.folders.iter().position(|folder| folder.app_keys.contains(&app_key.to_owned())) else {
        next.order_keys.retain(|key| key != app_key);
        return next;
    };
    let folder_id = next.folders[index].id.clone();
    let token = home_folder_item_key(&folder_id);
    let token_index = next.order_keys.iter().position(|key| key == &token);
    let remaining = next.folders[index].app_keys.iter().filter(|key| key.as_str() != app_key).cloned().collect::<Vec<_>>();
    if remaining.len() >= 2 {
        next.folders[index].app_keys = remaining;
    } else {
        next.folders.remove(index);
        if let Some(position) = token_index {
            next.order_keys.retain(|key| key != &token);
            for (offset, key) in remaining.into_iter().enumerate() {
                next.order_keys.insert((position + offset).min(next.order_keys.len()), key);
            }
        } else {
            next.order_keys.extend(remaining);
        }
    }
    next.order_keys.retain(|key| key != app_key);
    next
}

pub fn create_home_folder_from_drop(
    current: &HomeLayoutSnapshot,
    source_app_key: &str,
    target_app_key: &str,
    folder_id: &str,
) -> HomeLayoutSnapshot {
    if source_app_key.is_empty() || target_app_key.is_empty()
        || source_app_key == target_app_key || folder_id.is_empty() {
        return current.clone();
    }

    if let Some(target_index) = current.folders.iter().position(|folder| folder.app_keys.contains(&target_app_key.to_owned())) {
        let target_id = current.folders[target_index].id.clone();
        let target = &current.folders[target_index];
        if target.app_keys.contains(&source_app_key.to_owned()) || target.app_keys.len() >= MAX_HOME_FOLDER_APPS {
            return current.clone();
        }
        let mut next = remove_from_source_folder(current, source_app_key);
        let Some(index) = next.folders.iter().position(|folder| folder.id == target_id) else { return current.clone(); };
        next.folders[index].app_keys.push(source_app_key.to_owned());
        next.order_keys.retain(|key| key != source_app_key);
        return next;
    }

    if current.folders.len() >= MAX_HOME_FOLDERS {
        return current.clone();
    }

    let original_order = &current.order_keys;
    let source_anchor = current.folders.iter()
        .find(|folder| folder.app_keys.contains(&source_app_key.to_owned()))
        .and_then(|folder| original_order.iter().position(|key| key == &home_folder_item_key(&folder.id)))
        .or_else(|| original_order.iter().position(|key| key == source_app_key));
    let target_anchor = original_order.iter().position(|key| key == target_app_key);
    let anchor = [source_anchor, target_anchor].into_iter().flatten().min().unwrap_or(original_order.len());
    let mut next = remove_from_source_folder(current, source_app_key);
    next.order_keys.retain(|key| key != target_app_key && key != source_app_key);
    let anchor_key = original_order.iter().skip(anchor).find(|key| next.order_keys.contains(key));
    let insert_at = anchor_key.and_then(|key| next.order_keys.iter().position(|item| item == key)).unwrap_or(next.order_keys.len());
    next.order_keys.insert(insert_at, home_folder_item_key(folder_id));
    next.folders.push(HomeFolder {
        id: folder_id.to_owned(),
        name: normalize_home_folder_name(next.folders.len(), ""),
        app_keys: vec![target_app_key.to_owned(), source_app_key.to_owned()],
    });
    next
}

pub fn add_app_to_home_folder(current: &HomeLayoutSnapshot, app_key: &str, folder_id: &str) -> HomeLayoutSnapshot {
    let Some(target_index) = current.folders.iter().position(|folder| folder.id == folder_id) else { return current.clone(); };
    let target = &current.folders[target_index];
    if target.app_keys.contains(&app_key.to_owned()) || target.app_keys.len() >= MAX_HOME_FOLDER_APPS {
        return current.clone();
    }
    let mut next = remove_from_source_folder(current, app_key);
    let Some(index) = next.folders.iter().position(|folder| folder.id == folder_id) else { return current.clone(); };
    next.folders[index].app_keys.push(app_key.to_owned());
    next.order_keys.retain(|key| key != app_key);
    next
}

pub fn remove_app_from_home_folder(current: &HomeLayoutSnapshot, app_key: &str, folder_id: &str) -> HomeLayoutSnapshot {
    let Some(index) = current.folders.iter().position(|folder| folder.id == folder_id) else { return current.clone(); };
    if !current.folders[index].app_keys.iter().any(|key| key == app_key) {
        return current.clone();
    }
    let mut next = current.clone();
    let token = home_folder_item_key(folder_id);
    let token_index = next.order_keys.iter().position(|key| key == &token);
    let old_keys = next.folders[index].app_keys.clone();
    let remaining = old_keys.iter().filter(|key| key.as_str() != app_key).cloned().collect::<Vec<_>>();
    if remaining.len() >= 2 {
        next.folders[index].app_keys = remaining;
        next.order_keys.retain(|key| key != app_key);
        let at = token_index.map(|position| position + 1).unwrap_or(next.order_keys.len()).min(next.order_keys.len());
        next.order_keys.insert(at, app_key.to_owned());
    } else {
        next.folders.remove(index);
        if let Some(position) = token_index {
            next.order_keys.retain(|key| key != &token);
            for (offset, key) in old_keys.into_iter().enumerate() {
                next.order_keys.insert((position + offset).min(next.order_keys.len()), key);
            }
        } else {
            next.order_keys.extend(old_keys);
        }
    }
    next
}

pub fn reconcile_home_layout(current: &HomeLayoutSnapshot, available: &HashSet<String>) -> HomeLayoutSnapshot {
    let mut seen = HashSet::new();
    let mut folders = Vec::new();
    for (index, folder) in current.folders.iter().take(MAX_HOME_FOLDERS).enumerate() {
        let members = unique(folder.app_keys.iter()
            .filter(|key| available.contains(*key) && seen.insert((*key).clone()))
            .cloned())
            .into_iter().take(MAX_HOME_FOLDER_APPS).collect::<Vec<_>>();
        if members.len() >= 2 {
            folders.push(HomeFolder {
                id: folder.id.clone(),
                name: normalize_home_folder_name(index, &folder.name),
                app_keys: members,
            });
        }
    }
    let folder_ids = folders.iter().map(|folder| folder.id.clone()).collect::<HashSet<_>>();
    let foldered = folders.iter().flat_map(|folder| folder.app_keys.iter().cloned()).collect::<HashSet<_>>();
    let mut order = Vec::new();
    for key in &current.order_keys {
        let valid = if let Some(id) = key.strip_prefix(HOME_FOLDER_ITEM_PREFIX) {
            folder_ids.contains(id)
        } else {
            available.contains(key) && !foldered.contains(key)
        };
        if valid && !order.contains(key) {
            order.push(key.clone());
        }
    }
    for folder in &folders {
        let key = home_folder_item_key(&folder.id);
        if !order.contains(&key) { order.push(key); }
    }
    let mut missing = available.iter().filter(|key| !foldered.contains(*key) && !order.contains(*key)).cloned().collect::<Vec<_>>();
    missing.sort_by_key(|key| normalize_search(key));
    order.extend(missing);
    HomeLayoutSnapshot { order_keys: order, folders }
}

pub fn greeting_for_hour(hour: u32) -> &'static str {
    match hour {
        5..=11 => "GÜNAYDIN",
        12..=17 => "İYİ GÜNLER",
        _ => "İYİ AKŞAMLAR",
    }
}

pub fn entrance_delay_ms(index: usize) -> u64 {
    index.min(18) as u64 * 14
}

pub fn split_fold(page_distance: f32) -> f32 {
    if page_distance <= 0.001 || page_distance >= 0.999 {
        0.0
    } else {
        0.28 * (std::f32::consts::PI * page_distance).sin()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn app(label: &str, package_name: &str) -> LauncherApp {
        LauncherApp {
            label: label.to_owned(),
            package_name: package_name.to_owned(),
            activity_name: format!("{package_name}.MainActivity"),
            icon_png: Vec::new(),
        }
    }

    #[test]
    fn search_is_turkish_case_and_diacritic_insensitive() {
        let apps = vec![app("ŞAŞE", "dev.example.one"), app("Ayarlar", "dev.example.two")];
        assert_eq!(matching_indices(&apps, "sase"), vec![0]);
        assert_eq!(matching_indices(&apps, "AYAR"), vec![1]);
        assert_eq!(matching_indices(&apps, "dev.example.TWO"), vec![1]);
        assert_eq!(normalize_search("ÇÖĞÜŞİı"), "cogusiı".replace('ı', "i"));
    }

    #[test]
    fn page_split_reserves_widget_space_and_keeps_later_pages_full() {
        let pages = split_home_pages(&(0..35).collect::<Vec<_>>(), 12);
        assert_eq!(pages[0].len(), 12);
        assert_eq!(pages[1].len(), 16);
        assert_eq!(pages[2].len(), 7);
    }

    #[test]
    fn favorites_are_ordered_and_bounded() {
        let mut settings = LauncherSettings::default();
        for index in 0..MAX_FAVORITES {
            assert_eq!(settings.toggle_favorite(&format!("app.{index}")), ToggleResult::Added);
        }
        assert_eq!(settings.toggle_favorite("app.extra"), ToggleResult::LimitReached);
        assert_eq!(settings.toggle_favorite("app.2"), ToggleResult::Removed);
        settings.move_favorite("app.4", -1);
        assert_eq!(settings.favorites, ["app.0", "app.1", "app.4", "app.3"]);
    }

    #[test]
    fn pin_and_large_folder_limits_are_enforced() {
        let mut settings = LauncherSettings::default();
        for index in 0..MAX_HOME_SHORTCUTS {
            assert_eq!(settings.toggle_pinned(&format!("app.{index}")), ToggleResult::Added);
        }
        assert_eq!(settings.toggle_pinned("extra"), ToggleResult::LimitReached);
        for index in 0..MAX_FOLDER_APPS {
            assert_eq!(settings.toggle_large_folder(&format!("app.{index}")), ToggleResult::Added);
        }
        assert_eq!(settings.toggle_large_folder("extra"), ToggleResult::LimitReached);
    }

    #[test]
    fn drag_between_two_apps_creates_folder_at_earlier_slot() {
        let current = HomeLayoutSnapshot {
            order_keys: vec!["a".into(), "b".into(), "c".into()],
            folders: vec![],
        };
        let next = create_home_folder_from_drop(&current, "c", "a", "home-1");
        assert_eq!(next.order_keys, vec!["folder:home-1", "b"]);
        assert_eq!(next.folders[0].app_keys, vec!["a", "c"]);
    }

    #[test]
    fn adding_and_removing_home_folder_members_preserves_folder_invariants() {
        let base = HomeLayoutSnapshot {
            order_keys: vec!["folder:home-1".into(), "c".into()],
            folders: vec![HomeFolder { id:"home-1".into(), name:"Klasör 1".into(), app_keys:vec!["a".into(),"b".into()] }],
        };
        let next = add_app_to_home_folder(&base, "c", "home-1");
        assert_eq!(next.folders[0].app_keys, vec!["a","b","c"]);
        let removed = remove_app_from_home_folder(&next, "a", "home-1");
        assert_eq!(removed.folders[0].app_keys, vec!["b","c"]);
        assert!(removed.order_keys.contains(&"a".to_owned()));
    }

    #[test]
    fn removing_member_dissolves_two_app_folder() {
        let base = HomeLayoutSnapshot {
            order_keys: vec!["x".into(), "folder:home-1".into(), "y".into()],
            folders: vec![HomeFolder { id:"home-1".into(), name:"Apps".into(), app_keys:vec!["a".into(),"b".into()] }],
        };
        let next = remove_app_from_home_folder(&base, "a", "home-1");
        assert!(next.folders.is_empty());
        assert_eq!(next.order_keys, vec!["x","a","b","y"]);
    }

    #[test]
    fn reconciliation_prunes_missing_apps_and_adds_new_apps() {
        let current = HomeLayoutSnapshot {
            order_keys: vec!["folder:old".into(), "missing".into()],
            folders: vec![HomeFolder { id:"old".into(), name:"Old".into(), app_keys:vec!["a".into(),"b".into()] }],
        };
        let available = ["a".to_owned(), "c".to_owned()].into_iter().collect();
        let next = reconcile_home_layout(&current, &available);
        assert!(next.folders.is_empty());
        assert!(next.order_keys.contains(&"a".to_owned()));
        assert!(next.order_keys.contains(&"c".to_owned()));
        assert!(!next.order_keys.contains(&"missing".to_owned()));
    }

    #[test]
    fn greeting_and_motion_parameters_match_the_compose_line() {
        assert_eq!(greeting_for_hour(8), "GÜNAYDIN");
        assert_eq!(greeting_for_hour(14), "İYİ GÜNLER");
        assert_eq!(greeting_for_hour(23), "İYİ AKŞAMLAR");
        assert_eq!(entrance_delay_ms(4), 56);
        assert_eq!(entrance_delay_ms(99), 252);
        assert_eq!(split_fold(0.0), 0.0);
        assert!((split_fold(0.5) - 0.28).abs() < 0.001);
    }
}
