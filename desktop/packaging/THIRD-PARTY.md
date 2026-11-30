# Desktop package licenses and source

MuxGrid is licensed under Apache-2.0. See `LICENSE` and `NOTICE` for the
license and application attributions. `SOURCE.txt` identifies the MuxGrid
revision and the JDK used to build this package.

The packages include a trimmed OpenJDK runtime. The OpenJDK modules carry
their original terms, generally GPL-2.0-only with the Classpath Exception.
Their licenses and third-party notices are in `lib/runtime/legal` on Linux
and `runtime/legal` on Windows. The Eclipse Temurin build and OpenJDK
source repositories are recorded in `SOURCE.txt`.
[Temurin releases](https://github.com/adoptium/temurin17-binaries/releases)

The desktop UI uses Compose Multiplatform (Apache-2.0) and Skiko
(Apache-2.0), with Skia (BSD-3-Clause). JNA is used under its Apache-2.0
option. See `graphics` for the Skiko and Skia license texts. The component
JARs retain their upstream metadata and any notices they include.
[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) ·
[Skiko](https://github.com/JetBrains/skiko/tree/v0.150.2) ·
[Skia](https://github.com/JetBrains/skia/tree/m150-a3f509bf52) ·
[JNA](https://github.com/java-native-access/jna)

The Linux AppImage also includes the AppImage type-2 runtime. See
`appimage-runtime` for the runtime and linked libraries' notices, source,
and rebuild instructions.

Windows uses the Microsoft Visual C++ v14 Redistributable installed on the
system. [Microsoft download and terms](https://learn.microsoft.com/en-us/cpp/windows/latest-supported-vc-redist/)

Desktop playback bundles libmpv 0.42.0 and FFmpeg 8.1.3 as separate shared
libraries under LGPL-2.1-or-later. See `playback/SOURCE.md` and the component
notices in `playback/`. The matching build recipe and source archives are
published alongside the binary release.
[mpv copyright](https://github.com/mpv-player/mpv/blob/v0.42.0/Copyright) ·
[FFmpeg licensing](https://ffmpeg.org/legal.html)
