# Astra visual and interaction direction

Astra keeps the broad home-screen ideas that motivated the project: a glanceable
clock/date card, familiar app grid, searchable app drawer, named folders and a
compact favorites dock. The graphite/teal/rose/gold palette and restrained
rounded surfaces remain, but all Astra-owned screen rendering now runs in
Rust/egui.

The first Rust port focuses on a reliable native HOME foundation:

- Clock/date hero card and Turkish greeting.
- Searchable drawer and Turkish-insensitive matching.
- Standard desktop and pinned-shortcut desktop modes.
- Stable five-item favorites dock with one-step reordering.
- Two named large folders with up to nine apps each.
- Real installed-app discovery, icons and application launch through public
  Android APIs.
- Soft keyboard support through the AndroidX GameActivity host.

The existing 72-degree split Roll animation was written in Compose and is not
being represented as already ported. The Rust UI has its own page navigation;
the split-icon cylindrical transition remains a visual parity milestone until
it is recreated and measured in the Rust renderer. The same applies to the
previous Compose animation-specific tuning.

Astra does not copy proprietary HarmonyOS/HONOR code, assets or private APIs.
It does not require root or firmware changes. It requests the standard Android
HOME role with explicit user consent.

## Android and Recents boundary

HOME role selection and app launching use public Android APIs. A third-party
launcher cannot grant itself signature-protected Quickstep/Overview privileges.
If MagicOS keeps control of its native Recents animation, that behavior may
require OEM/system integration and is independent of the UI language.

## Validation

See `docs/VALIDATION.md`. CI success is not evidence of a physical HONOR 200
test. Do not mark page animation parity, smoothness or MagicOS Recents behavior
as complete until they are measured on the device.
