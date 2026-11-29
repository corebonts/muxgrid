# MuxGrid Desktop Preview

MuxGrid Desktop supports Linux x86-64 and Windows x64. Download the
AppImage or ZIP from [GitHub Releases](https://github.com/corebonts/muxgrid/releases)
once a release lists desktop preview assets. The packages include Java.
Playback requires a separately installed libmpv. See [SERVER_SETUP.md](SERVER_SETUP.md)
for Tvheadend requirements and connection settings.

## Linux AppImage

Install the package providing `libmpv.so.2` for your distribution, then run:

```sh
chmod +x muxgrid-*-linux-x86_64.AppImage
./muxgrid-*-linux-x86_64.AppImage
```

If your system cannot mount an AppImage with FUSE, run the same file with
`--appimage-extract-and-run`. Config and crash reports live under
`${XDG_CONFIG_HOME:-~/.config}/muxgrid`. The cache is under
`${XDG_CACHE_HOME:-~/.cache}/muxgrid`.

## Windows portable ZIP

Extract the entire ZIP. Get an x64 `libmpv` or `mpv-dev` build from the
[mpv installation page](https://mpv.io/installation/). Put `libmpv-2.dll`
in `MuxGrid/app/resources` and follow the provider's instructions for any
dependent DLLs. A libmpv installation on `PATH` also works. Install the
[Microsoft Visual C++ v14 x64 Redistributable](https://learn.microsoft.com/en-us/cpp/windows/latest-supported-vc-redist/)
if it is missing, then launch `MuxGrid.exe` from the extracted folder.

Config and crash reports live in `%APPDATA%\MuxGrid`, and the cache is in
`%LOCALAPPDATA%\MuxGrid\cache`.

## Controls

- Toggle fullscreen in **Settings → General → Fullscreen**, with
  **Alt+Enter** or **F11**, or by double-clicking the video.
- Use **Tab**, **Shift+Tab**, or the arrow keys to move focus and **Enter**
  to activate the focused control. Use **1–4** to switch tabs and **/** to
  search the guide.
- In the player, press **F** for fullscreen, **Space** or **K** to play or
  pause, **J** or **L** to seek, and **Page Up** or **Page Down** to change
  channels. **S** opens tracks and aspect ratio, and **I** shows playback info.
- Move the pointer over video to reveal the controls. Click the timeline to
  seek or click the close button to stop playback.

## Build a package

Install JDK 17 and Python 3.11 or newer. Set `JAVA_HOME` to the JDK used for
packaging. Run from the repository root on the corresponding x64 platform.

Linux:

```sh
./gradlew :desktop:createDistributable
python3 scripts/package_desktop.py preview
```

Windows:

```powershell
.\gradlew.bat :desktop:createDistributable
python scripts/package_desktop.py preview
```

Artifacts are written to `desktop/build/dist/`. The Linux script downloads
and verifies the pinned AppImage tool and runtime. To supply those same
files locally, use `--appimagetool <path>` and `--appimage-runtime <path>`.
Use `:desktop:run` to run from source and the [desktop workflow](../.github/workflows/desktop.yml)
for the JVM test commands. For a local Windows build, the loader also accepts
`desktop/resources/windows-x64/libmpv-2.dll`.

## Licenses and source

The AppImage contains notices under `usr/share/licenses/muxgrid`, and the
Windows ZIP puts them under `MuxGrid/licenses`. The packages include the
original Java module notices and identify the matching JDK and MuxGrid
source. The AppImage includes its runtime and linked-library notices.
See [Desktop package licenses and source](../desktop/packaging/THIRD-PARTY.md).
