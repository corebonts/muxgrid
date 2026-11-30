#!/usr/bin/env python3
"""Package Compose's local app image as a Linux AppImage or a Windows ZIP."""

import argparse
import hashlib
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
PACKAGING = ROOT / "desktop" / "packaging"
APP_IMAGE = ROOT / "desktop" / "build" / "compose" / "binaries" / "main" / "app" / "MuxGrid"
DIST = ROOT / "desktop" / "build" / "dist"
APPIMAGETOOL = (
    "https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-x86_64.AppImage",
    "ed4ce84f0d9caff66f50bcca6ff6f35aae54ce8135408b3fa33abfc3cb384eb0",
)
APPIMAGE_RUNTIME = (
    "https://github.com/AppImage/type2-runtime/releases/download/continuous/runtime-x86_64",
    "617aa77314d57c8b8e4fae9c3f0b35af7b30d5529cb69e98f64f92510ed98a46",
)


def checked_download(url, expected_hash, target, local_file):
    if local_file is None:
        with urllib.request.urlopen(url, timeout=60) as response, target.open("wb") as output:
            shutil.copyfileobj(response, output)
    else:
        shutil.copyfile(local_file, target)
    with target.open("rb") as downloaded:
        actual_hash = hashlib.file_digest(downloaded, "sha256").hexdigest()
    if actual_hash != expected_hash:
        raise ValueError(f"SHA-256 mismatch for {url}: {actual_hash}")
    return target


def install_notices(directory):
    directory.mkdir(parents=True, exist_ok=True)
    for path in (ROOT / "LICENSE", ROOT / "NOTICE", PACKAGING / "THIRD-PARTY.md"):
        shutil.copyfile(path, directory / path.name)

    shutil.copytree(PACKAGING / "licenses", directory / "graphics")

    # jlink keeps module notices but commonly drops source identifiers from its release metadata.
    jdk_home = Path(os.environ["JAVA_HOME"])
    jdk_release = (jdk_home / "release").read_text(encoding="utf-8")
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    source_links = [
        f"MuxGrid source: https://github.com/corebonts/muxgrid/tree/{revision}",
        "",
        "JDK used to build the packaged runtime",
        jdk_release.rstrip(),
    ]
    properties = dict(re.findall(r'^([A-Z_]+)="([^"]*)"$', jdk_release, re.MULTILINE))
    for repo_key, revision_key in (("SOURCE_REPO", "SOURCE"), ("BUILD_SOURCE_REPO", "BUILD_SOURCE")):
        if repo_key in properties and revision_key in properties:
            repository = properties[repo_key].removesuffix(".git")
            jdk_revision = properties[revision_key].rsplit(":", 1)[-1]
            source_links.append(f"{repository}/tree/{jdk_revision}")
    (directory / "SOURCE.txt").write_text("\n".join(source_links) + "\n", encoding="utf-8")


def install_playback(bundle, resources, notices, library_name):
    if not (bundle / "lib" / library_name).is_file():
        raise ValueError(f"Missing bundled playback library: {bundle / 'lib' / library_name}")
    shutil.copytree(bundle / "lib", resources / "mpv")
    shutil.copytree(bundle / "licenses", notices / "playback")


def package_linux(args, staging, artifact):
    app_dir = staging / "MuxGrid.AppDir"
    payload = app_dir / "usr"
    shutil.copytree(APP_IMAGE, payload, symlinks=True)
    notices = payload / "share" / "licenses" / "muxgrid"
    install_notices(notices)
    install_playback(args.playback, payload / "lib/app/resources", notices, "libmpv.so.2")
    shutil.copytree(PACKAGING / "appimage-licenses", notices / "appimage-runtime")

    shutil.copyfile(PACKAGING / "AppRun", app_dir / "AppRun").chmod(0o755)
    shutil.copyfile(PACKAGING / "muxgrid.desktop", app_dir / "muxgrid.desktop")
    shutil.copyfile(ROOT / "docs" / "assets" / "muxgrid-icon.svg", app_dir / "muxgrid.svg")
    (app_dir / ".DirIcon").symlink_to("muxgrid.svg")

    tool = checked_download(*APPIMAGETOOL, staging / "appimagetool", args.appimagetool)
    runtime = checked_download(*APPIMAGE_RUNTIME, staging / "runtime-x86_64", args.appimage_runtime)
    tool.chmod(0o755)
    subprocess.run(
        [tool, "--appimage-extract-and-run", "--no-appstream", "--runtime-file", runtime, app_dir, artifact],
        env={**os.environ, "ARCH": "x86_64"},
        check=True,
    )
    artifact.chmod(0o755)


def package_windows(args, staging, artifact):
    payload = staging / "MuxGrid"
    # jpackage can copy Visual C++ runtime DLLs from the JDK. Use the system redistributable.
    redistributable = re.compile(
        r"(?:(?:vcruntime|msvcp|msvcr|concrt|vcomp|api-ms-win-crt-).*|ucrtbase)\.dll",
        re.IGNORECASE,
    )
    shutil.copytree(APP_IMAGE, payload, ignore=lambda _, names: [
        name for name in names if redistributable.fullmatch(name)
    ])
    install_notices(payload / "licenses")
    install_playback(args.playback, payload / "app/resources", payload / "licenses", "libmpv-2.dll")
    shutil.copyfile(PACKAGING / "WINDOWS-README.txt", payload / "README.txt")
    shutil.make_archive(str(artifact.with_suffix("")), "zip", root_dir=staging, base_dir="MuxGrid")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version", help="Artifact version or revision, for example v0.9.0-preview")
    parser.add_argument("--playback", type=Path, required=True, help="Platform output from build_desktop_playback.py")
    parser.add_argument("--appimagetool", type=Path, help="Use a local copy of the pinned appimagetool")
    parser.add_argument("--appimage-runtime", type=Path, help="Use a local copy of the pinned AppImage runtime")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._-]*", args.version):
        parser.error("version contains unsupported filename characters")

    host = platform.system()
    if host not in ("Linux", "Windows") or platform.machine().lower() not in ("x86_64", "amd64"):
        parser.error("packaging requires an x86-64 Linux or Windows host")
    launcher = APP_IMAGE / ("bin/MuxGrid" if host == "Linux" else "MuxGrid.exe")
    runtime_legal = APP_IMAGE / ("lib/runtime/legal" if host == "Linux" else "runtime/legal")
    if not launcher.is_file() or not runtime_legal.is_dir():
        parser.error("build the application image with :desktop:createDistributable first")
    external_library = re.compile(
        r"(?:lib)?(?:mpv|avcodec|avdevice|avfilter|avformat|avutil|swresample|swscale)"
        r"[-.0-9a-z_]*(?:\.dll|\.so(?:\..*)?)$",
        re.IGNORECASE,
    )
    if any(external_library.fullmatch(file.name) for file in APP_IMAGE.rglob("*") if file.is_file()):
        parser.error("remove staged libmpv and FFmpeg binaries and rebuild the app image before distribution")
    if "JAVA_HOME" not in os.environ:
        parser.error("set JAVA_HOME to the JDK used to build the application image")

    target = "linux-x86_64" if host == "Linux" else "windows-x86_64"
    suffix = f"{target}.{'AppImage' if host == 'Linux' else 'zip'}"
    source_archive = args.playback / "playback-source.tar.xz"
    if not source_archive.is_file():
        parser.error(f"matching playback source archive is missing: {source_archive}")
    source_name = f"muxgrid-{args.version}-{target}-playback-source.tar.xz"
    DIST.mkdir(parents=True, exist_ok=True)
    output_name = f"muxgrid-{args.version}-{suffix}"
    with tempfile.TemporaryDirectory(dir=DIST) as temporary_dir:
        staging = Path(temporary_dir)
        artifact = staging / output_name
        if host == "Linux":
            package_linux(args, staging, artifact)
        else:
            package_windows(args, staging, artifact)
        shutil.copyfile(source_archive, staging / source_name)
        (staging / source_name).replace(DIST / source_name)
        artifact.replace(DIST / output_name)
    print(DIST / output_name)


if __name__ == "__main__":
    main()
