#!/usr/bin/env python3
"""Print a transfer code from an installed SlimeWars debug APK, before reinstall.
No writes to the device; requires an already authorized adb connection.
"""
import subprocess
import sys
import xml.etree.ElementTree as ET
import zlib

def main():
    try:
        command = ["adb", "exec-out", "run-as", "io.github.niqzaz.slimewars", "cat",
                   "shared_prefs/slimewars-campaign.xml"]
        result = subprocess.run(command, check=True, capture_output=True)
        root = ET.fromstring(result.stdout)
        value = root.find("./string[@name='snapshot']")
        if value is None or not value.text:
            raise ValueError("No saved campaign record found; nothing to export.")
        payload = value.text
        if payload.split("|",1)[0] not in ("v1","v2","v3") or len(payload) > 3900:
            raise ValueError("Unknown or oversized save. No export created.")
        crc = zlib.crc32(payload.encode("utf-8"))
        print(f"SLIMEWARS-1:{crc:08x}:{payload}")
    except (OSError, subprocess.CalledProcessError, ET.ParseError, ValueError) as error:
        print(f"Backup failed: {error}",file=sys.stderr)
        return 1
    return 0

if __name__ == "__main__":
    sys.exit(main())
