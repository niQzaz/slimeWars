"""Regression guard for the original square gradient and decorative top stripe.
Reads real 1100x700 Desktop screenshots (not a synthetic renderer).
Sample strips avoid all labels, icons, legitimate outer borders and corners.
A genuine horizontal gradient jump in the interior is a failure.
"""
import pathlib
import subprocess
import sys

root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "visual-evidence")
# ImageMagick is already installed in the capture job. A PNG is 8-bit RGB here.
strips = [
    ("primary-horizontal", "425x1+70+327"),
    ("secondary-horizontal", "425x1+70+427"),
    ("secondary-vertical", "1x78+120+417"),
]
for state in ["home-ru", "hover", "pressed", "focus"]:
    image = root / f"premium-{state}.png"
    for label, region in strips:
        raw = subprocess.check_output(["convert", str(image), "-crop", region, "+repage", "-depth", "8", "rgb:-"])
        assert len(raw) >= 6 and len(raw) % 3 == 0
        jump = max(abs(raw[a]-raw[a+3]) for a in range(len(raw)-3))
        print(f"{state} {label}: maximum adjacent-channel jump = {jump}")
        if jump > 4:
            raise SystemExit(f"Unexpected internal gradient discontinuity: {state} {label}: {jump}")
