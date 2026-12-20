"""Digits-only BMFont from DejaVu Serif Bold; same license as existing UI.
Usage: python tools/generate_garrison_font.py [path/to/DejaVuSerif-Bold.ttf]
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
font=ImageFont.truetype(sys.argv[1] if len(sys.argv)>1 else '/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf',64)
out=Path('game/src/main/resources/ui')
asc,desc=font.getmetrics()
w,h=320,160
im=Image.new('RGBA',(w,h),(0,0,0,0))
dr=ImageDraw.Draw(im)
chars=[]
for idx,ch in enumerate('0123456789'):
    left,top,right,bottom=font.getbbox(ch,anchor='ls',stroke_width=3)
    x=idx%5*64+5; y=idx//5*80+6
    # Baked soft dark edge means a single glyph draw, no screen-space panel.
    dr.text((x-left,y-top+2),ch,anchor='ls',font=font,fill=(10,26,24,180),stroke_width=3,stroke_fill=(10,26,24,145))
    dr.text((x-left,y-top),ch,anchor='ls',font=font,fill=(245,251,234,255),stroke_width=2,stroke_fill=(19,39,35,240))
    chars.append(f'char id={ord(ch)} x={x} y={y} width={right-left} height={bottom-top+2} xoffset={left} yoffset={asc+top} xadvance={round(font.getlength(ch))} page=0 chnl=15')
im.save(out/'garrison-digits.png')
(out/'garrison-digits.fnt').write_text('info face="DejaVu Serif Bold" size=64 bold=1 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1\n'+f'common lineHeight={asc+desc} base={asc} scaleW={w} scaleH={h} pages=1 packed=0\n'+'page id=0 file="garrison-digits.png"\nchars count=10\n'+'\n'.join(chars)+'\n')
