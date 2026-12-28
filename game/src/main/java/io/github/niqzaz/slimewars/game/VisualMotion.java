package io.github.niqzaz.slimewars.game;

/** Easing and scale rules are pure, shared by real-time presentation and tests. */
final class VisualMotion {
    private VisualMotion(){}
    // The last three whole or partial seconds, at 20 simulation ticks per second.
    static int countdown(int ticks){return ticks>0&&ticks<=60?(ticks+19)/20:0;}
    static float clamp(float t){return Math.max(0,Math.min(1,t));}
    static float ease(float t){float p=1-clamp(t);return 1-p*p*p;}
    static float pulse(double clock,int id,boolean reduced){
        return reduced?1:1+.025f*(float)Math.sin(clock*3.1+id*.82);
    }
    static float colonySize(int tier){return 114+4.5f*(Math.max(1,Math.min(4,tier))-1);}
    static int revealedStars(int stars,float age,boolean reduced){
        return reduced?stars:Math.min(stars,Math.max(0,1+(int)Math.floor((age-.20f)/.22f)));
    }
    static long displayedTime(long ticks,float age,boolean reduced){return reduced?ticks:(long)(ticks*(double)ease(age/.85f));}
}
