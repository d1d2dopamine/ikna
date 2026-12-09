# ikna 0.16.0 press

This release switches the default look to a softer Coffee palette, makes desktop navigation and study sessions behave more naturally, fixes several audio and rendering bugs on Android and Windows, and adds onboarding language selection.

## Visual refresh and card customization

- Switched the default theme to a softer Coffee palette and refreshed the app icons, banners, and Windows NSIS installer graphics to match.
- Added selectable app icon colors on Android and Desktop.
- Added card appearance customization with a live deck preview and deck tint propagation.
- Unified card and control corners around 12/8/6dp shapes and added a centered card stack that shows the real next card behind the active one.
- Kept the card prompt at a fixed vertical position on reveal so text does not jump while studying.
- Enforced at least 4.5:1 primary button contrast on mid-luminance palettes like Ember.

## Desktop comfort and layout cleanup

- Reworked the desktop navigation dock, deck sidebar, dock tooltips, and keyboard shortcuts so they fit desktop use better, and removed the top dock toggle.
- Cleared desktop title bar overlaps across all panes and in fullscreen study mode.
- Fixed dark hover flashes on deck rows, clipped deck hover actions symmetrically, and added a scroll-to-top button on long Desktop and Android screens.
- Redesigned the Settings tabs, deck screen, button hierarchy, 3x3 backgrounds, and About screen.
- Replaced the memory maturity bar with a donut ring and cleaned up the detailed journal layout.
- Updated the Profile tab with generative avatars, a more compact date line, and earned-only badges, and removed the dashed signal frame and global DEV pill.

## Localization, onboarding, and Developer Mode

- Made the Windows build follow the system user locale automatically and added a language picker during onboarding.
- Simplified Developer Mode to a single Showcase toggle with European sample decks, time simulation, and balanced due cards across decks.

## Performance, audio, and reliability

- Fixed phantom click loops during desktop study sessions and stopped Android `AudioTrack` idle underruns, alongside tuned tactile sound cues and `nanoTime` click debouncing.
- Stopped duplicate stats loads, debounced deck renames, and memoized Android session cards as well as catalog and stats UI.
- Batched `SessionReader` SQL `IN` queries and reduced unnecessary SQLite work, image decoding, rendering passes, and background wakeups.

## Downloads

| Platform | File |
| --- | --- |
| Android 10+ (arm64) | `ikna-android-arm64.apk` |
| Android 10+ (32-bit ARM) | `ikna-android-legacy32.apk` |
| Windows x64 (Installer) | `ikna-windows-x64-setup.exe` |
| Windows x64 (Portable) | `ikna-windows-x64-portable.zip` |
| Linux x86_64 | `ikna-linux-x86_64.AppImage` |
