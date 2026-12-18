"""Original 2D gel infantry sprites, rendered from simple shapes at 4x resolution."""
from pathlib import Path
from PIL import Image, ImageDraw

S = 4
T = 64
atlas = Image.new("RGBA", (T * 2, T))
def sprite(body, light, dark, enemy):
    image = Image.new("RGBA", (T*S, T*S))
    d = ImageDraw.Draw(image)
    def ellipse(coords, color):
        d.ellipse(tuple(round(v*S) for v in coords), fill=color)
    def polygon(coords, color):
        d.polygon([(round(x*S), round(y*S)) for x,y in coords],fill=color)
    ellipse((7,47,57,59),(7,17,28,125))
    # A low, squishy body; enemy has two pointed crests, not a copied character.
    ellipse((5,11,59,53),dark)
    if enemy:
        polygon([(9,28),(13,8),(29,18),(43,7),(54,30)],dark)
        polygon([(13,27),(16,14),(29,22),(43,13),(50,28)],body)
    ellipse((9,14,55,49),body)
    ellipse((13,16,50,37),light)
    ellipse((13,27,51,48),body)
    ellipse((12,20,22,26),(255,255,255,140))
    ellipse((21,30,27,37),(15,30,36,255))
    ellipse((37,30,43,37),(15,30,36,255))
    ellipse((23,31,25,33),(250,255,255,255))
    ellipse((39,31,41,33),(250,255,255,255))
    ellipse((29,40,35,43),dark)
    return image.resize((T,T),Image.Resampling.LANCZOS)
atlas.paste(sprite((98,223,174,255),(168,250,214,255),(37,113,97,255),False),(0,0))
atlas.paste(sprite((244,120,112,255),(255,174,154,255),(139,61,72,255),True),(64,0))
out=Path(__file__).resolve().parents[1]/"game/src/main/resources/units/swarm.png"
atlas.save(out)
