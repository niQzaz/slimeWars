"""Generate SlimeWars' original debug launcher icon (Pillow needed for regeneration only)."""
from PIL import Image, ImageDraw

size = 192
scale = 4
canvas = Image.new("RGBA", (size * scale, size * scale), (16, 26, 39, 255))
d = ImageDraw.Draw(canvas)
def box(coords): return tuple(round(v * scale) for v in coords)
d.rounded_rectangle(box((12, 12, 180, 180)), radius=36 * scale, fill="#233A47")
d.ellipse(box((33, 39, 159, 158)), fill="#4EAD98")
d.rounded_rectangle(box((29, 86, 163, 152)), radius=28 * scale, fill="#75E9B8")
d.ellipse(box((34, 36, 158, 150)), fill="#75E9B8")
d.ellipse(box((48, 47, 86, 75)), fill="#C5F8DA")
d.ellipse(box((56, 88, 78, 113)), fill="#142D36")
d.ellipse(box((114, 88, 136, 113)), fill="#142D36")
d.arc(box((78, 103, 114, 128)), 10, 170, fill="#142D36", width=4*scale)
canvas.resize((size, size), Image.Resampling.LANCZOS).save("android/src/main/res/drawable-nodpi/ic_launcher.png")
