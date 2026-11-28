# HarmonyOS-inspired home-screen design

## Intent

Astra remains a native Android launcher. This visual direction takes broad interaction patterns from Huawei's published HarmonyOS home-screen guidance without copying proprietary assets, private system components, icons, or code.

Huawei's public home-screen material highlights service widgets/cards, large folders, a shortcut bar, and a page indicator. The current Astra pass adopts the card-led information hierarchy and spacious rounded surfaces first. See:

- [HUAWEI Support — Home Screen Overview](https://consumer.huawei.com/en/support/content/en-us15975200/)
- [Huawei Developer — Service Widget](https://developer.huawei.com/consumer/en/doc/doccenter-ux-design/system-features-service-widget-0000002087671904)
- [Huawei Developer — UI Design Introduction](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/ui-design-introduction/)

## Current 0.3.1-dev visual and interaction pass

- Soft cool-toned gradient background with low-contrast ambient color fields.
- Rounded translucent-feeling cards with restrained elevation.
- Large live clock and localized Turkish date.
- Time-aware greeting (morning / daytime / evening).
- Two information cards for today's date and the number of launchable apps; each has a 116dp minimum height and may grow with its content.
- Rounded search surface.
- Four-column launchable-app grid with larger native app icons.
- Five-item favorites dock below the app grid, with stable user-defined order.
- Long-press an app tile to pin/unpin it; a small star marker identifies pinned apps.
- Tap a dock shortcut to launch it; long-press a dock shortcut to remove it.
- Favorites persist in app-private SharedPreferences across activity/process restarts.
- Dock limit is five entries; attempting to add a sixth leaves the existing order unchanged and shows a brief message.
- Light status and navigation bar icon contrast.

The date and app-count cards are local UI summaries, not Huawei service widgets. No weather, calendar events, AI suggestions, or other external data is fabricated.

## Deliberate scope boundaries

This is a visual adaptation, not an attempt to reproduce HarmonyOS internals. The current pass does not yet implement resizable service widgets, large-folder editing, cross-page home navigation, drag-to-reorder dock shortcuts, or HarmonyOS-only system services. Those are separate milestones and must use public Android APIs where available.

The app remains a standard Android `ROLE_HOME` application. It does not replace firmware, require root, remove the HONOR launcher, or claim access to private HONOR/Huawei APIs.

## Validation

The 0.1.0-dev APK was reported by the owner to pass five basic HONOR 200 smoke tests; the owner also confirmed a successful 0.2.0-dev build. Those results do not verify the 0.3.0-dev favorites dock or this 0.3.1-dev summary-card sizing hotfix. Rebuild this revision, run Lint and unit tests, install it on the HONOR 200, and verify both card detail rows, pin/unpin, dock launch, capacity handling and persistence before marking this increment as device-validated.
