#!/usr/bin/env python3
"""Build the x86-64 desktop playback libraries and their corresponding source archive."""

import argparse
import json
import os
import platform
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile

from package_desktop import PACKAGING, checked_download

RECIPE = Path(__file__).resolve()
LOCK = PACKAGING / "playback-sources.json"
SOURCE_GUIDE = PACKAGING / "PLAYBACK-SOURCE.md"
LLVM_NOTICES = PACKAGING / "playback-licenses" / "llvm"
WINDOWS_TRIPLE = "x86_64-w64-mingw32"


def build(target, work, cache, output, jobs):
    windows = target == "windows-x86_64"
    sources = work / "sources"
    downloads = work / "downloads"
    prefix = work / "prefix"
    build_dirs = work / "build"
    bundle = output / target
    notices = bundle / "licenses"
    libraries = bundle / "lib"
    for directory in (sources, downloads, prefix, build_dirs, notices, libraries):
        directory.mkdir(parents=True)

    records = json.loads(LOCK.read_text(encoding="utf-8"))
    project = {}
    source_files = []
    for name, record in records.items():
        if record.get("platform", target) != target:
            continue
        url, sha256, archive, license_files = (record[key] for key in ("url", "sha256", "archive", "licenses"))
        local = cache / archive if cache else None
        downloaded = checked_download(url, sha256, downloads / archive, local if local and local.is_file() else None)
        destination = sources / name
        destination.mkdir()
        with tarfile.open(downloaded) as tar:
            tar.extractall(destination, filter="data")
        project[name], = destination.iterdir()
        if name != "llvm-mingw":
            source_files.append(downloaded)
        for license_file in license_files:
            copy_to = notices / name / license_file
            copy_to.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(project[name] / license_file, copy_to)

    # Keep dependency discovery confined to our own builds.
    env = {key: value for key, value in os.environ.items()
           if key not in {"CC", "CXX", "CFLAGS", "CPPFLAGS", "CXXFLAGS", "LDFLAGS", "PKG_CONFIG_PATH"}}
    env["PKG_CONFIG_LIBDIR"] = str(prefix / "lib/pkgconfig")
    meson_cross_args = []
    cmake_cross_args = []
    if windows:
        env["PATH"] = str(project["llvm-mingw"] / "bin") + os.pathsep + env["PATH"]
        cross_file = work / "mingw.ini"
        cross_file.write_text(
            "[binaries]\n"
            f"c = '{WINDOWS_TRIPLE}-clang'\ncpp = '{WINDOWS_TRIPLE}-clang++'\n"
            f"ar = '{WINDOWS_TRIPLE}-ar'\nstrip = '{WINDOWS_TRIPLE}-strip'\n"
            f"windres = '{WINDOWS_TRIPLE}-windres'\n"
            "pkg-config = 'pkg-config'\n"
            "[host_machine]\nsystem = 'windows'\ncpu_family = 'x86_64'\ncpu = 'x86_64'\nendian = 'little'\n",
            encoding="utf-8",
        )
        meson_cross_args = ["--cross-file", cross_file]
        cmake_cross_args = ["-DCMAKE_SYSTEM_NAME=Windows", f"-DCMAKE_C_COMPILER={WINDOWS_TRIPLE}-clang",
                            f"-DCMAKE_CXX_COMPILER={WINDOWS_TRIPLE}-clang++",
                            f"-DCMAKE_RC_COMPILER={WINDOWS_TRIPLE}-windres"]

    def run(*command, cwd=None):
        print("+", *command, flush=True)
        subprocess.run(command, cwd=cwd, env=env, check=True)

    def meson(name, *options, use_destdir=False):
        directory = build_dirs / name
        command = [sys.executable, "-m", "mesonbuild.mesonmain"]
        run(*command, "setup", directory, project[name], "--prefix", prefix, "--libdir", "lib",
            "--buildtype=release", "--default-library=shared", "--wrap-mode=nodownload",
            "-Dauto_features=disabled",
            *meson_cross_args, *options)
        run(*command, "compile", "-C", directory, "-j", jobs)
        if use_destdir:
            # Keep the host configuration paths compiled in, while staging install writes.
            destination = directory / "install"
            run(*command, "install", "-C", directory, "--no-rebuild", "--destdir", destination)
            shutil.copytree(destination / prefix.relative_to("/"), prefix, dirs_exist_ok=True, symlinks=True)
        else:
            run(*command, "install", "-C", directory, "--no-rebuild")

    def cmake(name, source, *options):
        directory = build_dirs / name
        run("cmake", "-G", "Ninja", "-S", source, "-B", directory,
            f"-DCMAKE_INSTALL_PREFIX={prefix}", "-DCMAKE_INSTALL_LIBDIR=lib",
            "-DCMAKE_BUILD_TYPE=Release", *cmake_cross_args, *options)
        run("cmake", "--build", directory, "--parallel", jobs)
        run("cmake", "--install", directory)

    ffmpeg = build_dirs / "ffmpeg"
    ffmpeg.mkdir()
    ffmpeg_platform = []
    if windows:
        ffmpeg_platform = ["--enable-cross-compile", "--target-os=mingw32", "--arch=x86_64",
                           f"--cross-prefix={WINDOWS_TRIPLE}-", f"--cc={WINDOWS_TRIPLE}-clang",
                           "--enable-schannel", "--enable-d3d11va", "--enable-dxva2"]
    ffmpeg_options = [f"--prefix={prefix}", "--enable-shared", "--disable-static",
                      "--disable-gpl", "--disable-nonfree", "--disable-version3", "--disable-autodetect",
                      "--disable-programs", "--disable-doc", "--disable-avdevice", *ffmpeg_platform]
    run(project["ffmpeg"] / "configure", *ffmpeg_options, cwd=ffmpeg)
    run("make", "-j", jobs, cwd=ffmpeg)
    run("make", "install", cwd=ffmpeg)

    meson("freetype", "-Dzlib=disabled")
    meson("fribidi", "-Dbin=false", "-Ddocs=false", "-Dtests=false")
    meson("harfbuzz", "-Dfreetype=enabled", "-Dtests=disabled", "-Dutilities=disabled")
    if windows:
        meson("libass", "-Ddirectwrite=enabled", "-Drequire-system-font-provider=true")
        shader_sources = project["shaderc"] / "third_party"
        for name, directory in (("glslang", "glslang"), ("SPIRV-Headers", "spirv-headers"),
                                ("SPIRV-Tools", "spirv-tools")):
            shutil.copytree(project[name], shader_sources / directory)
        cmake("shaderc", project["shaderc"], "-DSHADERC_SKIP_TESTS=ON", "-DSHADERC_SKIP_EXAMPLES=ON",
              "-DSHADERC_SKIP_COPYRIGHT_CHECK=ON", "-DSHADERC_SKIP_EXECUTABLES=ON",
              "-DSPIRV_SKIP_EXECUTABLES=ON",
              "-DENABLE_GLSLANG_BINARIES=OFF")
        cmake("spirv-cross", project["spirv-cross"], "-DSPIRV_CROSS_CLI=OFF", "-DSPIRV_CROSS_ENABLE_TESTS=OFF",
              "-DSPIRV_CROSS_SHARED=ON", "-DSPIRV_CROSS_STATIC=OFF")
        placebo = ["-Dd3d11=enabled", "-Dshaderc=enabled"]
        mpv = ["-Dwin32-threads=enabled", "-Dwasapi=enabled", "-Dd3d11=enabled",
               "-Dshaderc=enabled", "-Dspirv-cross=enabled"]
    else:
        cmake("expat", project["expat"] / "expat", "-DEXPAT_SHARED_LIBS=ON", "-DEXPAT_BUILD_TOOLS=OFF",
              "-DEXPAT_BUILD_EXAMPLES=OFF", "-DEXPAT_BUILD_TESTS=OFF", "-DEXPAT_BUILD_DOCS=OFF")
        meson("fontconfig", "--sysconfdir=/etc", "-Dxml-backend=expat", "-Dcache-build=disabled",
              use_destdir=True)
        meson("libass", "-Dfontconfig=enabled", "-Drequire-system-font-provider=true")
        alsa = build_dirs / "alsa-lib"
        alsa.mkdir()
        run(project["alsa-lib"] / "configure", f"--prefix={prefix}", "--with-configdir=/usr/share/alsa",
            "--with-plugindir=/usr/lib/x86_64-linux-gnu/alsa-lib", "--disable-static", "--disable-python",
            cwd=alsa)
        run("make", "-j", jobs, cwd=alsa)
        destination = alsa / "install"
        run("make", "install", f"DESTDIR={destination}", cwd=alsa)
        shutil.copytree(destination / prefix.relative_to("/"), prefix, dirs_exist_ok=True, symlinks=True)
        placebo = []
        mpv = ["-Dalsa=enabled", "-Diconv=enabled"]

    # libplacebo's Vulkan stubs still include the API declarations.
    vulkan_include = project["vulkan-headers"] / "include"
    vulkan_c_args = json.dumps([f"-I{vulkan_include}"])
    meson("libplacebo", "-Ddemos=false", f"-Dc_args={vulkan_c_args}", *placebo)
    meson("mpv", "-Dgpl=false", "-Dlibmpv=true", "-Dcplayer=false", "-Dbuild-date=false",
          "-Db_lundef=true", "-Dgl=disabled", "-Dlua=disabled", *mpv)

    if windows:
        available = list((prefix / "bin").glob("*.dll"))
        toolchain_bin = project["llvm-mingw"] / WINDOWS_TRIPLE / "bin"
        available.extend(toolchain_bin / name for name in ("libc++.dll", "libunwind.dll", "libwinpthread-1.dll"))
        runtime = {library.name.lower(): library for library in available}
        entry_point = "libmpv-2.dll"
        shutil.copytree(LLVM_NOTICES, notices / "llvm")
    else:
        runtime = {}
        for library in sorted((prefix / "lib").glob("*.so*")):
            if not library.is_symlink():
                name = subprocess.check_output(["patchelf", "--print-soname", library], text=True).strip()
                runtime[name] = library
        entry_point = "libmpv.so.2"

    # Walk imports from libmpv so optional byproducts stay out of the package.
    pending = [entry_point]
    while pending:
        name = pending.pop()
        library = runtime[name]
        destination = libraries / (library.name if windows else name)
        if destination.exists():
            continue
        shutil.copyfile(library, destination)
        if windows:
            imports = subprocess.check_output([project["llvm-mingw"] / "bin/llvm-objdump", "-p", library], text=True)
            needed = [imported.lower() for imported in re.findall(r"DLL Name: (\S+)", imports)]
            run(f"{WINDOWS_TRIPLE}-strip", "--strip-unneeded", destination)
        else:
            needed = subprocess.check_output(["patchelf", "--print-needed", library], text=True).splitlines()
            # Resolve private dependencies without affecting JVM or host library lookup.
            run("patchelf", "--set-rpath", "$ORIGIN", destination)
            run("strip", "--strip-unneeded", destination)
            destination.chmod(0o755)
        pending.extend(dependency for dependency in needed if dependency in runtime)

    shutil.copyfile(SOURCE_GUIDE, notices / "SOURCE.md")
    shutil.copyfile(LOCK, notices / LOCK.name)
    ffmpeg_configure = notices / "ffmpeg-configure.txt"
    ffmpeg_configure.write_text("./configure " + " ".join(ffmpeg_options) + "\n", encoding="utf-8")
    source_archive = bundle / "playback-source.tar.xz"
    with tarfile.open(source_archive, "w:xz", preset=0) as tar:
        for source in source_files:
            tar.add(source, arcname=f"sources/{source.name}")
        tar.add(ffmpeg_configure, arcname=ffmpeg_configure.name)
        for path in (RECIPE, RECIPE.with_name("package_desktop.py")):
            tar.add(path, arcname=f"scripts/{path.name}")
        for path in (LOCK, SOURCE_GUIDE):
            tar.add(path, arcname=f"desktop/packaging/{path.name}")
        if windows:
            tar.add(LLVM_NOTICES, arcname="desktop/packaging/playback-licenses/llvm")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", choices=("linux-x86_64", "windows-x86_64"))
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--source-cache", type=Path, help="Directory of previously downloaded source archives")
    parser.add_argument("--jobs", default=min(os.cpu_count() or 2, 4), type=int)
    args = parser.parse_args()
    if platform.system() != "Linux" or platform.machine() != "x86_64":
        parser.error("building the playback libraries requires Linux x86-64")
    if args.jobs < 1:
        parser.error("--jobs must be positive")
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=True)
    with (tempfile.TemporaryDirectory(prefix="muxgrid-playback-") as work,
          tempfile.TemporaryDirectory(dir=output) as scratch):
        staging = Path(scratch)
        build(args.target, Path(work), args.source_cache, staging, str(args.jobs))
        bundle = output / args.target
        previous = staging / "previous"
        if bundle.exists():
            bundle.rename(previous)
        try:
            (staging / args.target).rename(bundle)
        except OSError:
            if previous.exists():
                previous.rename(bundle)
            raise


if __name__ == "__main__":
    main()
