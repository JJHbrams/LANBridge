#!/usr/bin/env python3
"""Fail-closed version gate matching the Android updater's semver and versionCode."""
import json, re, subprocess, sys

BASE = "https://github.com/JJHbrams/LANBridge/releases"
PACKAGE = "io.lanbridge"
MAX = 100 * 1024 * 1024

def semver(value):
    if not isinstance(value, str) or not re.fullmatch(r"v?\d+\.\d+\.\d+", value):
        raise ValueError("Invalid release version")
    parts = tuple(int(x) for x in value.removeprefix("v").split("."))
    if any(x > 2147483647 for x in parts):
        raise ValueError("Release version exceeds updater comparator")
    return parts

def latest_asset(releases):
    valid = [(semver(r["tag_name"]), r) for r in releases
             if not r.get("draft") and re.fullmatch(r"v\d+\.\d+\.\d+", r.get("tag_name", ""))]
    if not valid:
        raise ValueError("No published APK baseline")
    _, release = max(valid, key=lambda x: x[0])
    tag = release["tag_name"]
    version = tag[1:]
    name = f"LANBridge-{version}.apk"
    assets = [a for a in release.get("assets", []) if a.get("name") == name]
    if len(assets) != 1:
        raise ValueError("Newest release has no unique expected APK")
    a = assets[0]
    digest = a.get("digest", "")
    url = f"{BASE}/download/{tag}/{name}"
    if (a.get("state") != "uploaded" or a.get("browser_download_url") != url or
            not isinstance(a.get("size"), int) or not 0 < a["size"] <= MAX or
            not isinstance(digest, str) or not re.fullmatch(r"sha256:[a-fA-F0-9]{64}", digest)):
        raise ValueError("Invalid public APK asset metadata")
    return version, digest[7:].lower(), url

def parse_badging(text):
    line = next((l for l in text.splitlines() if l.startswith("package: ")), "")
    m = re.search(r"name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", line)
    if not m or m[1] != PACKAGE:
        raise ValueError("APK package/version metadata invalid")
    code, version = int(m[2]), m[3]
    if not 0 < code <= 2100000000:
        raise ValueError("APK versionCode invalid")
    semver(version)
    return version, code

def compare(previous, candidate):
    old, old_code = previous
    new, new_code = candidate
    if semver(new) <= semver(old):
        raise ValueError(f"Display version must increase: {old} -> {new}")
    if new_code <= old_code:
        raise ValueError(f"Android versionCode must increase: {old_code} -> {new_code}")
    return f"PASS monotonic update: {old}/{old_code} -> {new}/{new_code}"

def main(argv):
    if len(argv) == 3 and argv[1] == "asset":
        with open(argv[2]) as f:
            print(*latest_asset(json.load(f)))
    elif len(argv) == 6 and argv[1] == "compare":
        _, _, aapt, baseline, candidate, version = argv
        old = parse_badging(subprocess.check_output([aapt, "dump", "badging", baseline], text=True))
        new = parse_badging(subprocess.check_output([aapt, "dump", "badging", candidate], text=True))
        if new[0] != version:
            raise ValueError("Manifest version and candidate APK differ")
        print(compare(old, new))
    else:
        raise ValueError("Usage: check-upgrade.py asset releases.json | compare AAPT BASE APK VERSION")

if __name__ == "__main__":
    try:
        main(sys.argv)
    except (ValueError, OSError, subprocess.CalledProcessError) as e:
        print(f"Release gate failed: {e}", file=sys.stderr)
        sys.exit(1)
