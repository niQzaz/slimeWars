package io.github.niqzaz.slimewars.game;

/** Per-cue retrigger limits and priority; gains leave mixer headroom. */
enum SoundCue {
    SELECT("select",0,.28f,160),
    DISPATCH("dispatch",1,.40f,220),
    BOOST("boost",2,.40f,280),
    REINFORCE("reinforce",1,.25f,330),
    IMPACT("impact",1,.30f,270),
    ROTATE("rotate",3,.36f,800),
    CAPTURE("capture",3,.46f,500),
    UPGRADE("upgrade",3,.42f,500),
    VICTORY("victory",4,.46f,1200),
    DEFEAT("defeat",4,.42f,1000);
    final String asset;
    final int priority;
    final float volume;
    final long intervalNanos;
    SoundCue(String asset,int priority,float volume,long intervalMillis){
        this.asset=asset;this.priority=priority;this.volume=volume;this.intervalNanos=intervalMillis*1_000_000;
    }
}
