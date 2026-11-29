# AppImage runtime source and rebuilding

This AppImage uses the x86-64 type-2 runtime built from
[AppImage/type2-runtime at fedfad5](https://github.com/AppImage/type2-runtime/tree/fedfad5).
Its SHA-256 is
`617aa77314d57c8b8e4fae9c3f0b35af7b30d5529cb69e98f64f92510ed98a46`.
The upstream tree contains the runtime sources, build scripts, linker
script and the patch used for libfuse.

- [libfuse 3.15.0 source](https://github.com/libfuse/libfuse/releases/tag/fuse-3.15.0)
  and [build patch](https://github.com/AppImage/type2-runtime/blob/fedfad5/patches/libfuse/mount.c.diff)
- [squashfuse 0.5.2 source](https://github.com/vasi/squashfuse/tree/0.5.2)
- [Alpine Linux 3.21 build recipes and sources](https://gitlab.alpinelinux.org/alpine/aports/-/tree/3.21-stable)
  for the musl, zlib, zstd and mimalloc builds used by the upstream container
- [Upstream build definition and dependencies](https://github.com/AppImage/type2-runtime/tree/fedfad5/scripts)

To rebuild or replace libfuse, edit the upstream dependency recipe or patch,
then rebuild the runtime with the upstream scripts. Extract MuxGrid with
`--appimage-extract` and run
`ARCH=x86_64 appimagetool --runtime-file /path/to/rebuilt/runtime-x86_64 squashfs-root MuxGrid.AppImage`
to create an AppImage using the replacement runtime.
