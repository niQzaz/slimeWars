"""Guard the previous battle board's flat side rails and tablet letterbox."""
from pathlib import Path
import subprocess
import sys
root=Path(sys.argv[1] if len(sys.argv)>1 else "visual-evidence")
for w,h in [(1280,720),(1440,720),(1560,720),(1600,720),(1680,720),(1024,768),(800,450)]:
    path=root/f"premium-battle-{w}x{h}.png"
    strips=[("left",f"3x{h//3}+1+{h//3}"),("right",f"3x{h//3}+{w-4}+{h//3}")]
    if (w,h)==(1024,768):
        strips.extend([("top-letterbox",f"{w//2}x3+{w//4}+1"),("bottom-letterbox",f"{w//2}x3+{w//4}+{h-4}")])
    for name,crop in strips:
        raw=subprocess.check_output(["convert",str(path),"-crop",crop,"+repage","-depth","8","rgb:-"])
        distinct=len({raw[i:i+3] for i in range(0,len(raw),3)})
        print(f"{w}x{h} {name}: {distinct} distinct RGB colors")
        if distinct<=5:
            raise SystemExit(f"Flat backdrop strip: {path.name} {name}")
