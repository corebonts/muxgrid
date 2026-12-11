# Changelog

All notable changes to **MuxGrid** are documented in this file.

## [0.11.0] — 2026-12-11 — Rules of engagement

### Auto-Record Rules & Live EPG Match Preview
- Added end-to-end Tvheadend **Auto-Record (Autorec)** rule management over HTSP (`autorecEntryAdd`, `autorecEntryUpdate`, `autorecEntryDelete`, `addAutorecEntry`, `updateAutorecEntry`, `deleteAutorecEntry`, `getDvrConfigs`), with live sync in `TvheadendStore` and channel-preservation safeguards when toggling rules.
- Added a client-side **live EPG match preview** (`AutorecMatcher`) mirroring Tvheadend's `dvr_autorec_cmp()` matching rules (title match modes including Contains, Exact, Starts with, and Regex, full-text search, channel/tag scope, days of week, start-time window, duration range, and broadcast type), evaluated against cached EPG data in the server's timezone (`getSysTime`) with clear indicators for already-scheduled timers and server-side-only options.
- Added **Auto-Record management UI on Mobile** (`:feature:mobile`): a new **Rules** tab in Recordings with quick enable/disable switches, a rule editor bottom sheet with expandable advanced options (duplicate handling, broadcast type, duration, priority, DVR profile, extra padding) and live match preview, plus one-tap **Auto-Record** / **Manage Auto-Record** actions from the Guide, Live player, and Recordings detail sheets.
- Added **10-ft D-pad Auto-Record UI on Android TV & Desktop** (`:feature:tv`): an **Auto-Record Rules** shelf and detail dialog in Recordings, a two-pane editor dialog with live match preview on the right, and quick **Auto-Record** actions from Guide and Live program details.
- Localized all new Auto-Record strings across all 6 supported languages (`en`, `de`, `es`, `fr`, `hu`, `pl`) and extended `scripts/mock_tvh_server.py` and `docs/PROTOCOL.md` with autorec support.

### Bulk Recording Deletion & Series Group Actions
- Added batched DVR deletion and timer cancellation in `TvheadendRepository` (`removeDvrEntries`) with live progress reporting and partial-failure summaries, excluding active `Recording Now` entries.
- Added **Mobile bulk management** (`MobileRecordingsScreen`): long-press or tap **Select** to enter multi-selection mode with a contextual top bar (`N selected · size`), quick-select presets (`Select All / Clear`, `Watched`, `> 7 days`, `> 30 days`, `> 90 days`, `Failed / Missing`), tri-state series group checkboxes, single confirmation with freed storage summary, and a **Series Group** menu (**Select Episodes**, **Delete Watched**, **Delete All**).
- Added **10-ft TV & Desktop bulk management** (`TvRecordingsScreen`): header **Select** toggle with a D-pad-focusable quick-select toolbar, `OK` card checkmarks, single confirmation defaulting focus to **Cancel**, and **Delete Series** / **Delete Watched** / **Delete All** actions in multi-episode recording details, localized across all 6 languages.

### Fixes
- Fixed Android TV / Desktop Auto-Record dialogs so D-pad Up/Down and IME Next reliably move focus out of text inputs and nested scrollable panes do not bounce the outer dialog scroll (`TvAutorecUi`, `TvFeature`).
- Fixed a concurrency race in `LocalMediaProxy.closeActiveDvrUpstreams()` where `ConcurrentHashMap.KeySetView.toList()` could throw `NoSuchElementException` when a DVR stream finished concurrently during proxy teardown.

## [0.10.3] — 2026-12-06 — Know your limits

- Capped `libmpv` `demuxer-max-bytes` and `demuxer-max-back-bytes` to a RAM-safe per-direction ceiling based on device memory (`32 MiB`/dir on ≤2.5 GiB TVs, `48 MiB`/dir on ≤4.5 GiB, `64 MiB`/dir on higher-RAM/desktop) so `libmpv` cannot exhaust RAM via in-memory packet metadata or disk-write fallback (`BaseMpvPlaybackEngine`, `MpvPlatformAdapter`, `MpvPlaybackEngine`).
- Added an active disk-cache growth guard in `BaseMpvPlaybackEngine` that monitors `demuxer-cache-state.file-cache-bytes` (with an off-thread fallback) and available storage during live playback, seamlessly flipping `cache-on-disk=no` once the configured `TimeshiftWindow` disk budget or `512 MiB` storage reserve is reached instead of letting the append-only cache file fill `/data`, and fixed the paused-buffer auto-resume ratio to account for disk cache usage.
- Throttled position-drift-only `MediaSession` invalidations in `MuxGridSessionPlayer` to at most once every 5 seconds while keeping playback state and metadata changes immediate, preventing Binder stall storms during playback hiccups.
- Added **German (`de`)**, **French (`fr`)**, **Spanish (`es`)**, and **Polish (`pl`)** translations across Android and Desktop, and updated desktop and translation documentation.

## [0.10.2] — 2026-11-30 — Windows without a window

- Fixed Windows desktop fullscreen leaving the native window title bar and frame visible by switching to true Win32 borderless fullscreen (`WindowsFullscreenController`) across both the Settings toggle and keyboard/player shortcuts (`F11`, `Alt+Enter`, double-click), while preserving floating/maximized bounds across toggles and restarts.

## [0.10.1] — 2026-11-30 — All in one

- Bundled libmpv 0.42.0, FFmpeg 8.1.3, and their playback dependencies in the Linux x86-64 AppImage and Windows x64 portable ZIP.
- Added third-party license notices, corresponding playback source archives, and package checks that decode H.264 video and AAC audio over HTTP.

## [0.10.0] — 2026-11-29 — Crossing platform borders

### Experimental Desktop Client (Linux & Windows)
- Added an experimental **Compose Multiplatform desktop client** (`:desktop`, `:desktop:player`) for **Linux x86-64** and **Windows x64**, sharing `:core:data`, `:core:designsystem`, `:core:player-core`, and the 10-ft `:feature:tv` UI with Android.
- Added JNA-based `libmpv` playback (`DesktopMpvClient`, `DesktopMpvPlaybackEngine`, `DesktopMpvSoftwareRenderer`, `DesktopVideoStage`) with Linux playback stabilization, desktop config/cache persistence (`DesktopPlatformDataContext`), and JVM/Skia shader renderers for the root canvas backdrop and Ambient Radio Glow.
- Added desktop **mouse and keyboard controls** (`DesktopHover`, `TvDesktopInteraction`): hover states, pointer-over-video HUD reveal, clickable timeline seeking, close button, tab shortcuts (`1–4`), guide search (`/`), and player shortcuts (`F`, `Alt+Enter`, `F11`, `Space`/`K`, `J`/`L`, `Page Up`/`Page Down`, `S`, `I`).
- Added a **Fullscreen** toggle in desktop **Settings → General** (persisted and synchronized with keyboard shortcuts and double-click), restored fullscreen state across launches, and added branded app icons (`muxgrid-icon.png`, `muxgrid.ico`) and an in-app **Exit** control.

### Desktop Packaging, CI & Documentation
- Added automated **Linux x86-64 AppImage** and **Windows x64 portable ZIP** packaging (`scripts/package_desktop.py`, `.github/workflows/desktop.yml`) integrated into the GitHub Release workflow (`.github/workflows/release.yml`), bundling the Temurin JDK 17 runtime and third-party license notices (`desktop/packaging/THIRD-PARTY.md`, `NOTICE`) while using a separately installed `libmpv`.
- Added the desktop setup, controls, and packaging guide in `docs/DESKTOP.md` and updated `README.md`.

## [0.9.0] — 2026-11-27 — Tune in, glow up

### 4-Theme Redesign & Cross-Platform UX
- Replaced the Auto / Light / Dark themes with four OLED-safe dark palettes: **Amber** (default & legacy fallback), **Carbon**, **Aurora**, and **Indigo** (`ThemeMode`, `MuxGridColors`, `MuxGridTheme`, `MuxGridTokens`).
- Added shader-backed root backdrops (`MuxGridCanvasBackdrop`) using AGSL `RuntimeShader` smoothstep/dither on API 33+ and a bilinear-upscaled offscreen fallback on API 28–32, paired with translucent Haze card blur for **Aurora** on mobile.
- Unified Settings pickers (`MuxGridSegmentedControl`, `MuxGridThemeSwatchPicker`, `MuxGridRadioOptionRow`, and pop-up language selector), harmonized Mobile and TV navigation active indicators and modal actions, and refined EPG Now/Live hierarchy (`2dp` Now hairline, `EpgLiveSurface`, live/recording side stripe).

### Audio-Reactive Ambient Radio Glow
- Added audio-reactive **Ambient Radio Glow** (`AmbientRadioGlow`, `AmbientRadioGlowEngine`, `AudioLevelMapper`) for Mobile (`MobilePlayerScreen`) and 10-ft Android TV (`TvAudioStage` in `TvPlayerScreen`), driven by a zero-permission `libmpv` FFmpeg `astats` audio meter with draw-phase AGSL rendering (API 33+) / pre-allocated offscreen fallback (API 28–32) and a persisted **Radio Ambient Glow** toggle in Settings.
- Pre-attached the audio meter to eliminate radio startup stutter and kept the mobile radio stage centered when the player HUD is visible.

### Playback, Chase-Play & Unified Modals
- Added seamless **Live ↔ Chase-Play** handoff, **Start Over**, and unified channel/program/recording detail modals across Mobile and Android TV.
- Unified Mobile and TV player HUD timeline transport controls (`|<`, `-10s`/`-30s`, `Play/Pause`, `+30s`, `>|`) for quick jumps between live edge, start over, and timeshift buffer start.

### Onboarding Wizard, Preflight Diagnostics & Startup Performance
- Added an adaptive 3-step **Server Setup** wizard (`Host` → `Ports` → `Account & Preflight`) and **Server Preflight Diagnostics** (`ServerDiagnosticsRunner`, `ServerDiagnosticsUi`) verifying HTSP streaming, HTTP media, HTSP DVR access, `pass` profile availability, HTSP version, clock drift, and DVR disk space during onboarding and in **Settings → Server Diagnostics**.
- Optimized HTSP startup pipelining and diagnostics concurrency (`HtspClient`, `HtspSession`).

### Localization & Navigation Polish
- Centralized translatable UI strings and plurals in `:core:designsystem`, added an in-app **Language** selector (`Settings → General → Language`) alongside Android 13+ per-app locale support (`AppLocaleManager`, `generateLocaleConfig`), added full **Hungarian (`hu`)** localization, string parity tests (`StringResourcesTest`), and `docs/TRANSLATIONS.md`.
- Added swipeable `HorizontalPager` category/filter tabs on mobile Live TV and Recordings (`MobileFeature`, `MobileRecordingsScreen`, `BroadcastPagerTabRowTest`) and removed redundant manual refresh actions in favor of automatic real-time HTSP push sync.

## [0.8.1] — 2026-11-22 — Ready for a splash?

### Cold-Start Splash & Unified Syncing UX
- Aligned the native Android launch window (`launch_splash_dark`, `launch_splash_light`) with a `220.dp` `MuxGridLogo` (`ic_launcher_foreground`) to eliminate the cold-start static spinner arc and resize pop on Mobile and Android TV.
- Added a one-shot startup splash (`MuxGridSplashScreen`) with a `2.2 s` timeout, start-screen-aware readiness check (`isStartupSyncReady`), delayed non-technical status indicator (`"Connecting…"` / `"Synchronizing…"`), and a `500 ms` `1.8x` scale-out + fade-out exit transition.
- Unified empty and syncing states (`MuxGridSyncingState`) across Mobile and TV Live, Guide, and Recordings screens (`MobileGuideScreen`, `MobileRecordingsScreen`, `TvGuideScreen`, `TvRecordingsScreen`).

## [0.8.0] — 2026-11-22 — Guide me to the good part

### Continuous Program Guide (EPG) & Show Details
- Enabled the **2D timeline EPG** in mobile portrait with a collapsible channel column (`MobileGuideScreen`).
- Anchored the EPG timeline origin at **Now** (`GuideTimeline`, `TvGuideScreen`, `MobileGuideScreen`).
- Added an **EPG show details & DVR actions overlay** on Android TV selection and moved the live progress bar into the details panel (`TvGuideScreen`, `TvFeature`).

### Ongoing Recordings & Fast MKV Seeking
- Added **fast MKV binary-search seeking** (`GrowingMkvIndexStore`, `GrowingMkvBinarySearcher`) and virtual MKV header splicing (`LocalMediaProxy`) for ongoing Matroska recordings, with cached MPEG-TS skip and cold-resume support in `MpvPlaybackEngine`.
- Added buffered/target seekbar markers, Back-to-cancel seeking, write-head clamping, and a **Live `REC` badge + "Watch from Start (Recording)"** shortcut on Mobile and TV.
- Unified the mobile recordings card and row layout (`MobileRecordingsScreen`).

### Android TV Performance & Profiling
- Optimized Live, Recordings, and EPG scrolling on Android TV (`TvFeature`, `TvGuideScreen`, `TvRecordingsScreen`) and added TV scroll benchmarking (`scripts/bench_tv_scroll.py`, `docs/ARCHITECTURE.md`).

### Licensing, Branding & Documentation
- Added an in-app **Licenses & Notices** screen with bundled GPLv3 and Apache-2.0 texts (`AppNotices`, `licenses/gpl-3.0.txt`).
- Added an **adaptive launcher icon** and PNG Android TV banner.
- Updated `README.md` with a hero banner and Shields.io badges.

## [0.7.1] — 2026-11-21 — Next stop - Playing

### Fixes
- Registered the active `MediaSession` with `MuxGridMediaSessionService` and requested Android 13+ notification permission (`POST_NOTIFICATIONS`) so media playback notifications and lock-screen controls appear reliably (`MainActivity`, `MuxGridMediaSessionService`, `MuxGridSessionPlayer`, `MpvPlaybackEngine`).
- Validated linked `Now`/`Next` EPG event timestamps in `TvheadendStore` so stale or out-of-range linked events are not displayed as the current or upcoming program.

## [0.7.0] — 2026-11-21 — Scroll without borders

### Continuous Program Guide (EPG) & Tablet/Landscape Grid
- Replaced the stepped EPG time window with a **continuous horizontal timeline** (`GuideTimeline`) across Android TV and mobile landscape/tablet, with placement-only horizontal scrolling and draw-phase sticky channel/program labels.
- Added a **2D horizontal multi-channel EPG timeline grid** in mobile landscape and tablet mode (`>= 600dp`) with keyboard/gamepad focus auto-follow.
- Extended the HTSP EPG sync window from 7 days to **2 weeks (`+14d`)** and kept selected day/channel items scrolled into the viewport.
- Refined EPG focus navigation to avoid unnecessary horizontal scrolling on already-visible or wide cells and prevent `BringIntoViewNode` from shifting horizontally on Up/Down focus moves.
- Offloaded EPG search to background threads (`searchEpgEvents`), optimized TV guide search rows, and scoped high-frequency `StateFlow` collection to active tabs.

### Player Controls, Diagnostics & Preferences
- Added an in-player **Playback Info** panel (`PlaybackInfoPanel`) displaying live stream, decoder, cache, and proxy diagnostics, and reordered the player stop button.
- Persisted **subtitle on/off state and preferred language** across playbacks.
- Added **tap-ladder and gear-locked hold seeking** on Android TV (`10s → 30s → 1m → 5m → 10m`, continuous hold capped at `30s`) backed by shared seek bounds (`TvSeekController`).
- Unified mobile **Background Playback** into a single `Off` / `Audio` / `PiP` selector (`BackgroundPlaybackMode`) and streamlined player HUD minimize controls.
- Fixed video restoration after audio-only mode by configuring `vo=gpu` before `vid=auto` and resyncing live playback to the live head.
- Fixed measuring unlinked `mpv` disk-cache files and clarified network cache metrics.

### Settings, Themes & Navigation Polish
- Added **Auto / Light / Dark** theme selection under **Settings → General → Theme** (introducing the Daylight Monitor light palette while keeping fullscreen players dark).
- Added a **Start Screen** setting (`Live`, `Guide`, `Recordings`) across mobile and Android TV.
- Added an **App Info** section in Settings displaying app version, build ABI/Git SHA, and a **copyable debug info report** (`DebugInfoReport`).
- Redesigned Settings with full-width and responsive **two-column layouts** on wide screens and Android TV, with clamped TV column focus.
- Polished Android TV **Navigation Rail** focus, back-key behavior, and slide animation, and fixed underline selection highlight widths.

### Security, Stability & Lifecycle Hardening
- Hardened HTTP Digest authentication (server host/port scoping, algorithm/qop validation, quoted-string escaping), `HtsMsgCodec` overflow-safe bounds and nesting depth limits, Google Tink Keystore recovery without silently wiping credentials, and `LocalMediaProxy` header limits and CR/LF sanitization.
- Hardened HTSP session lifecycle, picon fetching, EPG/DVR cache integrity, and kept the `Syncing` state visible until initial HTSP metadata is published.
- Hardened player lifecycle, `PlaybackPlatformLocks`, DVR progress tracking, `MainActivity` PiP/intent lifecycle, and Onboarding Server Setup host/IP validation.
- Consolidated shared DVR/playback helpers, design tokens, and constants.

### Build, CI & Documentation
- Added an automated signed **GitHub Release** workflow (`.github/workflows/release.yml`).
- Added the `noDebug` build type (`isDebuggable = false` with debug signing) for fast local ART AOT testing on Android TV and enabled Gradle configuration cache.
- Added anonymized Android phone and Android TV screenshots to `README.md`, a local mock Tvheadend server (`scripts/mock_tvh_server.py`), and a screenshot capture skill.

## [0.6.0] — 2026-11-21

### Android TV Performance & Playback Smoothness
- Eliminated TV live OSD stutter, `MediaSession` churn, and mid-GOP software decode fallbacks during live playback (`TvPlayerScreen`, `MpvPlaybackEngine`, `MuxGridSessionPlayer`, `MainActivity`).
- Optimized Android TV Compose fluidity with `compose_compiler_config.conf` stability configuration, Coil memory/disk picon caching (`PiconFetcher`), and background EPG sorting/`NowNext` sync (`TvheadendStore`, `TvheadendRepository`).

### Android TV Navigation, Search & D-Pad Ergonomics
- Added top-bar program search to the Android TV Guide (`TvGuideScreen`, `TvFeature`).
- Improved Android TV initial focus, back-navigation focus restoration, and D-pad ergonomics across Live, Guide, Recordings, and Player screens.

### Unified UI, Settings & Space Efficiency
- Promoted **Settings** to a main navigation tab on both TV and mobile instead of a modal dialog/sheet, and replaced Cancel with a top-right close icon on mobile server setup.
- Unified dialogs, modal sheets, and DVR confirmations across mobile and TV (`MuxGridComponents`).
- Made mobile and TV chrome more space-efficient and fixed live UI refresh issues.

### Stability & Documentation
- Fixed `TunerBusy` `fdsan` crashes on mobile (`ytdl_hook` subprocess handling, in-window alert, and synchronous surface detach).
- Added cross-agent AI guidelines in `AGENTS.md`.

## [0.5.0] — 2026-11-21

### Broadcast Monitor Facelift & Polish
- Redesigned UI around the **Broadcast Monitor** aesthetic (`Carbon #09090B` / `#0C0C0E` surfaces, `Signal Amber #E5A00D` accent, `Coral #E53935` live/recording dots, tabular numerals, crisp hairline borders).
- Added Google Material Symbols Rounded vector iconography in `:core:designsystem` (`MuxGridIcons`).
- Added pull-to-refresh across mobile screens triggering full HTSP metadata resync (`HtspClient.resync()`).
- Added focusable seek progress bar and `D-pad Down` HUD opening in the Android TV player.
- Unified player track/aspect/decoder settings under **Display Options** with adaptive portrait/landscape controls.
- Excluded unused `mpv-android-lib` bundled assets (`subfont.ttf`, `cacert.pem`), enabled release R8 shrinking/minification, and added Apache-2.0 `LICENSE` + third-party `NOTICE`.

### Background Audio, PiP & 10-ft TV Experience
- Wrapped `PlaybackEngine` in Media3 `MuxGridMediaSessionService` (`SimpleBasePlayer` adapter) with lock-screen/media-key controls, persistent mobile mini-player, `vid=no` audio-only backgrounding, and explicit `AudioFocusRequest`, `ACTION_AUDIO_BECOMING_NOISY`, `WifiLock`, and `PARTIAL_WAKE_LOCK`.
- Added Picture-in-Picture (PiP) support on mobile/tablet (`autoEnterEnabled` on API 31+, `onUserLeaveHint` on older APIs).
- Added mobile player gestures (double-tap `-10s`/`+30s`, vertical left/right drag for brightness/volume), aspect ratio modes (`Fit`, `Fill`, `16:9`, `4:3`, `Stretch`), Quick-Zap channel drawer, adaptive tablet/landscape navigation rail, and Haze `2.1.0` backdrop blur on non-video overlays.
- Built dedicated 10-ft Android TV UI (`androidx.tv:tv-material`): collapsible Navigation Rail, multi-column Live grid, horizontal EPG timeline with live "Now" hairline and top program preview, horizontal Recordings shelves, instant `Ch+`/`Ch-` zapping OSD, progressive D-pad seeking (`10s → 30s → 1m → 5m`), and Quick Channel Strip.

### Live Timeshift & Growing Recordings
- Added disk-backed `libmpv` live pause/rewind ring buffer (`Off` / `512 MB` / `1 GB` / `2 GB` / `4 GB`) with free-space checks, smoothed seekable-range reporting (`TimeshiftRangeSmoother`), and buffer-full auto-resume handling.
- Added HTSP VFS (`HtspVfsClient`: `fileOpen`, `fileStat`, `fileRead`, `fileClose`) tail-follow handler in `LocalMediaProxy` for chase-play and seeking inside actively growing recordings.

### EPG, DVR Management & Live TV MVP
- Implemented pure-JVM HTSP binary protocol client (`HtsMsgCodec`, `HtspClient`) with SHA-1 auth, `getSysTime` clock-offset heartbeat, `enableAsyncMetadata` push sync, and atomic shadow-store resync (`TvheadendStore`).
- Added EPG Guide browsing, DVR scheduling/stop/cancel/delete (`addDvrEntry`, `stopDvrEntry`, `cancelDvrEntry`, `deleteDvrEntry`), completed `/dvrfile` Range playback with automatic ticket refresh, and cross-device resume/watched sync (`updateDvrEntry` + local DataStore fallback).
- Added Coil 3 `PiconFetcher` (HTSP VFS primary + HTTP Digest/Basic fallback), Google Tink Keystore-encrypted credential storage, single-tuner conflict detection (`TunerBusy`), and onboarding Server Setup with live connection testing.
