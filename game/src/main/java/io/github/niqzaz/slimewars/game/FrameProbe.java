package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import java.util.Arrays;
import java.util.Locale;

/** Opt-in diagnostic only: host frame spacing and render-thread submit duration, not GPU timing. */
final class FrameProbe {
    private static final int WINDOW=120;
    private final double[] spacing=new double[WINDOW],submit=new double[WINDOW];
    private Screen current;
    private int frames;
    private double totalDelta;
    private String summary="";
    String summary(){return summary;}
    void reset(){current=null;frames=0;totalDelta=0;summary="";}
    void sample(Screen screen,float delta,long nanos){
        if(screen==null||!Float.isFinite(delta)||delta<=0||nanos<0)return;
        if(screen!=current){reset();current=screen;return;}
        totalDelta+=delta;
        spacing[frames]=delta*1000d;submit[frames]=nanos/1e6;
        if(++frames<WINDOW)return;
        Arrays.sort(spacing);Arrays.sort(submit);
        Gdx.app.log("FrameProbe",String.format(Locale.ROOT,
            "%s %d frames: spacing p50 %.2f p95 %.2f p99 %.2f ms; render submit p50 %.2f p95 %.2f p99 %.2f ms",
            screen.getClass().getSimpleName(),WINDOW,spacing[59],spacing[113],spacing[118],submit[59],submit[113],submit[118]));
        summary=String.format(Locale.ROOT,"%.0f FPS / %.0f ms",WINDOW/totalDelta,spacing[113]);
        frames=0;totalDelta=0;
    }
}
