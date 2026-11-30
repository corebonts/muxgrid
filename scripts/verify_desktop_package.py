#!/usr/bin/env python3
"""Extract the release archive and decode a fixture via its launcher and bundled libmpv."""

import argparse
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from threading import Thread
from urllib.parse import quote


def verify(artifact, media, work, windows):
    if windows:
        shutil.unpack_archive(artifact, work, "zip")
        root = work / "MuxGrid"
        launcher = root / "MuxGrid.exe"
        resources = root / "app/resources/mpv"
        notices = root / "licenses"
        required = [root / "README.txt", root / "runtime/legal/java.base/LICENSE"]
        required += [resources / "libmpv-2.dll", resources / "avcodec-62.dll"]
    else:
        subprocess.run([artifact, "--appimage-extract"], cwd=work, stdout=subprocess.DEVNULL, check=True)
        root = work / "squashfs-root"
        launcher = root / "AppRun"
        resources = root / "usr/lib/app/resources/mpv"
        notices = root / "usr/share/licenses/muxgrid"
        required = [root / "usr/bin/MuxGrid", root / "usr/lib/runtime/legal/java.base/LICENSE"]
        required += [notices / "appimage-runtime/libfuse-LGPL-2.1.txt",
                     resources / "libmpv.so.2", resources / "libavcodec.so.62"]

    for file in [launcher, notices / "SOURCE.txt", notices / "playback/SOURCE.md",
                 notices / "playback/mpv/LICENSE.LGPL", notices / "playback/ffmpeg/COPYING.LGPLv2.1", *required]:
        if not file.is_file():
            raise ValueError(f"Package is missing {file.relative_to(root)}")

    env = dict(os.environ)
    for variable in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "LD_LIBRARY_PATH", "LD_PRELOAD"):
        env.pop(variable, None)
    env["PATH"] = str(Path(os.environ["SystemRoot"]) / "System32") if windows else os.defpath
    if not windows:
        for library in sorted(resources.glob("*.so.*")):
            dependencies = subprocess.check_output(["ldd", "-r", library], env=env, stderr=subprocess.STDOUT, text=True)
            if "not found" in dependencies or "undefined symbol:" in dependencies:
                raise ValueError(f"Unresolved dependencies for {library.name}\n{dependencies}")
            for dependency in dependencies.splitlines():
                name, _, location = dependency.strip().partition(" => ")
                if (resources / name).is_file() and not location.startswith(str(resources) + "/"):
                    raise ValueError(f"{library.name} resolved {name} outside the package")
    result = work / "playback result.txt"
    handler = partial(SimpleHTTPRequestHandler, directory=media.parent)
    with ThreadingHTTPServer(("127.0.0.1", 0), handler) as server:
        worker = Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            url = f"http://127.0.0.1:{server.server_port}/{quote(media.name)}"
            proc = subprocess.run([launcher, "--verify-playback", url, result], cwd=work, env=env, timeout=45)
            if result.is_file():
                print(result.read_text(encoding="utf-8"), end="")
            proc.check_returncode()
            if not result.is_file() or not result.read_text(encoding="utf-8").startswith("Decoded H.264 and AAC"):
                raise RuntimeError("The package did not report successful playback.")
        finally:
            server.shutdown()
            worker.join()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    parser.add_argument("media", type=Path, help="H.264 and AAC MPEG-TS fixture")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="MuxGrid package ") as directory:
        verify(args.package.resolve(strict=True), args.media.resolve(strict=True), Path(directory), os.name == "nt")


if __name__ == "__main__":
    main()
