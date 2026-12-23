#!/usr/bin/env python3
"""Builds, checks and publishes a HeavyDuty release on GitHub in one step.

What it does, stopping at the first thing that's wrong:

1. Checks: on master, nothing uncommitted, in sync with origin, versionName bumped in
   app/build.gradle.kts and in the README ("— versión X.Y.Z"), no release vX.Y.Z yet.
2. Builds the signed release APK (:app:assembleRelease).
3. Verifies the APK: package com.waldoz.heavyduty, the versionName, versionCode = commit count,
   and that it's signed with the release key (its certificate's SHA-256 below).
4. Copies it to ../heavyduty-release/HeavyDuty-X.Y.Z.apk, with mapping-X.Y.Z.txt to read crash
   reports from that version.
5. Creates the GitHub release vX.Y.Z on this exact commit, with the notes given, and uploads the
   APK as HeavyDuty.apk — the tag and asset name the in-app update notice relies on.
6. Downloads it back from releases/latest/download and checks it's byte-for-byte the same.

Usage (from the repo root, in WSL or Windows):

    python3 tools/release.py --notes notas.md --title "aviso de versión y privacidad"
    python3 tools/release.py --notes notas.md --title "..." --dry-run   # steps 1-4 only

The GitHub token comes from git's credential helper and is never printed. Overridable with
environment variables: JAVA_HOME_WINDOWS (Windows path to a JDK), GIT (git command).
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

REPO = "Waldoz-X/HeavyDuty"
PACKAGE = "com.waldoz.heavyduty"
ASSET_NAME = "HeavyDuty.apk"
# SHA-256 of the release signing certificate: an APK signed with any other key can't update
# the installed app, so publishing one would strand everyone on their current version.
RELEASE_CERT_SHA256 = "60a0563645f0828247dc11e718d40d9a61c7aaa011c0892fb9370c92d2fe3b31"
DEFAULT_JAVA_HOME = r"C:\Program Files\Android\Android Studio\jbr"

ROOT = Path(__file__).resolve().parent.parent
APK = ROOT / "app/build/outputs/apk/release/app-release.apk"
MAPPING = ROOT / "app/build/outputs/mapping/release/mapping.txt"
RELEASES_DIR = ROOT.parent / "heavyduty-release"
IN_WSL = shutil.which("cmd.exe") is not None and os.name != "nt"


class ReleaseError(Exception):
    pass


def step(text):
    print(f"\n== {text}", flush=True)


def run(args, cwd=ROOT, input_text=None):
    result = subprocess.run(args, cwd=cwd, input=input_text, capture_output=True, text=True)
    if result.returncode != 0:
        raise ReleaseError(f"{' '.join(map(str, args[:3]))} failed:\n{result.stdout}{result.stderr}")
    return result.stdout.replace("\r", "")


def git(*args, input_text=None):
    command = os.environ.get("GIT") or ("git.exe" if IN_WSL else "git")
    return run([command, *args], input_text=input_text).strip()


def windows_path(path):
    return run(["wslpath", "-w", str(path)]).strip() if IN_WSL else str(path)


def windows_cmd(command_line):
    """Runs a Windows command line (a .bat needs cmd) with JAVA_HOME set, from the repo root."""
    java_home = os.environ.get("JAVA_HOME_WINDOWS") or DEFAULT_JAVA_HOME
    # Unquoted on purpose: quotes around the assignment don't survive the WSL-to-cmd hop.
    line = f"set JAVA_HOME={java_home}&& {command_line}"
    if IN_WSL:
        return run(["cmd.exe", "/c", line])
    return run(["cmd", "/c", line])


def java():
    java_home = os.environ.get("JAVA_HOME_WINDOWS") or DEFAULT_JAVA_HOME
    home = Path(run(["wslpath", "-u", java_home]).strip()) if IN_WSL else Path(java_home)
    return str(home / "bin" / ("java.exe" if IN_WSL or os.name == "nt" else "java"))


def version_name():
    gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    match = re.search(r'versionName\s*=\s*"(\d+\.\d+\.\d+)"', gradle)
    if not match:
        raise ReleaseError("No versionName X.Y.Z in app/build.gradle.kts")
    return match.group(1)


def github(method, url, token, body=None, content_type="application/json"):
    data = body if isinstance(body, bytes) or body is None else json.dumps(body).encode("utf-8")
    request = urllib.request.Request(url, data=data, method=method)
    request.add_header("Accept", "application/vnd.github+json")
    request.add_header("User-Agent", "HeavyDuty-release")
    if token:
        request.add_header("Authorization", f"Bearer {token}")
    if data is not None:
        request.add_header("Content-Type", content_type)
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            return response.status, json.loads(response.read().decode("utf-8"), strict=False)
    except urllib.error.HTTPError as error:
        return error.code, json.loads(error.read().decode("utf-8") or "{}", strict=False)


def github_token():
    output = git("credential", "fill", input_text="protocol=https\nhost=github.com\n\n")
    token = next((line[len("password="):] for line in output.splitlines() if line.startswith("password=")), "")
    if not token:
        raise ReleaseError("git's credential helper returned no GitHub token")
    return token


def sha256(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()


def sdk_tool(name):
    """aapt2 / apksigner from the newest build-tools of the SDK in local.properties."""
    props = (ROOT / "local.properties").read_text(encoding="utf-8")
    sdk = re.search(r"sdk\.dir=(.+)", props).group(1).strip().replace("\\:", ":").replace("\\\\", "\\")
    sdk_path = Path(run(["wslpath", "-u", sdk]).strip()) if IN_WSL else Path(sdk)
    build_tools = sorted((sdk_path / "build-tools").iterdir(), key=lambda p: [int(x) for x in re.findall(r"\d+", p.name)])
    return build_tools[-1] / name


def check_preconditions(version):
    step(f"Checks for {version}")
    branch = git("rev-parse", "--abbrev-ref", "HEAD")
    if branch != "master":
        raise ReleaseError(f"On '{branch}', not master")
    if git("status", "--porcelain"):
        raise ReleaseError("Uncommitted changes; commit or stash them first")
    git("fetch", "-q", "origin")
    if git("rev-parse", "HEAD") != git("rev-parse", "origin/master"):
        raise ReleaseError("master isn't the same as origin/master; push (or pull) first")
    if f"— versión {version}" not in (ROOT / "README.md").read_text(encoding="utf-8"):
        raise ReleaseError(f"README doesn't say '— versión {version}'")
    status, _ = github("GET", f"https://api.github.com/repos/{REPO}/releases/tags/v{version}", None)
    if status != 404:
        raise ReleaseError(f"GitHub already has a release v{version}")
    print("   master, clean, pushed, README and tag OK")


def build_and_verify(version):
    step("Building the signed release APK")
    windows_cmd("gradlew.bat :app:assembleRelease --console=plain -q")
    if not APK.exists():
        raise ReleaseError(f"No APK at {APK}")

    step("Verifying the APK")
    badging = run([str(sdk_tool("aapt2.exe" if IN_WSL or os.name == "nt" else "aapt2")), "dump", "badging", windows_path(APK)])
    first = badging.splitlines()[0]
    expected_code = git("rev-list", "--count", "HEAD")
    for needed in (f"name='{PACKAGE}'", f"versionName='{version}'", f"versionCode='{expected_code}'"):
        if needed not in first:
            raise ReleaseError(f"APK says {first!r}; expected {needed}")
    # apksigner.jar through the JDK's java, not apksigner.bat: a .bat needs cmd, whose quoting
    # doesn't survive the WSL hop.
    certs = run([java(), "-jar", windows_path(sdk_tool("lib/apksigner.jar")), "verify", "--print-certs", windows_path(APK)])
    if RELEASE_CERT_SHA256 not in certs:
        raise ReleaseError("APK isn't signed with the release key (is keystore.properties there?)")
    digest = sha256(APK)
    print(f"   {PACKAGE} {version} ({expected_code}), release key, sha256 {digest}")
    if RELEASES_DIR.is_dir():
        shutil.copyfile(APK, RELEASES_DIR / f"HeavyDuty-{version}.apk")
        print(f"   copied to {RELEASES_DIR / f'HeavyDuty-{version}.apk'}")
        # The release build's names are obfuscated: a crash report from this version can only be
        # read back with its own mapping (retrace mapping-X.Y.Z.txt report.txt).
        if MAPPING.exists():
            shutil.copyfile(MAPPING, RELEASES_DIR / f"mapping-{version}.txt")
            print(f"   mapping saved as {RELEASES_DIR / f'mapping-{version}.txt'}")
    return digest


def publish(version, title, notes, digest):
    token = github_token()
    step(f"Creating release v{version}")
    status, release = github("POST", f"https://api.github.com/repos/{REPO}/releases", token, {
        "tag_name": f"v{version}",
        "target_commitish": git("rev-parse", "HEAD"),
        "name": f"HeavyDuty {version} — {title}",
        "body": notes,
        "draft": False,
        "prerelease": False,
    })
    if status != 201:
        raise ReleaseError(f"Creating the release failed ({status}): {release.get('message')}")
    print(f"   {release['html_url']}")

    step(f"Uploading {ASSET_NAME}")
    upload_url = release["upload_url"].split("{")[0] + f"?name={ASSET_NAME}"
    status, asset = github("POST", upload_url, token, APK.read_bytes(), "application/vnd.android.package-archive")
    if status != 201 or asset.get("state") != "uploaded":
        raise ReleaseError(
            f"Upload failed ({status}): {asset.get('message')}. The release exists without its APK: "
            f"upload {ASSET_NAME} on GitHub, or delete the release and run again."
        )
    print(f"   {asset['size']} bytes uploaded")

    step("Checking the public download")
    latest = f"https://github.com/{REPO}/releases/latest/download/{ASSET_NAME}"
    with urllib.request.urlopen(urllib.request.Request(latest, headers={"User-Agent": "HeavyDuty-release"}), timeout=120) as response:
        downloaded = hashlib.sha256(response.read()).hexdigest()
    if downloaded != digest:
        raise ReleaseError(f"{latest} serves {downloaded}, not the APK just built ({digest})")
    print(f"   {latest} is the APK just built")


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--notes", required=True, help="Markdown file with the release notes (Spanish)")
    parser.add_argument("--title", required=True, help='Short title: "HeavyDuty X.Y.Z — <title>"')
    parser.add_argument("--dry-run", action="store_true", help="Check, build and verify; don't publish")
    args = parser.parse_args()

    notes = Path(args.notes).read_text(encoding="utf-8").strip()
    if not notes:
        raise ReleaseError("The notes file is empty")
    version = version_name()
    check_preconditions(version)
    digest = build_and_verify(version)
    if args.dry_run:
        step("Dry run: nothing published")
        return
    publish(version, args.title, notes, digest)
    step(f"HeavyDuty {version} published")


if __name__ == "__main__":
    try:
        main()
    except ReleaseError as error:
        print(f"\nSTOPPED: {error}", file=sys.stderr)
        sys.exit(1)
