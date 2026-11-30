//! Platform-independent launcher catalog helpers.

use std::ops::Range;

pub const DESKTOP_PAGE_SIZE: usize = 16;
pub const MAX_FAVORITES: usize = 5;

#[derive(Clone, Debug, Eq, PartialEq)]
pub struct LauncherApp {
    pub label: String,
    pub package_name: String,
    pub activity_name: String,
}

impl LauncherApp {
    pub fn component_key(&self) -> String {
        format!("{}/{}", self.package_name, self.activity_name)
    }
}

/// Normalize Turkish letters for accent-insensitive launcher search.
pub fn normalize_search(value: &str) -> String {
    value
        .chars()
        .flat_map(char::to_lowercase)
        .map(|ch| match ch {
            'ı' | 'i' => 'i',
            'ş' => 's',
            'ğ' => 'g',
            'ü' => 'u',
            'ö' => 'o',
            'ç' => 'c',
            other => other,
        })
        .collect()
}

/// Return matching catalog indices while preserving catalog order.
pub fn matching_indices(apps: &[LauncherApp], query: &str) -> Vec<usize> {
    let needle = normalize_search(query.trim());
    apps.iter()
        .enumerate()
        .filter_map(|(index, app)| {
            if needle.is_empty() || normalize_search(&app.label).contains(&needle) {
                Some(index)
            } else {
                None
            }
        })
        .collect()
}

/// Keep ordering deterministic when labels are equal.
pub fn sort_apps(apps: &mut [LauncherApp]) {
    apps.sort_by_cached_key(|app| {
        (
            normalize_search(&app.label),
            app.package_name.clone(),
            app.activity_name.clone(),
        )
    });
}

/// Return a clamped half-open range for one page.
pub fn page_bounds(item_count: usize, page: usize, page_size: usize) -> Range<usize> {
    if page_size == 0 {
        return 0..0;
    }

    let start = page.saturating_mul(page_size).min(item_count);
    start..start.saturating_add(page_size).min(item_count)
}

/// Toggle a favorite key, refusing additions after the five-slot limit.
/// Returns true when added and false when removed.
pub fn toggle_favorite(
    favorites: &mut Vec<String>,
    component_key: &str,
) -> Result<bool, FavoriteLimitReached> {
    if let Some(index) = favorites.iter().position(|key| key == component_key) {
        favorites.remove(index);
        return Ok(false);
    }

    if favorites.len() >= MAX_FAVORITES {
        return Err(FavoriteLimitReached);
    }

    favorites.push(component_key.to_owned());
    Ok(true)
}

#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub struct FavoriteLimitReached;

#[cfg(test)]
mod tests {
    use super::*;

    fn app(label: &str, package_name: &str) -> LauncherApp {
        LauncherApp {
            label: label.to_owned(),
            package_name: package_name.to_owned(),
            activity_name: format!("{package_name}.MainActivity"),
        }
    }

    #[test]
    fn search_matches_turkish_diacritics_case_insensitively() {
        let apps = vec![
            app("ŞAŞE", "dev.example.one"),
            app("Ayarlar", "dev.example.two"),
        ];
        assert_eq!(matching_indices(&apps, "sase"), vec![0]);
        assert_eq!(matching_indices(&apps, "AYAR"), vec![1]);
    }

    #[test]
    fn empty_search_returns_every_app() {
        let apps = vec![app("A", "a"), app("B", "b"), app("C", "c")];
        assert_eq!(matching_indices(&apps, "  ").len(), 3);
    }

    #[test]
    fn page_bounds_clamp_to_catalog_length() {
        assert_eq!(page_bounds(35, 0, 16), 0..16);
        assert_eq!(page_bounds(35, 1, 16), 16..32);
        assert_eq!(page_bounds(35, 2, 16), 32..35);
        assert_eq!(page_bounds(35, 9, 16), 35..35);
        assert_eq!(page_bounds(35, 0, 0), 0..0);
    }

    #[test]
    fn favorite_limit_is_enforced_and_removals_always_work() {
        let mut favorites = Vec::new();
        for index in 0..MAX_FAVORITES {
            assert_eq!(
                toggle_favorite(&mut favorites, &format!("app.{index}")),
                Ok(true)
            );
        }

        assert_eq!(
            toggle_favorite(&mut favorites, "app.extra"),
            Err(FavoriteLimitReached)
        );
        assert_eq!(toggle_favorite(&mut favorites, "app.2"), Ok(false));
        assert_eq!(favorites.len(), MAX_FAVORITES - 1);
    }

    #[test]
    fn sorting_is_deterministic_for_equal_labels() {
        let mut apps = vec![
            app("Ayarlar", "z.settings"),
            app("Ayarlar", "a.settings"),
        ];
        sort_apps(&mut apps);
        assert_eq!(apps[0].package_name, "a.settings");
    }
}
