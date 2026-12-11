# Design & UX Specification

MuxGrid uses a dark OLED-safe **Broadcast Monitor** visual language across 4 selectable themes (**Carbon**, **Amber** [default], **Aurora**, **Indigo**) tuned for phones, tablets, and 10-foot living-room TVs.

## 1. Visual Philosophy — Broadcast Monitor

- **Content-forward, zero noise:** No heavy drop shadows or decorative clutter. Video and channel artwork remain the focus, framed by unified `1dp` card borders (`CardBorder`) and top specular highlights (`CardTopHighlight`) on glass/frosted themes.
- **4 Dark Theme Palettes & Root Backdrops (`MuxGridColors.kt` & `CanvasBackdrop.kt`):**
  - **Amber (`Studio Mica` — default & legacy fallback):** `AMBIENT_WASH` backdrop (`#13100E` TV / `#161210` phone), warm studio mica cards (`#211C19`), Amber accent (`#F08A14`), `CardBorder` `rgba(255,234,214,0.09)`, `RadioGlow` (`#F08A14, #C45B0E, #3B2614`).
  - **Carbon (`Broadcast Carbon`):** `SOLID` flat OLED canvas (`#09090B` TV / `#0C0C0E` phone), `#141418` cards, Signal Amber accent (`#E5A00D`), `CardBorder` `rgba(255,255,255,0.08)`, `RadioGlow` (`#E5A00D, #B86214, #26262E`).
  - **Aurora (`Aurora Frosted`):** `MESH_GRADIENT` backdrop over `#08090D` / `#090A0E` with translucent mobile Haze card blur (`rgba(24,26,36,0.56)`), `#FF6B35` accent, `CardBorder` `rgba(255,255,255,0.14)`, specular top highlight `rgba(255,255,255,0.22)`, `RadioGlow` (`#109C8A, #D0307E, #2C62E0`).
  - **Indigo (`Electric Indigo`):** `AMBIENT_WASH` backdrop (`#111022` TV / `#141329` phone), `#1E1C38` cards, Indigo-to-Sky gradient accent (`#8B5CF6` → `#38BDF8`), `CardBorder` `rgba(196,181,253,0.12)`, `RadioGlow` (`#8B5CF6, #38BDF8, #4C1D95`).
  - **`MuxGridCanvasBackdrop` Performance & Smoothness Rule:** Renders `AMBIENT_WASH` and `MESH_GRADIENT` once in the draw phase using aspect-aware diagonal/wide lobes, cubic smoothstep falloff, and `1.6/255` dithering (AGSL `RuntimeShader` on API 33+, bilinear-upscaled low-res blurred bitmap cached in memory on API 28–32) so portrait and 16:9 stay silky-smooth with zero banding. TV cards draw translucent fills + `1dp` borders inside `tvFocusableSurface` with zero per-item blur or rounded-rect clips.
  - **Surface Blur vs. Video Scrims (Platform Rule):**
    - Over **non-video Compose chrome** (mobile bottom nav bar, mini-player, landscape rail, and **Aurora** mobile cards): use **Haze (`2.1.0`)** backdrop blur over `MuxGridCanvasBackdrop` on mobile/tablet, falling back to translucent scrims on TV or over video.
    - Over **live/recorded video (`SurfaceView`)**: Compose/Haze/`RenderEffect` cannot sample a `SurfaceView` plane. Always use **translucent dark gradient scrims + hairline pill surfaces** (`ScrimSurface` / `ScrimLight`) inheriting the active theme's accent and `RadioGlow1..3` palette.
- **Accents, Focus & Status Tokens:**
  - Theme accent colors drive primary buttons, seek bars (`Accent` → `AccentGradientEnd`), nav active bars (`NavActiveContainer`, `NavActiveIndicator`, `NavActiveContent`), and `EpgLiveSurface` / `EpgLiveBorder` cues.
  - TV D-pad focus border: high-contrast `FocusBorder` (`2dp`) paired with `OnFocusBorder` whenever focus acts as a container fill, and `SeekThumb` for interactive seekbar thumbs.
  - Live / Recording indicator: `#E53935` (`CoralLive`).
  - Success / Watched indicator: `#3E9B63` (`EmeraldOk`).
  - Legacy persisted `AUTO` / `LIGHT` / `DARK` values (as well as unknown values) migrate cleanly to `AMBER`.
- **Typography, Radii & Tokens (`MuxGridTheme.kt` & `MuxGridTokens.kt`):**
  - System sans-serif with tight display tracking (`-0.5sp` screen titles, `-0.35sp` section titles) and **tabular numerals (`fontFeatureSettings = "tnum"`)** on all clocks, channel numbers, durations, and seekbar readouts.
  - Unified corner scale (`MuxGridRadii` / `MuxGridShapes`): `3dp` seek tracks (`SeekTrack`), `4dp` badges (`Badge`), `6dp` EPG cells (`EpgCell`), `8dp` controls/buttons (`Control`/`Sm`), `12dp` rows/cards (`Row`/`Card`), `16dp` dialogs/sheets (`Dialog`/`SheetTop`), with `1dp` `CardBorder` outlines (`MuxGridBorders.Hairline`), `2dp` D-pad focus rings, centralized animation/OSD durations (`MuxGridDurations`), and surface/text opacities (`MuxGridAlphas`).
- **Motion:**
  - Snappy transitions (~180–250ms) and subtle `2dp` focus borders + mild scale on TV cards without jumpy layouts.
- **Dialogs, Sheets & Unified Settings Controls:**
  - Modal sheets and confirmation dialogs use `ModalSurface`, `16dp` corners (`MuxGridShapes.Dialog` / `MuxGridShapes.SheetTop`), `1dp` `CardBorder` (or `CoralLive` at 55% alpha for playback errors), secondary actions styled with `ButtonSecondaryContainer` + `ButtonSecondaryBorder`, and top specular highlights.
  - Settings pickers share consistent cross-platform controls (`MuxGridSegmentedControl` pill selector for 2–5 short choices like Start Screen, Timeshift, Background Playback, Aspect Ratio; `MuxGridThemeSwatchPicker` 4-theme preview swatch selector; `MuxGridRadioOptionRow` for descriptive presets like Hardware Decoder and scalable pop-up dialogs like Language selection).
  - Player overlays (**Display Options**, **Playback Info**, **Playback Error**, **Quick Zap**) render in-window over `OverlayBackdrop` (`#99000000`) rather than separate `Dialog` windows over `SurfaceView`, trap D-pad focus inside modal panels (**Display Options** focuses the first content option on open and uses `selectedAudioId`/`selectedSubtitleId` as the single source of truth), and always intercept `Back` to close the overlay first.
  - **Server Setup & Preflight Diagnostics** uses an adaptive 3-step wizard (`Host` → `Ports` [auto-skipped when `9982`/`9981` respond] → `Account & Preflight`) rendered as a two-pane step rail on Android TV and landscape/tablet, and a vertical accordion on portrait mobile. It validates hostnames, IPv4, and IPv6 literals (rejecting schemes, paths, spaces, and port suffixes), preserves unsaved form input across configuration changes, runs silent preflight capability checks (`HTSP Streaming`, `HTTP Media`, `HTSP DVR`, `pass` stream profile, HTSP version, clock drift, and DVR disk space), lets healthy servers connect immediately, surfaces non-blocking degraded capabilities (e.g., read-only DVR) with **Continue Anyway**, and keeps full diagnostic checklists accessible in **Settings → Server Diagnostics** without raising Settings tab status dots for advisories or optional features.
  - Disruptive or irreversible DVR actions (**Stop & Save**, **Abort Recording**, **Cancel Timer**, **Delete Recording**) always require confirmation on both Mobile and TV, with TV destructive confirmations defaulting initial focus to **Cancel**.

---

## 2. Information Architecture (4 Primary Tabs)

Navigation stays minimal and consistent across both form factors:

1. **Live** — Channel cards/rows with Now/Next program, live progress bar, and one-tap/click playback.
2. **Guide** — Electronic Program Guide (EPG) for browsing upcoming broadcasts and scheduling recordings.
3. **Recordings** — Active (`Recording Now`), Completed (grouped cleanly by series/title), and Scheduled timers.
4. **Settings** — Responsive full-width / two-column layout with Server card (connection status, error details, quick Retry & Edit, **Server Diagnostics**), General (**Start Screen**, **Theme** `Carbon` / `Amber` / `Aurora` / `Indigo`, **Language** `System Default` / `English` / `Magyar`), **Radio Ambient Glow** toggle, Decoder/Deinterlace preset, Timeshift cache limit, unified mobile **Background Playback** selector (`Off` / `Audio` / `PiP`), and **App Info** (version, build ABI/Git SHA, **Licenses & Notices** with offline GPLv3 / Apache-2.0 texts, copyable debug report).

---

## 3. Phone & Tablet Experience (`:feature:mobile`)

### Navigation Chrome
- **Portrait Phone:** Docked frosted-glass bottom bar (`Live`, `Guide`, `Recordings`, `Settings`) with no redundant per-tab top headers so content starts right below the status bar.
- **Landscape / Tablet:** Compact left translucent navigation rail with icon + label items and adaptive multi-column grids (`2–3` columns).
- **Unified Top Bar (`48dp`):** Live filter tabs, Guide day tabs / expanded search bar, and Recordings filter tabs share a consistent `48dp` height (`MobileTopBarHeight`) so toggling search or switching tabs never shifts the layout.
- **Server Status Indicator:** Non-connected states (`Connecting`/`Syncing` amber, `Error` coral, `Disconnected` muted) surface as a compact status dot on the **Settings** tab icon rather than a persistent top banner; opening **Settings** reveals the full status/error message and quick **Retry** / **Edit** actions on the server card.
- **Persistent Mini-Player:** When Radio or Live TV is playing in background audio mode, docks cleanly above the bottom nav bar (or floats centered above the bottom edge in rail mode) with Picon, Channel + Show title, Play/Pause, and Stop. Tapping expands back to the player.

### Screen Layouts
- **Live Screen:**
  - Top horizontal underline filter tabs (`All`, `TV`, `Radio`, `Favorites`, plus Tvheadend server tags) paired with a synchronized swipeable `HorizontalPager`.
  - Channel rows/cards: picon badge, tabular channel number, channel name, **Now** title + thin progress bar + remaining minutes, subtle **Next** preview.
  - Long-press a channel to open the channel details & actions sheet (**Watch Live**, **Watch from Start** or **Resume Chase Play** + **Start Over** when actively recording, **Record Now** / **Stop & Save** / **Abort Recording** / **Cancel Timer**, **Add to / Remove from Favorites**, **View in Guide**).
- **Guide (EPG) Screen:**
  - Free 2D-scrolling horizontal multi-channel timeline grid across portrait, landscape, and tablet (anchored with **Now** as the left-side scroll origin), featuring a sticky channel column (tap to tune), synchronized half-hour time ruler, **Now** quick jump, keyboard/gamepad Left/Right focus auto-follow, and top-bar day underline tabs paired with an icon-only **Search** button on the right (tapping expands a full-width search bar and shows matching program results).
  - **Portrait Phone:** Hides the `"CHANNELS"` header label and smoothly collapses the channel column from `124dp` down to `46dp` (icon + padding) as you scroll forward into the future, expanding back when returning to **Now**.
  - Tap any program in either layout to open a modal bottom sheet with full description, time, channel, live progress bar (when currently airing), and unified DVR actions (**Watch Live** / **Watch Channel**, **Watch from Start** or **Resume Chase Play** + **Start Over**, **Record** / **Record Now**, **Stop & Save**, **Abort Recording**, **Cancel Timer**, or **Play Recording** / **Resume Recording** + **Start Over**).
- **Recordings Screen:**
  - Underline filter tabs (`All`, `Completed`, `Scheduled`, `Rules`) paired with a synchronized swipeable `HorizontalPager` and stacked sections for **Recording Now** (coral badge, live elapsed duration, **Watch from Start** / **Resume Chase Play** + **Start Over**, **Stop & Save**, and detail sheet), **Completed** (grouped by series/title with episode count, resume progress bar, watched badge, **Play Recording** / **Resume Recording** + **Start Over**, **Mark as Watched** / **Mark as Unwatched**, **Delete Recording**, plus a `...` **Series Group** sheet offering **Select Episodes**, **Delete Watched**, and **Delete All**), **Scheduled** (tapping opens the unified program detail sheet with **Watch Channel** and **Cancel Timer**), and **Missed / Failed**.
  - **Bulk Management:** Long-pressing any completed, scheduled, or failed recording/series group (or tapping the top-bar **Select** button) enters multi-selection mode with a contextual `48dp` top bar (`N selected · size` + **Delete** / **Remove**), a horizontally scrolling quick-select preset strip (`Select All / Clear`, `Watched`, `> 7 days`, `> 30 days`, `> 90 days`, `Failed / Missing`), tri-state series group checkboxes, single confirmation with freed storage summary, and live removal progress (excluding active `Recording Now` entries).

### Mobile Fullscreen Player
- Edge-to-edge immersive video (or centered radio stage with audio-reactive **Ambient Radio Glow** when playing radio channels).
- **Tap** video: toggles top & bottom dark scrim HUD (auto-hides while playing).
- **Top bar:** Back button, Channel picon + Title + Current Show, minimize/background action (**PiP** or **Background Audio** depending on mode), **Playback Info**, and **Display Options** (Audio / Subtitles / Aspect / Decoder preset).
- **Bottom bar:**
  - Smooth scrub bar showing buffered timeshift range (Live) or growing/total duration (Recordings).
  - Centered timeline transport (`|<`, `-10s`, `Play/Pause`, `+30s`, `>|`) where `|<` jumps to the active recording / start over (`0:00`) / timeshift buffer start and `>|` catches up or returns to **Watch Live**.
  - Hybrid channel zapping: `Ch+` / `Ch-` sit above and below `Play/Pause` in portrait, and flank the quick-zap **Channels** button in the landscape bottom bar alongside **Playback Info** and **Display Options**.
- **Gestures:**
  - Double-tap left (`-10s`) / double-tap right (`+30s`) with visual feedback.
  - Vertical drag on left edge = brightness; right edge = volume.
- **Background & PiP:**
  - Leaving the app while playing video enters **PiP** (if enabled) or transitions smoothly to **Background Audio** (always active for Radio; configurable for Live TV).

---

## 4. Android TV Experience (`:feature:tv`)

Designed strictly for **10-foot viewing** and a standard TV remote (`D-pad`, `OK/Select`, `Back`, `Ch+/Ch-`, `Play/Pause`).

### Navigation Chrome & D-Pad Focus Management
- Collapsible left **Navigation Rail** (`Live`, `Guide`, `Recordings`, `Settings`) overlaying the left edge of the fixed-width content pane (so expanding it never reflows or re-measures the channel grid or guide), with focus restoration, a server status indicator dot on **Settings** when not connected, and clean left/right traversal into screen content without focus traps. Selecting a rail tab moves focus directly into that tab's primary content.
- **Initial Focus & Restoration:** Opening the app lands focus directly on the first channel card in **Live** (waiting safely for initial sync). Scroll positions and focus targets are hoisted across `MAIN ↔ PLAYER` and `MAIN ↔ ONBOARDING` transitions so closing the player restores focus to the last-played or zapped channel, EPG program cell, or recording card (with safe fallbacks if an item moved shelves or was deleted), and closing Server Setup restores focus to **Edit Server**.
- **Back Key Hierarchy:** Dismisses open search/dialogs first; on non-Live tabs returns to **Live** with channel focus restored; when the rail is expanded on **Live**, collapses the rail back to the channel grid before exiting the app.
- Compact top header retains the tab title and a D-pad-focusable **Search** button on the Guide tab.

### Screen Layouts
- **Live Screen:** Multi-column grid of large legible channel cards + focusable filter chips above the grid. Long-pressing (`OK` hold) any channel card opens the channel details & actions dialog (**Watch Live**, **Watch from Start** or **Resume Chase Play** + **Start Over**, **Record Now** / **Stop & Save** / **Abort Recording** / **Cancel Timer**, **Add to / Remove from Favorites**, **View in Guide**, **Close**).
- **Guide (EPG) Screen:** Continuous horizontal timeline grid (anchored with **Now** as the left-side scroll origin, sticky channel column that tunes directly, and synchronized half-hour time ruler) where D-pad Left/Right moves across shows with the viewport smoothly following focus, paired with **Now** / day jump chips, top-bar program search, and a fixed-height bottom details bar showing title, air time, remaining time + top-edge live progress rail (when airing), and synopsis of the currently focused program. Selecting any program opens the details & actions modal (with live progress bar when airing and **Watch Live** / **Watch Channel**, **Watch from Start** or **Resume Chase Play** + **Start Over**, **Record** / **Record Now**, **Stop & Save**, **Abort Recording**, **Cancel Timer**, or **Play Recording** / **Resume Recording** + **Start Over**).
- **Recordings Screen:** Horizontal shelves (`Recording Now`, `Continue Watching`, `All Recordings`, `Scheduled Timers`, `Missed / Failed`, `Auto-Record Rules`). Selecting any card opens the unified details & actions modal matching the Guide modal (with a concise **Delete Series (N)** action for multi-episode completed shows, offering **Delete Watched** / **Delete All** when partially watched). A header **Select** chip toggles 10-ft multi-selection mode with a focusable horizontal quick-select toolbar (`Delete (N)`, `Select All / Clear`, `Watched`, `> 7/30/90 days`, `Failed / Missing`, `Cancel`), `OK` card checkmarks, and single destructive confirmation defaulting focus to **Cancel**.

### TV Fullscreen Player (Zero-Friction Remote Controls)
- Renders edge-to-edge video or the 10-ft `TvAudioStage` with audio-reactive **Ambient Radio Glow** for radio channels.
- **Channel Zapping (`Ch+`/`Ch-` or `D-pad Up` while HUD hidden):** Stops the previous stream cleanly, tunes the next/previous channel, and displays a minimal bottom-left OSD pill fading after 3 seconds.
- **HUD Open (`OK`/`Select` or `D-pad Down` while HUD hidden):** Reveals the translucent dark scrim bottom HUD with focusable seek bar, `|<` (**Watch from Start** / **Resume Chase Play** / **Start Over**), `-30s`, `Play/Pause`, `+30s`, `>|` (**Watch Live** when behind the live edge or watching an in-progress recording), `Stop`, `Ch-`/`Ch+`, **Display Options**, **Playback Info**, and horizontal **Quick Channel Strip**.
- **Progressive Seeking (`D-pad Left`/`Right` while HUD hidden or on focused seek bar):** Quick taps follow an exact-target ladder (`10s → 30s → 1m → 5m → 10m`, then `+5m` per tap, stepping back down on opposite taps), while holding scrubs continuously at the active tap's step size (capped at `30s` per throttled tick) with instant preview timestamp and settle/release commit.
- **Back key:** Dismisses open panels or the HUD first; otherwise stops playback cleanly and returns to the previous screen.
- **Single-Tuner Notice:** Auto-dismissing top-right toast naming the blocking active recording rather than an infinite loading spinner.
