package io.github.niqzaz.slimewars.game;

/** A nearby second press must not cross a menu transition. Battle input is independent. */
final class TransitionGuard {
    private long started;
    private float x,y;
    private boolean armed;

    void arm(float x,float y,long now) {
        this.x=x;
        this.y=y;
        started=now;
        armed=true;
    }

    boolean blocks(float px,float py,long now) {
        if (!armed) return false;
        float dx=px-x,dy=py-y;
        if (now-started >= 350_000_000L || dx*dx+dy*dy > 48*48) armed=false;
        return armed;
    }
}
