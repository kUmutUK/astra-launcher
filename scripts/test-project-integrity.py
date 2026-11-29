#!/usr/bin/env python3
"""Source-level invariants for Rust launcher logic and the minimal Android Activity host."""
from pathlib import Path
import re
import sys
import tomllib
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"
APP_BUILD = ROOT / "app/build.gradle.kts"
CARGO = ROOT / "native/Cargo.toml"
SOURCE_VERSION = ROOT / "SOURCE_VERSION"


def fail(message: str) -> None:
    print(f"FAIL: {message}", file=sys.stderr)
    raise SystemExit(1)


def require_contains(path: Path, needles: tuple[str, ...]) -> str:
    if not path.exists():
        fail(f"required source file is missing: {path.relative_to(ROOT)}")
    content = path.read_text(encoding="utf-8")
    for needle in needles:
        if needle not in content:
            fail(f"{path.relative_to(ROOT)} is missing required marker: {needle}")
    return content


manifest = ET.parse(MANIFEST).getroot()
android_ns = "{http://schemas.android.com/apk/res/android}"
application = manifest.find("application")
if application is None:
    fail("manifest application element is missing")
if application.get(android_ns + "theme") != "@style/Theme.Astra":
    fail("application must use the AppCompat-backed Theme.Astra theme")

activities = application.findall("activity")
home_activities = []
for activity in activities:
    for intent_filter in activity.findall("intent-filter"):
        actions = {node.get(android_ns + "name") for node in intent_filter.findall("action")}
        categories = {node.get(android_ns + "name") for node in intent_filter.findall("category")}
        if (
            "android.intent.action.MAIN" in actions
            and "android.intent.category.HOME" in categories
            and "android.intent.category.DEFAULT" in categories
        ):
            home_activities.append((activity, categories))

if len(home_activities) != 1:
    fail(f"expected one HOME activity, found {len(home_activities)}")
home, categories = home_activities[0]
if home.get(android_ns + "name") != ".AstraGameActivity":
    fail("HOME must use AstraGameActivity, a concrete GameActivity subclass")
if home.get(android_ns + "exported") != "true":
    fail("HOME activity must be exported")
if home.get(android_ns + "launchMode") != "singleTask":
    fail("HOME activity must be a reusable singleTask entry")
if home.get(android_ns + "taskAffinity") != "":
    fail("HOME activity must use the dedicated empty task affinity")
if home.get(android_ns + "theme") != "@style/Theme.Astra":
    fail("HOME activity must explicitly use the AppCompat-backed Theme.Astra theme")
if "android.intent.category.LAUNCHER_APP" not in categories:
    fail("HOME filter must expose LAUNCHER_APP category")
if "android.intent.category.LAUNCHER" not in {
    node.get(android_ns + "name")
    for intent_filter in home.findall("intent-filter")
    for node in intent_filter.findall("category")
}:
    fail("GameActivity must remain directly launchable for first-run setup")

metadata = {
    item.get(android_ns + "name"): item.get(android_ns + "value")
    for item in home.findall("meta-data")
}
if metadata.get("android.app.lib_name") != "astra_launcher":
    fail("GameActivity must load the Rust shared library named astra_launcher")

manifest_text = MANIFEST.read_text(encoding="utf-8")
if "QUERY_ALL_PACKAGES" in manifest_text:
    fail("broad QUERY_ALL_PACKAGES permission is not allowed")

java_root = ROOT / "app/src/main/java"
kotlin_sources = [path for path in java_root.rglob("*.kt") if path.is_file()] if java_root.exists() else []
java_sources = [path for path in java_root.rglob("*.java") if path.is_file()] if java_root.exists() else []
expected_host = java_root / "dev/kumutuk/astra/AstraGameActivity.java"
if kotlin_sources:
    fail("Astra-owned Kotlin sources are not allowed: " +
         ", ".join(str(path.relative_to(ROOT)) for path in kotlin_sources))
if java_sources != [expected_host]:
    fail("only the minimal GameActivity startup shim may be Java: " +
         ", ".join(str(path.relative_to(ROOT)) for path in java_sources))
host_source = require_contains(expected_host, (
    "package dev.kumutuk.astra;",
    "extends GameActivity",
    'System.loadLibrary("astra_launcher")',
))
if "void " in host_source or "@Override" in host_source:
    fail("the Java Activity shim must not contain launcher methods or application logic")

cargo = tomllib.loads(require_contains(CARGO, (
    'name = "astra-launcher-native"',
    'crate-type = ["cdylib", "rlib"]',
    'eframe = { version = "=0.37.0"',
    'winit = { version = "=0.30.13"',
    'jni = "=0.22.4"',
)))
if cargo["package"]["edition"] != "2024":
    fail("Rust application crate must use edition 2024")

toolchain = require_contains(ROOT / "rust-toolchain.toml", ('channel = "1.95.0"',))
for target in (
    "aarch64-linux-android",
    "armv7-linux-androideabi",
    "i686-linux-android",
    "x86_64-linux-android",
):
    if target not in toolchain:
        fail(f"Rust Android target missing: {target}")

require_contains(ROOT / "native/src/lib.rs", (
    "pub fn android_main",
    "eframe::run_native",
    "mod domain;",
    "mod platform;",
    "mod ui;",
))
require_contains(ROOT / "native/src/domain.rs", (
    "pub struct LauncherSettings",
    "pub fn toggle_key",
    "pub fn move_key",
    "pub fn select_desktop_keys",
    "pub fn normalize_search",
    "pub fn split_home_pages",
    "pub fn normalize_folder_name",
    "#[cfg(test)]",
))
require_contains(ROOT / "native/src/platform/android.rs", (
    "LauncherApps enumerates",
    "getActivityList",
    "RoleManager",
    "createRequestRoleIntent",
    "startMainActivity",
    "favorite_components",
    "home_pinned_components",
    "large_folder_components",
    "large_folder_name_",
    "launcher_mode",
    "getPixels",
))
require_contains(ROOT / "native/src/ui.rs", (
    "pub struct AstraLauncher",
    "fn draw_home",
    "fn draw_drawer",
    "fn draw_folder",
    "fn draw_settings",
    "fn draw_dock",
    "fn toggle_folder_app",
    "fn launch",
))

require_contains(ROOT / "app/src/main/res/values/styles.xml", (
    '<style name="Theme.Astra" parent="Theme.AppCompat.Light.NoActionBar">',
))

app_build = require_contains(APP_BUILD, (
    'versionName = "0.19.0-dev"',
    "versionCode = 39",
    'ndkVersion = "28.2.13676358"',
    'implementation("androidx.games:games-activity:4.4.2")',
    "buildRustAndroid",
    'tasks.named("preBuild")',
))
if "org.jetbrains.kotlin" in app_build or "kotlin.compose" in app_build.lower():
    fail("Android app Gradle configuration must not apply Kotlin or Compose plugins")

version = SOURCE_VERSION.read_text(encoding="utf-8").strip()
if version != "0.19.0-dev":
    fail("SOURCE_VERSION must match the Rust application version")

require_contains(ROOT / ".github/workflows/check.yml", (
    "cargo fmt --manifest-path native/Cargo.toml -- --check",
    "cargo test --manifest-path native/Cargo.toml",
    "lintDebug",
    "assembleDebug",
    "assemblePreview",
    "ndk;28.2.13676358",
))
require_contains(ROOT / ".github/workflows/release.yml", (
    "cargo test --manifest-path native/Cargo.toml",
    "lintRelease",
    "assembleRelease",
    "GITHUB_SHA",
    "merge-base --is-ancestor",
))
for workflow_path in (ROOT / ".github/workflows").glob("*.yml"):
    workflow_text = workflow_path.read_text(encoding="utf-8")
    if "toolchain: 1.95.0" not in workflow_text:
        fail(f"{workflow_path.name} must install the pinned Rust toolchain")
    if "gradle-version: '9.9.2'" not in workflow_text:
        fail(f"{workflow_path.name} must use Gradle 9.9.2")
    for line_number, line in enumerate(workflow_text.splitlines(), 1):
        if " uses: " in f" {line}" and not re.search(
            r"uses:\s+[^@\s]+@[0-9a-f]{40}(?:\s+#|\s*$)", line
        ):
            fail(f"{workflow_path.name}:{line_number} action is not pinned to a commit SHA")

build_script = require_contains(ROOT / "scripts/build-rust-android.sh", (
    "aarch64-linux-android",
    "armv7-linux-androideabi",
    "i686-linux-android",
    "x86_64-linux-android",
    "libastra_launcher.so",
))
if "--locked" in build_script:
    fail("Android Rust build must not require an uncommitted Cargo.lock")

wrapper_path = ROOT / "gradle/wrapper/gradle-wrapper.properties"
wrapper = require_contains(wrapper_path, (
    "gradle-9.9.2-bin.zip",
    "distributionSha256Sum=",
))
if not re.search(r"(?m)^distributionSha256Sum=[0-9a-f]{64}$", wrapper):
    fail("Gradle wrapper must pin the distribution SHA-256")

print("OK: Rust launcher logic, minimal GameActivity host, Android HOME manifest, JNI bridge, NDK packaging and CI gates.")
