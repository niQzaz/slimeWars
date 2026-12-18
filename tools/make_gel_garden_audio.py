"""Original, deterministic synthesized music and game cues; requires numpy and ffmpeg."""
import math, subprocess, tempfile, wave
from pathlib import Path
import numpy as np

RATE=32000
OUT=Path(__file__).resolve().parents[1]/'game/src/main/assets/audio'
OUT.mkdir(exist_ok=True,parents=True)
rng=np.random.default_rng(42)
def timeline(seconds): return np.arange(round(seconds*RATE),dtype=np.float64)/RATE
def freq(midi): return 440*2**((midi-69)/12)
def note(midi,seconds,gain=1.,attack=.015,decay=3.,kind='bell'):
    t=timeline(seconds); f=freq(midi)
    if kind=='pad':
        tone=np.sin(math.tau*f*t)+.21*np.sin(math.tau*f*2*t+.45)+.11*np.sin(math.tau*f*3*t)
        env=np.sin(np.pi*t/seconds)**1.5
    else:
        phase=math.tau*f*t
        tone=np.sin(phase)+.26*np.sin(phase*2.01)*np.exp(-t*5)+.12*np.sin(phase*3.02)*np.exp(-t*10)
        env=np.minimum(1,t/attack)*np.exp(-t*decay)*np.minimum(1,(seconds-t)/.06)
    return gain*tone*env
def sweep(seconds,lo,hi,gain=1,noise=0):
    t=timeline(seconds);phase=math.tau*(lo*t+(hi-lo)*t*t/(2*seconds))
    env=np.minimum(1,t/.009)*np.exp(-t*8)*np.minimum(1,(seconds-t)/.035)
    return gain*env*(np.sin(phase)+.2*np.sin(2*phase)+noise*rng.normal(size=len(t)))
def mix(dst,src,at,loop=False):
    a=round(at*RATE)
    if loop:
        for i in range(len(src)):
            dst[(a+i)%len(dst)]+=src[i]
    else: dst[a:a+min(len(src),len(dst)-a)]+=src[:len(dst)-a]
def save(name,data,peak=.69):
    # Uniform headroom; limiter not needed. Keep fades from modular cue envelopes.
    data=np.nan_to_num(data);data=data/max(1e-10,np.max(np.abs(data)))*peak
    with tempfile.TemporaryDirectory() as d:
        path=Path(d)/'source.wav'
        with wave.open(str(path),'wb') as w:
            w.setnchannels(1);w.setsampwidth(2);w.setframerate(RATE);w.writeframes((data*32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-i',str(path),'-c:a','libvorbis','-q:a','4',str(OUT/(name+'.ogg'))],check=True)
# A restrained original 32-second loop: four different voicings, soft droplets,
# long crossing pads, circular overlap at the boundary. All note data authored here.
music=np.zeros(32*RATE)
chords=[(48,55,60,64),(45,52,59,64),(41,48,57,60),(43,50,57,62),
        (48,55,60,67),(45,52,57,64),(41,48,55,60),(43,50,59,62)]
motif=[(0.5,72),(1.5,76),(3.25,79),(4.5,76),(6.0,71),(7.5,69),
       (8.75,72),(10.0,69),(11.5,67),(13.0,74),(14.6,71),(15.5,69),
       (16.5,72),(17.75,79),(19,76),(20.5,76),(22,74),(23.3,69),
       (24.5,72),(26.25,67),(27.5,69),(29,71),(30.75,74)]
for bar,ch in enumerate(chords):
    for j,key in enumerate(ch):
        mix(music,note(key,5.2,.055 if j else .075,kind='pad'),bar*4-.6,True)
    for step,idx in [(0.0,0),(1.0,2),(2.5,1),(3.25,3)]:
        mix(music,note(ch[idx]+12,1.8,.032,attack=.045,decay=2.8),bar*4+step,True)
for at,key in motif:
    dry=note(key,1.45,.09,attack=.018,decay=3.1)
    mix(music,dry,at,True);mix(music,dry*.18,at+.24,True)
save('garden-loop',music,.62)

def cue(name,seconds,parts,peak=.66):
    data=np.zeros(round(seconds*RATE))
    for at,part in parts:mix(data,part,at)
    save(name,data,peak)
cue('select',.20,[(0,note(85,.20,.8,decay=10)),(0,sweep(.14,540,720,.16))],.48)
cue('dispatch',.36,[(0,sweep(.32,240,600,.8,.04)),(.09,note(76,.25,.35,decay=8))])
cue('boost',.44,[(0,sweep(.40,340,980,.5)),(.06,note(76,.34,.44,decay=6)),(.15,note(83,.29,.45,decay=6))])
cue('reinforce',.28,[(0,note(72,.28,.7,decay=7)),(.07,note(79,.20,.45,decay=10))],.48)
cue('impact',.23,[(0,sweep(.20,180,65,.7,.25)),(.025,note(43,.18,.3,decay=12))],.54)
cue('capture',.65,[(0,note(65,.65,.4,decay=5)),(.10,note(72,.52,.55,decay=5)),(.20,note(77,.43,.48,decay=5)),(.30,note(81,.33,.32,decay=7))])
cue('upgrade',.62,[(0,sweep(.42,340,620,.28)),(.04,note(74,.55,.5,decay=5)),(.15,note(81,.45,.5,decay=5)),(.27,note(86,.33,.42,decay=6))])
cue('victory',1.25,[(0,note(65,1.1,.38,decay=2.8)),(.14,note(69,1.02,.37,decay=3.2)),(.28,note(72,.92,.44,decay=3.2)),(.42,note(77,.83,.50,decay=3)),(.57,note(81,.66,.40,decay=3.4))])
cue('defeat',.96,[(0,note(62,.90,.48,decay=3.5)),(.20,note(57,.75,.49,decay=3.5)),(.36,note(50,.59,.56,decay=3.5))])
