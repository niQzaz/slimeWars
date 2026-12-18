#!/usr/bin/env bash
# Collect non-invasive Android beta diagnostics while playing SlimeWars.
set -euo pipefail
pkg=io.github.niqzaz.slimewars
seconds=${1:-600}
out=${2:-"build/android-qa/$(date +%Y%m%d-%H%M%S)"}
[[ "$seconds" =~ ^[1-9][0-9]*$ ]] || { echo "Usage: bash tools/android_beta_probe.sh [seconds] [output-directory]" >&2; exit 2; }
command -v adb >/dev/null || { echo "Install Android platform-tools first." >&2; exit 1; }
adb get-state >/dev/null
adb shell pm path "$pkg" | grep -q '^package:' || { echo "SlimeWars is not installed." >&2; exit 1; }
mkdir -p "$out"
{
  echo "Package: $pkg"
  echo "UTC: $(date -u +%FT%TZ)"
  for prop in ro.product.model ro.build.version.release ro.build.version.sdk ro.product.cpu.abi; do
    printf '%s: ' "$prop"; adb shell getprop "$prop"
  done
  adb shell dumpsys package "$pkg" | grep -E 'versionName=|versionCode=' || true
} > "$out/device.txt"
snapshot() {
  local label=$1
  adb shell dumpsys meminfo "$pkg" > "$out/memory-$label.txt"
  adb shell dumpsys thermalservice > "$out/thermal-$label.txt" 2>&1 || true
  adb shell dumpsys gfxinfo "$pkg" > "$out/gfx-$label.txt" 2>&1 || true
}
echo "Open SlimeWars and play normally for $seconds seconds. Keep the device connected."
snapshot start
sleep "$seconds"
snapshot end
echo "Saved diagnostics to $out"
echo "gfxinfo may omit libGDX OpenGL frames; do not infer FPS from it."
echo "Review files for device identifiers before sharing."
