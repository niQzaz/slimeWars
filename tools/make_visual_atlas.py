"""Generate original runtime colony/army/FX atlases; Pillow + numpy, deterministic.
The separately generated biome artwork is packed by supplying its eight-panel source.
"""
from pathlib import Path
import math, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[1] / "game/src/main/resources/art"
COLORS = [((115, 245, 180), (25, 143, 115), (8, 39, 49)),
          ((255, 158, 127), (189, 66, 73), (67, 25, 49)),
          ((211, 199, 255), (112, 95, 162), (37, 32, 63))]
S = 2
def rgb_mix(a,b,t): return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
def oval(im, x,y,rx,ry,c):
    ImageDraw.Draw(im).ellipse(tuple(round(z*S) for z in (x-rx,y-ry,x+rx,y+ry)),fill=c)
def shape(im,cx,cy,rx,ry,palette,phase,facets=5):
    """Irregular jelly membrane with directional surface lighting and refracted interior."""
    w,h=im.size
    points=[]
    for i in range(160):
        a=i*math.tau/160
        r=1+.075*math.sin(facets*a+phase)+.045*math.cos(3*a-phase)
        points.append((round((cx+rx*math.cos(a)*r)*S), round((cy+ry*math.sin(a)*r)*S)))
    mask=Image.new("L", im.size); ImageDraw.Draw(mask).polygon(points, fill=255)
    y,x=np.mgrid[0:h,0:w]; u=(x/S-cx)/rx; v=(y/S-cy)/ry
    n=np.clip(u*u+v*v,0,1.3)
    dome=np.sqrt(np.clip(1-n,0,1))
    light=np.clip(.28+.62*dome-.32*v-.12*u,0,1)
    rim=np.exp(-((n-.87)*9)**2)*(.25+.55*np.clip(-v,0,1))
    spec=np.exp(-((u+.32)**2/0.18+(v+.48)**2/0.055))
    bottom=np.exp(-((u-.22)**2/.25+(v-.75)**2/.065))
    hi,mid,lo=[np.array(c) for c in palette]
    color=lo+(mid-lo)*np.clip(light*1.35,0,1)[...,None]
    color+=(hi-mid)*(np.clip(light-.38,0,1)*1.5+rim*.65)[...,None]
    color+=(255-color)*(spec*.46+bottom*.13)[...,None]
    im.alpha_composite(Image.fromarray(np.dstack((np.clip(color,0,255).astype('uint8'),np.array(mask)))))
def shadow(im,x,y,rx,ry):
    sh=Image.new('RGBA',im.size);oval(sh,x,y,rx,ry,(2,9,15,170))
    im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(2.8*S)))
def colony(faction,tier):
    im=Image.new("RGBA",(128*S,128*S))
    hi,mid,lo=COLORS[faction]
    r=36+2.7*tier
    shadow(im,64,78,r+8,r*.66)
    # Roots seated on the floor, followed by bud crown and main living membrane.
    count=3+tier
    for i in range(count):
        a=math.tau*i/count+.55
        x=64+(r-5)*math.cos(a);y=62+(r-5)*math.sin(a)
        shape(im,x,y,10+tier*1.5,8+tier*1.3,(hi,mid,lo),a,4)
        if i%2==0: oval(im,x-1,y-2,2+tier*.35,2+tier*.35,(*rgb_mix(hi,(255,255,255),.35),225))
    shape(im,64,59,r,r*.93,(hi,mid,lo),tier*.7,6+faction)
    # A quiet, shaded translucent reservoir leaves a legible garrison area.
    shape(im,64,63,29,25,(rgb_mix(mid,lo,.70),rgb_mix(mid,lo,.85),lo),.2,5)
    for i in range(1+tier):
        a=math.pi+(i+1)*math.pi/(tier+2)
        x=64+math.cos(a)*(r-5);y=59+math.sin(a)*(r-5)
        shape(im,x,y,5+tier*.5,6+tier*.45,(hi,mid,lo),a,3)
        oval(im,x-1.6,y-2.2,1.9,1.1,(240,255,246,210))
    for n in range(tier):
        x=64+(n-(tier-1)/2)*8.5;oval(im,x,92,3.8,3.8,(*lo,255));oval(im,x,91,2.4,2.4,(*hi,255))
    return im.resize((128,128),Image.Resampling.LANCZOS)
def slime(faction,variant):
    im=Image.new("RGBA",(96*S,96*S));hi,mid,lo=COLORS[faction]
    shadow(im,48,74,30,9)
    shape(im,48,48,32+variant%2*3,29+(variant//2)*3,(hi,mid,lo),variant*1.4,4+variant)
    oval(im,33,30,8,4,(236,255,245,210));oval(im,25,37,2.5,2.5,(255,255,250,175))
    for x in (38,58):
        oval(im,x,48,5,7,(*lo,255));oval(im,x-1,46,1.7,2.2,(250,255,250,255))
    oval(im,48,59,3.7,2.1,(*lo,240))
    return im.resize((96,96),Image.Resampling.LANCZOS)
atlas=Image.new("RGBA",(512,512))
for f in range(3):
    for tier in range(1,5): atlas.paste(colony(f,tier),((tier-1)*128,f*128))
atlas.save(OUT/"colonies-v9.png",optimize=True)
units=Image.new("RGBA",(384,192))
for f in range(2):
    for v in range(4): units.paste(slime(f,v),(v*96,f*96))
units.save(OUT/"swarm-v9.png",optimize=True)
# White alpha-only textures allow reusable per-biome/faction tints in SpriteBatch.
fx=Image.new("RGBA",(256,128))
y,x=np.mgrid[0:128,0:128];r=np.sqrt(((x-63.5)/62)**2+((y-63.5)/62)**2)
for i,alpha in enumerate([np.clip(1-r,0,1)**2, np.exp(-((r-.7)/.055)**2)*np.clip((1-r)*9,0,1)]):
    rgba=np.ones((128,128,4),dtype=np.uint8)*255
    rgba[:,:,3]=(alpha*255).astype(np.uint8);fx.paste(Image.fromarray(rgba),(i*128,0))
fx.save(OUT/"effects-v9.png",optimize=True)
if len(sys.argv)>1:
    source=Image.open(sys.argv[1]).convert("RGB")
    atlas=Image.new("RGB",(1280,1280))
    for row in range(4):
        for col in range(2):
            # Remove divider pixels and sample exact cells; no adjacent biome bleed.
            left=round(col*source.width/2)+2;right=round((col+1)*source.width/2)-2
            top=round(row*source.height/4)+2;bottom=round((row+1)*source.height/4)-2
            cell=source.crop((left,top,right,bottom)).resize((640,320),Image.Resampling.LANCZOS)
            atlas.paste(cell,(col*640,row*320))
    atlas.save(OUT/"biomes-v9.jpg",quality=92,optimize=True,subsampling=0)
