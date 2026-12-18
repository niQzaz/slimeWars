"""Regenerate the bundled Latin and Cyrillic bitmap atlas from DejaVu Sans (requires Pillow).
See game/src/main/resources/ui/FONT-LICENSE.txt. No generation is needed at build time.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import argparse

parser = argparse.ArgumentParser()
parser.add_argument("--font", default="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
args = parser.parse_args()
out = Path("game/src/main/resources/ui")
out.mkdir(parents=True, exist_ok=True)
font = ImageFont.truetype(args.font, 40)
ascent, descent = font.getmetrics()
width, height = 512, 1024
atlas = Image.new("RGBA", (width, height), (255, 255, 255, 0))
draw = ImageDraw.Draw(atlas)
x, y, row_height = 2, 2, 0
chars = []
for number in list(range(32, 127)) + list(range(0x410, 0x450)) + [0x401, 0x451, 0x2605, 0x2606, 0x2264]:
    char = chr(number)
    left, top, right, bottom = font.getbbox(char, anchor="ls")
    w, h = right-left, bottom-top
    if x+w+2 >= width:
        x, y = 2, y + row_height + 4
        row_height = 0
    assert y+h+2 < height, "Atlas is too small"
    if w and h:
        draw.text((x-left, y-top), char, font=font, anchor="ls", fill=(255,255,255,255))
    chars.append(f"char id={number} x={x} y={y} width={w} height={h} xoffset={left} yoffset={ascent+top} xadvance={round(font.getlength(char))} page=0 chnl=15")
    x += max(w, 1) + 4
    row_height = max(row_height, h)
atlas.save(out/"slime-ui.png")
(out/"slime-ui.fnt").write_text(
    'info face="Slime UI" size=40 bold=0 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1\n'
    f'common lineHeight={ascent+descent} base={ascent} scaleW={width} scaleH={height} pages=1 packed=0\n'
    'page id=0 file="slime-ui.png"\n'
    f'chars count={len(chars)}\n'+'\n'.join(chars)+'\n', encoding="utf-8")
