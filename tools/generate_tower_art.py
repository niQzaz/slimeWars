#!/usr/bin/env python3
"""Original, deterministic gel citadel atlas, 4 columns x 3 factions + one dust cell.
Run with Inkscape installed; source vectors kept here, generated RGBA PNG at runtime."""
import tempfile
from pathlib import Path
from subprocess import run

CELL=192
palette=[
    ('#b7ffda','#63d7a6','#23796e','#123d3f','#0f292d','#e7fff0'),
    ('#ffe0b7','#ef987b','#a64b51','#572d3c','#301e2e','#fff0d5'),
    ('#e6ddff','#ac9adc','#685b9e','#393452','#272538','#f2eaff'),
]
parts=['<svg xmlns="http://www.w3.org/2000/svg" width="768" height="768" viewBox="0 0 768 768"><defs>']
for f,(hi,mid,shade,deep,dark,shine) in enumerate(palette):
    parts.append(f'''
    <linearGradient id="body{f}" x1="0" y1="0" x2=".85" y2="1">
      <stop stop-color="{hi}"/><stop offset=".30" stop-color="{mid}"/><stop offset=".75" stop-color="{shade}"/><stop offset="1" stop-color="{deep}"/>
    </linearGradient>
    <linearGradient id="rim{f}" x1=".1" y1="0" x2=".9" y2="1">
      <stop stop-color="{shine}"/><stop offset=".42" stop-color="{mid}"/><stop offset="1" stop-color="{shade}"/>
    </linearGradient>
    <radialGradient id="window{f}" cx=".35" cy=".22" r=".8">
      <stop stop-color="{shade}"/><stop offset=".62" stop-color="{deep}"/><stop offset="1" stop-color="{dark}"/>
    </radialGradient>
    ''')
parts.append('''<radialGradient id="ground"><stop stop-color="#08191b" stop-opacity=".66"/><stop offset=".7" stop-color="#08191b" stop-opacity=".36"/><stop offset="1" stop-color="#08191b" stop-opacity="0"/></radialGradient>
<radialGradient id="dust"><stop stop-color="#fff1cd" stop-opacity=".95"/><stop offset=".47" stop-color="#dcc49e" stop-opacity=".8"/><stop offset=".76" stop-color="#bc9c71" stop-opacity=".37"/><stop offset="1" stop-color="#b99874" stop-opacity="0"/></radialGradient></defs>''')

def ellipse(x,y,rx,ry,fill,extra=''):
    return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{fill}" {extra}/>'
def path(d,fill,extra=''):
    return f'<path d="{d}" fill="{fill}" {extra}/>'
def pod(f,x,y,scale,tall=False):
    hi,mid,shade,deep,dark,shine=palette[f]
    # A raised, organically shaped tower with a clear roof rim and luminous door.
    out=[f'<g transform="translate({x} {y}) scale({scale})">']
    out.append(ellipse(0,24,35,15,'url(#ground)'))
    out.append(path('M -29 19 Q -36 5 -27 -11 L -25 -30 Q -18 -43 0 -43 Q 22 -43 28 -28 L 31 14 Q 29 33 0 34 Q -25 34 -29 19 Z',f'url(#body{f})',f'stroke="{deep}" stroke-width="3" stroke-linejoin="round"'))
    out.append(ellipse(0,-28,31,17,f'url(#rim{f})',f'stroke="{shade}" stroke-width="2"'))
    out.append(ellipse(0,-30,20,9,f'url(#window{f})'))
    out.append(path('M -20 -27 Q -14 -39 4 -39', 'none',f'stroke="{shine}" stroke-opacity=".83" stroke-width="3" stroke-linecap="round"'))
    out.append(path('M -17 24 L -18 5 Q -16 -9 0 -10 Q 15 -9 18 5 L 17 24 Q 3 30 -17 24 Z',f'url(#window{f})',f'stroke="{deep}" stroke-width="1.5"'))
    out.append(path('M -12 7 Q -8 -2 0 -2 Q 8 -2 12 7','none',f'stroke="{hi}" stroke-opacity=".7" stroke-width="2.4" stroke-linecap="round"'))
    if tall:
        out.append(ellipse(0,-52,11,18,f'url(#rim{f})',f'stroke="{shade}" stroke-width="2"'))
        out.append(ellipse(-3,-58,3,5,shine,'opacity=".8"'))
    out.append('</g>')
    return ''.join(out)
for f,(hi,mid,shade,deep,dark,shine) in enumerate(palette):
    for level in range(1,5):
        parts.append(f'<g transform="translate({(level-1)*CELL} {f*CELL})">')
        parts.append(ellipse(96,143,85 if level>1 else 60,35,'url(#ground)'))
        # Organic foundation remains a consistent center. Additive structures change silhouette distinctly.
        width=49 if level==1 else 69 if level==2 else 81
        parts.append(ellipse(96,126,width,32,f'url(#body{f})',f'stroke="{deep}" stroke-width="4"'))
        parts.append(ellipse(96,119,width-6,23,f'url(#rim{f})',f'opacity=".82"'))
        if level>=4:
            parts.append(pod(f,96,69,.88,True))
        if level>=2:
            parts.append(pod(f,40 if level>=3 else 47,100,.77))
        if level>=3:
            parts.append(pod(f,150,100,.77))
        # Front main gate — intentionally dark central area for the live garrison count.
        parts.append(path('M 48 133 Q 43 118 49 98 L 53 72 Q 56 53 76 46 Q 96 36 116 46 Q 136 53 139 72 L 143 98 Q 149 118 144 133 Q 131 151 96 152 Q 61 151 48 133 Z',f'url(#body{f})',f'stroke="{deep}" stroke-width="4" stroke-linejoin="round"'))
        parts.append(ellipse(96,64,45,24,f'url(#rim{f})',f'stroke="{shade}" stroke-width="2.6"'))
        parts.append(ellipse(96,62,29,14,f'url(#window{f})'))
        parts.append(path('M 64 65 Q 66 49 92 45 Q 108 43 123 52','none',f'stroke="{shine}" stroke-opacity=".78" stroke-width="4" stroke-linecap="round"'))
        parts.append(path('M 61 108 Q 61 81 96 81 Q 131 81 131 108 L 128 132 Q 96 148 64 132 Z',f'url(#window{f})',f'stroke="{deep}" stroke-width="3"'))
        parts.append(path('M 65 104 Q 65 88 82 85 M 110 85 Q 127 88 127 104','none',f'stroke="{hi}" stroke-opacity=".53" stroke-width="3" stroke-linecap="round"'))
        # Four rank lamps below the central count; never rely on faction color alone.
        for lamp in range(level):
            x=96+(lamp-(level-1)/2)*12
            parts.append(ellipse(x,139,4,4,hi,f'stroke="{deep}" stroke-width="1.4"'))
        for x in (53,139):
            parts.append(ellipse(x,119,5,8,mid,f'opacity=".9" stroke="{shade}" stroke-width="1.5"'))
        parts.append('</g>')
# Standalone dust cell: several overlapping, textured puffs, not a luminous magic effect.
parts.append('<g transform="translate(0 576)">')
for x,y,r in [(62,103,58),(123,99,56),(94,67,59),(78,130,45),(132,136,38)]:
    parts.append(ellipse(x,y,r,r*.76,'url(#dust)'))
parts.append('</g></svg>')
output=Path('game/src/main/resources/art/towers-v21.png').resolve()
with tempfile.TemporaryDirectory() as tmp:
    source=Path(tmp)/'atlas.svg'
    source.write_text(''.join(parts),encoding='utf8')
    run(['inkscape',str(source),'--export-type=png','--export-filename='+str(output)],check=True)
