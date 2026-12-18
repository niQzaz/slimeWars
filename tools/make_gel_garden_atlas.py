"""Original raster game sprites; reproducible Pillow/numpy artwork, no external art."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import math
import numpy as np

OUT=Path(__file__).resolve().parents[1]/'game/src/main/resources/art'
OUT.mkdir(exist_ok=True,parents=True)
S=3
COLORS=[((75,238,172),(16,103,91),(11,43,50)),((255,137,119),(155,55,70),(65,28,47)),((187,182,225),(94,83,145),(32,30,61))]

def rgba(c,a=255):return tuple(c)+(a,)
def mix(a,b,t):return tuple(round(x+(y-x)*t) for x,y in zip(a,b))
def xy(box):return tuple(round(x*S) for x in box)
def pts(p):return [(round(x*S),round(y*S)) for x,y in p]
def ellipse(im,x,y,rx,ry,c):
    ImageDraw.Draw(im).ellipse(xy((x-rx,y-ry,x+rx,y+ry)),fill=c)
def poly_shape(cx,cy,r,kind,phase=0):
    points=[]
    for i in range(120):
        a=i*math.tau/120
        if kind==0: radius=r*(1+.035*math.cos(5*a+phase)+.018*math.sin(9*a))
        else:
            sides=4 if kind==1 else 6
            # Smooth-ish facets with round tips, preserving faction-specific silhouette.
            sector=math.tau/sides
            local=(a+(0 if kind==1 else sector/2))%sector-sector/2
            polygon=math.cos(math.pi/sides)/math.cos(local)
            radius=r*(.18+.82*polygon)*(1+.018*math.sin(7*a+phase))
        points.append((cx+math.sin(a)*radius,cy-math.cos(a)*radius))
    return points

def fill_shape(im,points,top,bottom,gloss=.1):
    w,h=im.size
    mask=Image.new('L',(w,h))
    ImageDraw.Draw(mask).polygon(pts(points),fill=255)
    y,x=np.mgrid[0:h,0:w]
    t=np.clip((y/h)*.82+x/w*.16,0,1)
    val=np.asarray(top)[None,None,:]*(1-t[...,None])+np.asarray(bottom)[None,None,:]*t[...,None]
    highlight=np.exp(-((x/w-.33)**2+(y/h-.23)**2)*15)*gloss*115
    rgb=np.clip(val+highlight[...,None],0,255).astype('uint8')
    layer=Image.fromarray(np.dstack((rgb,np.array(mask))),'RGBA')
    im.alpha_composite(layer)

def rounded_path(im,p,c,width):
    ImageDraw.Draw(im).line(pts(p),fill=c,width=max(1,round(width*S)),joint='curve')

def colony(kind,level):
    im=Image.new('RGBA',(128*S,128*S))
    light,mid,dark=COLORS[kind]
    r=45.2+(level-1)*1.5
    cx,cy=64,60
    # Soft contact shadow and controlled low-alpha halo stay inside the tile.
    layer=Image.new('RGBA',im.size);ellipse(layer,64,78,48,34,(3,10,19,175))
    im.alpha_composite(layer.filter(ImageFilter.GaussianBlur(4*S)))
    layer=Image.new('RGBA',im.size);ellipse(layer,64,61,r+6,r+6,rgba(mid,108))
    im.alpha_composite(layer.filter(ImageFilter.GaussianBlur(5*S)))
    fill_shape(im,poly_shape(cx,cy+4,r+2,kind),mix(mid,dark,.3),dark,.03)
    fill_shape(im,poly_shape(cx,cy,r,kind),light,mix(mid,dark,.35),.12)
    fill_shape(im,poly_shape(cx,cy,r-4,kind),mix(light,mid,.40),mid,.21)
    # Thin engraved growth bands; more concentric membranes at higher levels.
    for band in range(level):
        radius=r-6-band*3.1
        rounded_path(im,poly_shape(cx,cy,radius,kind)+[poly_shape(cx,cy,radius,kind)[0]],
                     rgba(mix(light,mid,.33+band*.08),170),1.2)
    # Rich dark inner basin is deliberately quiet for the in-game white garrison count.
    ellipse(im,cx,cy,32,31,rgba(mix(mid,dark,.38)))
    ellipse(im,cx,cy+1,29,28,rgba(mix(dark,(5,17,25),.42)))
    ellipse(im,cx,cy+2,26,25,rgba(mix(dark,(7,24,31),.35)))
    # Crown of translucent gel buds, 1..4 visibly distinct as the colony grows.
    angles=[-35,35] if level==1 else ([-55,0,55] if level==2 else ([-70,-25,25,70] if level==3 else [-85,-43,0,43,85]))
    if kind==2: angles=[-43,43]
    for j,a in enumerate(angles):
        rad=math.radians(a)
        orbit=r-2 if kind==0 else r*.78
        x=cx+math.sin(rad)*orbit;y=cy-math.cos(rad)*orbit
        radius=6.2+(level-1)*.52
        ellipse(im,x,y+2,radius+2,radius+2,rgba(dark))
        ellipse(im,x,y,radius+1,radius+1,rgba(mid))
        ellipse(im,x,y,radius,radius,rgba(mix(mid,light,.61)))
        ellipse(im,x-1.6,y-2.0,radius*.48,radius*.43,rgba(mix(light,(255,255,255),.36)))
    for i in range(level):
        # Level pips outside the numeral zone.
        x=cx+(i-(level-1)/2)*8.5;y=cy+35
        ellipse(im,x,y,3.8,3.8,rgba(dark))
        ellipse(im,x,y,2.4,2.4,rgba(light))
    # Top glints kept off the center; no baked lettering.
    rounded_path(im,[(cx-34,cy-21),(cx-28,cy-28),(cx-23,cy-31)],rgba(mix(light,(255,255,255),.5),208),2.2)
    return im.resize((128,128),Image.Resampling.LANCZOS)

atlas=Image.new('RGBA',(512,512))
for kind in range(3):
    for tier in range(1,5):
        atlas.paste(colony(kind,tier),((tier-1)*128,kind*128))
atlas.save(OUT/'colonies.png',optimize=True)

def infantry(kind):
    im=Image.new('RGBA',(96*S,96*S))
    light,mid,dark=COLORS[kind]
    shadow=Image.new('RGBA',im.size);ellipse(shadow,48,78,32,11,(4,13,22,165))
    im.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(2*S)))
    # Hand-authored blob: curved outline sampled as asymmetric radial contour.
    points=[]
    for i in range(120):
        a=i*math.tau/120
        wave=.045*math.cos(3*a)+.035*math.cos(5*a+.6)
        crown=(5 if kind==1 else 2)*max(0,math.cos(a*2.0+.2))*max(0,math.cos(a))
        points.append((48+math.sin(a)*34*(1+wave),46-math.cos(a)*(33*(1+wave)+crown)))
    fill_shape(im,points,mix(light,(255,255,255),.25),dark,.24)
    inner=[(48+(x-48)*.9,46+(y-46)*.9) for x,y in points]
    fill_shape(im,inner,light,mix(light,mid,.7),.20)
    # Liquid highlights and darker floor of the jelly, with expressive eyes.
    ellipse(im,32,25,10,5,rgba(mix(light,(255,255,255),.67),224))
    ellipse(im,26,35,3.8,3.3,rgba((255,255,255),205))
    ellipse(im,65,57,9,7,rgba(mid,140))
    for x in [36,60]:
        ellipse(im,x,47,5.8,8.2,rgba(dark))
        ellipse(im,x-.8,44,2.2,2.5,(250,255,248,255))
        if kind==1: rounded_path(im,[(x-5,38),(x+3,41)],rgba(dark),2.6)
    if kind==0:
        rounded_path(im,[(43,59),(48,62),(53,59)],rgba(dark),2.3)
    else:
        rounded_path(im,[(43,62),(48,59),(53,62)],rgba(dark),2.3)
    return im.resize((96,96),Image.Resampling.LANCZOS)

army=Image.new('RGBA',(192,96))
for kind in range(2):army.paste(infantry(kind),(kind*96,0))
army.save(OUT/'gel-swarm.png',optimize=True)
