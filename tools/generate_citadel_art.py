#!/usr/bin/env python3
"""Export the approved, user-supplied Citadel SVGs into one padded runtime atlas.
Requires Inkscape and Pillow. Original SVGs are never modified."""
import colorsys
import re
import tempfile
from pathlib import Path
from subprocess import run
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art-source/towers/citadel"
ART = ROOT / "game/src/main/resources/art"
CELL = 256
HEX = re.compile(r"#[0-9a-fA-F]{6}\b")

def recolor(svg, faction):
    if faction == "player":
        return svg

    def remap(match):
        value=match.group(0)
        # Preserve the near-black transparent ground shadow.
        if value.lower() == "#020a12":
            return value
        r,g,b=(int(value[k:k+2],16)/255 for k in (1,3,5))
        h,s,v=colorsys.rgb_to_hsv(r,g,b)
        if faction == "enemy":
            # Coral/red; slightly lift middle values for comparable small-scale contrast.
            h=(.024 + (h-.45)*.40)%1
            v=min(1,v*(1.08 if v<.80 else 1.0))
            s*=.95
        else:
            # Cool lilac stone and luminous violet membranes.
            h=(.744 + (h-.45)*.40)%1
            v=min(1,v*1.06)
            s*=.86
        rgb=colorsys.hsv_to_rgb(h,s,v)
        return "#"+"".join(f"{round(c*255):02x}" for c in rgb)
    return HEX.sub(remap,svg)

def main():
    atlas=Image.new("RGBA",(CELL*4,CELL*4))
    with tempfile.TemporaryDirectory() as tmp:
        tmp=Path(tmp)
        for row,faction in enumerate(("player","enemy","neutral")):
            for col in range(4):
                svg=(SOURCE/f"level-{col+1}.svg").read_text(encoding="utf-8")
                source=tmp/f"{faction}-{col+1}.svg"
                png=source.with_suffix(".png")
                source.write_text(recolor(svg,faction),encoding="utf-8")
                run(["inkscape",str(source),"--export-type=png",
                     f"--export-width={CELL}",f"--export-height={CELL}",
                     f"--export-filename={png}"],check=True)
                with Image.open(png) as result:
                    tile=result.convert("RGBA")
                    assert tile.size==(CELL,CELL)
                    bounds=tile.getbbox()
                    assert bounds and min(bounds[0],bounds[1],CELL-bounds[2],CELL-bounds[3])>=2, bounds
                    atlas.paste(tile,(col*CELL,row*CELL))
    # Reuse the original dust, independent from the tower silhouette and palette.
    with Image.open(ART/"towers-v21.png") as previous:
        dust=previous.convert("RGBA").crop((0,576,192,768))
        atlas.paste(dust.resize((CELL,CELL),Image.Resampling.LANCZOS),(0,3*CELL))
    atlas.save(ART/"towers-citadel.png",optimize=True)

if __name__ == "__main__":
    main()
