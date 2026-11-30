# Desktop playback source

MuxGrid uses libmpv 0.42.0 and FFmpeg 8.1.3 under LGPL-2.1-or-later.
The release provides corresponding source and build scripts in the
platform's `-playback-source.tar.xz` asset alongside the binary package.
Desktop preview workflow artifacts include the same source archives.
`playback-sources.json` records the upstream archives and SHA-256 digests.

MuxGrid calls libmpv through JNA. Libmpv and FFmpeg are dynamically linked
and supplied under their own terms. The desktop FFmpeg build disables GPL,
nonfree, and version-3-only code. MuxGrid's application code is Apache-2.0.
You may modify the libraries and reverse engineer the application to debug
those modifications as permitted by the LGPL.

The Linux build uses MuxGrid's software renderer and ALSA audio. The Windows
build includes D3D11 video output, D3D11VA decoding, and WASAPI audio. Both
retain FFmpeg's native MPEG-TS and Matroska demuxers and the `bwdif` filter.

The other bundled components retain their own licenses. FreeType uses the
FreeType License option. Its text is included in the `freetype` directory.

Portions of this software are copyright © 2025 The FreeType Project
(https://freetype.org). All rights reserved.

FriBidi and ALSA use LGPL-2.1-or-later. HarfBuzz, libass, libplacebo,
Fontconfig, Expat, the Windows shader stack, and the LLVM-MinGW runtime
components retain their upstream terms. The component directories here
and the source archives include their notices.

## Rebuild

Extract the source archive on Linux x86-64. Install C and C++ compilers,
Make, Ninja, pkg-config, CMake, NASM, gperf, patchelf, Python 3.12, Meson
1.9.2, Jinja2 3.1.6, and Mako 1.4.3. The Linux release is built on Ubuntu
24.04. The Windows build uses the pinned LLVM-MinGW UCRT cross-toolchain.
The Windows source archive also includes the matching MinGW-w64 source
(winpthreads and the CRT). The LLVM runtime sources and toolchain build
recipe are available upstream.
[LLVM 22.1.8 source](https://github.com/llvm/llvm-project/tree/llvmorg-22.1.8) ·
[LLVM-MinGW 20260616 build recipe](https://github.com/mstorsjo/llvm-mingw/tree/20260616)

Run from the extracted source archive. Choose `linux-x86_64` or
`windows-x86_64` to match the source asset.

```sh
python3 scripts/build_desktop_playback.py linux-x86_64 --source-cache sources --output playback
```

The recipe verifies the upstream inputs and builds the shared libraries.
`ffmpeg-configure.txt` records the FFmpeg configure flags used for this
package. The source archives are unmodified upstream distributions.

## Replace the libraries

- Linux. Run the AppImage with `--appimage-extract` and replace compatible
  shared objects in `squashfs-root/usr/lib/app/resources/mpv`. Keep the
  original SONAME filenames and an origin-relative runpath for private
  dependencies. Launch `squashfs-root/AppRun`.
- Windows. Extract the entire ZIP and replace compatible DLLs in
  `MuxGrid/app/resources/mpv`. Run `MuxGrid.exe` from the extracted tree.
