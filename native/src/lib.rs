//! Pure launcher rules shared by the Android UI through a small JNI boundary.
//!
//! Keep gesture-frame rendering in Compose. These functions handle discrete,
//! app-owned operations such as search normalization and shortcut ordering.

use std::collections::HashSet;

use jni::objects::{JObject, JString};
use jni::sys::{jboolean, jint, jstring};
use jni::JNIEnv;
use unicode_normalization::char::is_combining_mark;
use unicode_normalization::UnicodeNormalization;

fn decode_keys(serialized: &str) -> Vec<String> {
    if serialized.is_empty() {
        return Vec::new();
    }

    let mut seen = HashSet::new();
    serialized
        .split('\n')
        .filter(|key| seen.insert((*key).to_owned()))
        .map(str::to_owned)
        .collect()
}

fn encode_keys(keys: &[String]) -> String {
    keys.join("\n")
}

/// Toggle a key while preserving first-seen order and enforcing a caller cap.
pub fn toggle_keys(current: &[String], key: &str, max_items: usize) -> Vec<String> {
    let mut seen = HashSet::new();
    let mut normalized = current
        .iter()
        .filter(|entry| seen.insert((*entry).clone()))
        .cloned()
        .collect::<Vec<_>>();

    if normalized.iter().any(|entry| entry == key) {
        normalized.retain(|entry| entry != key);
    } else if normalized.len() < max_items {
        normalized.push(key.to_owned());
    }

    normalized
}

/// Move a key by one adjacent slot, keeping all other relative positions.
pub fn move_key(current: &[String], key: &str, offset: i32, max_items: usize) -> Vec<String> {
    let mut seen = HashSet::new();
    let mut normalized = current
        .iter()
        .filter(|entry| !entry.is_empty() && seen.insert((*entry).clone()))
        .take(max_items)
        .cloned()
        .collect::<Vec<_>>();

    if !(-1..=1).contains(&offset) || offset == 0 {
        return normalized;
    }

    let Some(from) = normalized.iter().position(|entry| entry == key) else {
        return normalized;
    };

    let target =
        (from as i32 + offset).clamp(0, normalized.len().saturating_sub(1) as i32) as usize;
    if target != from {
        let moved = normalized.remove(from);
        normalized.insert(target, moved);
    }
    normalized
}

/// Select desktop entries for Standard or Drawer mode and hide folder members.
pub fn select_desktop_keys(
    mode: &str,
    all_keys: &[String],
    pinned_keys: &[String],
    folder_keys: &[String],
) -> Vec<String> {
    let source = if mode == "standard" {
        all_keys
    } else {
        pinned_keys
    };
    let folders = folder_keys
        .iter()
        .filter(|key| !key.is_empty())
        .cloned()
        .collect::<HashSet<_>>();
    let mut seen = HashSet::new();

    source
        .iter()
        .filter(|key| !key.is_empty())
        .filter(|key| seen.insert((*key).clone()))
        .filter(|key| !folders.contains(*key))
        .cloned()
        .collect()
}

/// Locale-independent search folding with Turkish I handling and NFD marks removed.
pub fn fold_for_search(text: &str) -> String {
    let mut lowercase = String::with_capacity(text.len());
    for character in text.chars() {
        match character {
            'İ' | 'ı' => lowercase.push('i'),
            _ => lowercase.extend(character.to_lowercase()),
        }
    }

    lowercase
        .nfd()
        .filter(|character| !is_combining_mark(*character))
        .collect()
}

pub fn matches_app_query(label: &str, package_name: &str, raw_query: &str) -> bool {
    let query = fold_for_search(raw_query.trim());
    query.is_empty()
        || fold_for_search(label).contains(&query)
        || fold_for_search(package_name).contains(&query)
}

pub fn greeting_for_hour(hour: u8) -> Option<&'static str> {
    match hour {
        0..=4 | 18..=23 => Some("İYİ AKŞAMLAR"),
        5..=11 => Some("GÜNAYDIN"),
        12..=17 => Some("İYİ GÜNLER"),
        _ => None,
    }
}

pub fn default_folder_name(index: usize) -> Option<String> {
    (index < 2).then(|| format!("Klasör {}", index + 1))
}

/// Normalize whitespace and cap names by Unicode scalar value, not UTF-8 byte.
pub fn normalize_folder_name(index: usize, raw_name: &str) -> Option<String> {
    let default = default_folder_name(index)?;
    let collapsed = raw_name
        .trim()
        .split_ascii_whitespace()
        .collect::<Vec<_>>()
        .join(" ");
    let normalized = collapsed.chars().take(18).collect::<String>();
    Some(if normalized.is_empty() {
        default
    } else {
        normalized
    })
}

fn read_java_string(env: &mut JNIEnv<'_>, value: JString<'_>) -> String {
    env.get_string(&value)
        .map(|java_string| java_string.into())
        .unwrap_or_default()
}

fn write_java_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value)
        .map(|java_string| java_string.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeFoldForSearch(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    value: JString<'_>,
) -> jstring {
    let value = read_java_string(&mut env, value);
    write_java_string(&mut env, fold_for_search(&value))
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeMatchesAppQuery(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    label: JString<'_>,
    package_name: JString<'_>,
    query: JString<'_>,
) -> jboolean {
    let label = read_java_string(&mut env, label);
    let package_name = read_java_string(&mut env, package_name);
    let query = read_java_string(&mut env, query);
    u8::from(matches_app_query(&label, &package_name, &query))
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeToggleKeys(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    current: JString<'_>,
    key: JString<'_>,
    max_items: jint,
) -> jstring {
    let current = decode_keys(&read_java_string(&mut env, current));
    let key = read_java_string(&mut env, key);
    let result = toggle_keys(&current, &key, max_items.max(0) as usize);
    write_java_string(&mut env, encode_keys(&result))
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeMoveFavoriteKey(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    current: JString<'_>,
    key: JString<'_>,
    offset: jint,
    max_items: jint,
) -> jstring {
    let current = decode_keys(&read_java_string(&mut env, current));
    let key = read_java_string(&mut env, key);
    let result = move_key(&current, &key, offset, max_items.max(0) as usize);
    write_java_string(&mut env, encode_keys(&result))
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeSelectDesktopAppKeys(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    mode: JString<'_>,
    all_keys: JString<'_>,
    pinned_keys: JString<'_>,
    folder_keys: JString<'_>,
) -> jstring {
    let mode = read_java_string(&mut env, mode);
    let all_keys = decode_keys(&read_java_string(&mut env, all_keys));
    let pinned_keys = decode_keys(&read_java_string(&mut env, pinned_keys));
    let folder_keys = decode_keys(&read_java_string(&mut env, folder_keys));
    let result = select_desktop_keys(&mode, &all_keys, &pinned_keys, &folder_keys);
    write_java_string(&mut env, encode_keys(&result))
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeNormalizeFolderName(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    index: jint,
    raw_name: JString<'_>,
) -> jstring {
    let raw_name = read_java_string(&mut env, raw_name);
    let normalized = usize::try_from(index)
        .ok()
        .and_then(|index| normalize_folder_name(index, &raw_name))
        .unwrap_or_default();
    write_java_string(&mut env, normalized)
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeDefaultFolderName(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    index: jint,
) -> jstring {
    let name = usize::try_from(index)
        .ok()
        .and_then(default_folder_name)
        .unwrap_or_default();
    write_java_string(&mut env, name)
}

#[no_mangle]
pub extern "system" fn Java_dev_kumutuk_astra_NativeCore_nativeGreetingForHour(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    hour: jint,
) -> jstring {
    let greeting = u8::try_from(hour)
        .ok()
        .and_then(greeting_for_hour)
        .unwrap_or_default();
    write_java_string(&mut env, greeting.to_owned())
}

#[cfg(test)]
mod tests {
    use super::*;

    fn keys(values: &[&str]) -> Vec<String> {
        values.iter().map(|value| (*value).to_owned()).collect()
    }

    #[test]
    fn toggle_preserves_order_and_removes_duplicates() {
        assert_eq!(
            toggle_keys(&keys(&["a", "b", "a"]), "c", 5),
            keys(&["a", "b", "c"])
        );
        assert_eq!(toggle_keys(&keys(&["a", "b", "a"]), "a", 5), keys(&["b"]));
    }

    #[test]
    fn toggle_respects_the_five_item_dock_limit() {
        let current = keys(&["a", "b", "c", "d", "e"]);
        assert_eq!(toggle_keys(&current, "f", 5), current);
        assert_eq!(toggle_keys(&current, "c", 5), keys(&["a", "b", "d", "e"]));
    }

    #[test]
    fn move_key_changes_only_the_requested_adjacent_slot() {
        assert_eq!(
            move_key(&keys(&["a", "b", "c"]), "c", -1, 5),
            keys(&["a", "c", "b"])
        );
    }

    #[test]
    fn move_key_clamps_at_edges_and_caps_the_input() {
        assert_eq!(
            move_key(&keys(&["a", "b", "c"]), "a", -1, 2),
            keys(&["a", "b"])
        );
        assert_eq!(
            move_key(&keys(&["a", "b", "c"]), "a", 1, 5),
            keys(&["b", "a", "c"])
        );
    }

    #[test]
    fn standard_and_drawer_modes_choose_their_own_source() {
        assert_eq!(
            select_desktop_keys(
                "standard",
                &keys(&["a", "b", "c"]),
                &keys(&["c"]),
                &keys(&["b"])
            ),
            keys(&["a", "c"])
        );
        assert_eq!(
            select_desktop_keys(
                "drawer",
                &keys(&["a", "b"]),
                &keys(&["c", "a"]),
                &keys(&["a"])
            ),
            keys(&["c"])
        );
    }

    #[test]
    fn search_folds_turkish_i_and_combining_marks() {
        assert_eq!(fold_for_search("İLETİLER"), "iletiler");
        assert_eq!(fold_for_search("ÇAĞRI"), "cagri");
        assert_eq!(fold_for_search("Müzik"), "muzik");
    }

    #[test]
    fn search_accepts_composed_and_decomposed_unicode() {
        assert!(matches_app_query("Müzik", "com.example.player", "muzik"));
        assert!(matches_app_query(
            "Müzik",
            "com.example.player",
            "Mu\u{308}zik"
        ));
        assert!(matches_app_query("Kamera", "com.honor.camera", "   "));
        assert!(!matches_app_query("Kamera", "com.honor.camera", "takvim"));
    }

    #[test]
    fn greetings_cover_every_time_of_day() {
        assert_eq!(greeting_for_hour(4), Some("İYİ AKŞAMLAR"));
        assert_eq!(greeting_for_hour(5), Some("GÜNAYDIN"));
        assert_eq!(greeting_for_hour(11), Some("GÜNAYDIN"));
        assert_eq!(greeting_for_hour(12), Some("İYİ GÜNLER"));
        assert_eq!(greeting_for_hour(17), Some("İYİ GÜNLER"));
        assert_eq!(greeting_for_hour(18), Some("İYİ AKŞAMLAR"));
        assert_eq!(greeting_for_hour(24), None);
    }

    #[test]
    fn folder_names_normalize_whitespace_and_preserve_emoji_code_points() {
        assert_eq!(
            normalize_folder_name(0, "   Oyunlar   \t ve   Araçlar "),
            Some("Oyunlar ve Araçlar".to_owned())
        );
        assert_eq!(
            normalize_folder_name(1, "😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀"),
            Some("😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀".to_owned())
        );
        assert_eq!(
            normalize_folder_name(0, " \t "),
            Some("Klasör 1".to_owned())
        );
        assert_eq!(normalize_folder_name(2, "invalid"), None);
    }
}
