# MuxGrid Desktop Preview

MuxGrid Desktop supports Linux x86-64 and Windows x64. Download the
AppImage or ZIP from [GitHub Releases](https://github.com/corebonts/muxgrid/releases)
once a release lists desktop preview assets. Both packages include Java,
libmpv, FFmpeg, and the playback libraries. See [SERVER_SETUP.md](SERVER_SETUP.md)
for Tvheadend requirements and connection settings.

## Linux AppImage

Allow the AppImage to execute, then open it.

```sh
chmod +x muxgrid-*-linux-x86_64.AppImage
./muxgrid-*-linux-x86_64.AppImage
```

If your system cannot mount an AppImage with FUSE, run the same file with
`--appimage-extract-and-run`. The AppImage uses your desktop's fonts, ALSA
configuration, and audio service. Config and crash reports live under
`${XDG_CONFIG_HOME:-~/.config}/muxgrid`. The cache is under
`${XDG_CACHE_HOME:-~/.cache}/muxgrid`.

## Windows portable ZIP

Extract the entire ZIP and open `MuxGrid.exe`. If the
[Microsoft Visual C++ v14 x64 Redistributable](https://learn.microsoft.com/en-us/cpp/windows/latest-supported-vc-redist/)
is missing, install it before launching the app.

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

Build the playback bundle on Linux x86-64. The Windows bundle is
cross-compiled on Linux, so Windows packaging uses that build output.

```sh
sudo apt-get install cmake g++ gperf make nasm ninja-build patchelf pkg-config
python3 -m pip install meson==1.9.2 Jinja2==3.1.6 Mako==1.4.3
python3 scripts/build_desktop_playback.py linux-x86_64 --output playback
python3 scripts/build_desktop_playback.py windows-x86_64 --output playback
```

Run the Linux packaging steps on Linux.

```sh
./gradlew :desktop:createDistributable
python3 scripts/package_desktop.py preview --playback playback/linux-x86_64
```

For Windows, transfer the `playback/windows-x86_64` directory and run the
packaging steps on Windows x64.

```powershell
.\gradlew.bat :desktop:createDistributable
python scripts/package_desktop.py preview --playback playback/windows-x86_64
```

Artifacts are written to `desktop/build/dist/`. The Linux script downloads
and verifies the pinned AppImage tool and runtime. Both builds produce a
matching `-playback-source.tar.xz` alongside the binary package. To supply those same
files locally, use `--appimagetool <path>` and `--appimage-runtime <path>`.
Use `:desktop:run` to run from source and the [desktop workflow](../.github/workflows/desktop.yml)
for the JVM and packaged playback checks. When running from source, use a
system libmpv or put the Windows DLL and its dependencies in
`desktop/resources/windows-x64`.

## Licenses and source

The AppImage contains notices under `usr/share/licenses/muxgrid`, and the
Windows ZIP puts them under `MuxGrid/licenses`. The packages include the
original Java module notices and identify the matching JDK and MuxGrid
source. The `playback` directory contains libmpv, FFmpeg, and dependency
licenses and exact source references. The AppImage includes its launcher
runtime and linked-library notices.
[Desktop package licenses and source](../desktop/packaging/THIRD-PARTY.md)
