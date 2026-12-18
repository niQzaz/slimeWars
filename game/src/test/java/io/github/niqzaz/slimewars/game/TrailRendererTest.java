package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailRendererTest {
    @Test void progressUsesCurrentLevelLifetimeAndSelection() {
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(200,350),Faction.PLAYER,100,0));
        w.addBase(new Base(2,new Position(800,350),Faction.PLAYER,0,0));
        GameSimulation sim=new GameSimulation(w);
        TrailRenderer renderer=new TrailRenderer();
        for(int level=1;level<=3;level++) {
            Army a=w.sendArmy(Faction.PLAYER,1,2,6,100);
            while(!a.isComplete()) sim.step();
            renderer.prepare(w,w.getBase(1),w.getBase(2),sim.getTick()*.05,false);
            var view=renderer.visuals().get(0);
            assertEquals(level,view.trail().level());
            assertEquals(12+(level-1)*4,view.secondsLeft());
            assertEquals(1f,view.remaining());
            assertTrue(view.highlighted());
        }
        sim.update(10);
        renderer.prepare(w,null,null,sim.getTick()*.05,true);
        assertEquals(.5f,renderer.visuals().get(0).remaining());
        w.getBase(2).capture(Faction.ENEMY,10);
        renderer.prepare(w,null,null,sim.getTick()*.05,true);
        assertTrue(renderer.visuals().isEmpty());
        assertFalse(renderer.hasPlayerTrail());
    }
}
