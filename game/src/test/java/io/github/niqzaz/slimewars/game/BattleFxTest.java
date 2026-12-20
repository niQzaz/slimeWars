package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
final class BattleFxTest {
    private GameWorld world(){
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(100,300),Faction.PLAYER,40));
        w.addBase(new Base(2,new Position(400,300),Faction.NEUTRAL,10));
        return w;
    }
    @Test void initialStateAndUnchangedFramesAreSilent(){
        BattleFx fx=new BattleFx();GameWorld w=world();
        assertNull(fx.observe(w,0));assertTrue(fx.active().isEmpty());
        assertNull(fx.observe(w,.05));
        w.getBase(1).addUnits(1);
        assertNull(fx.observe(w,.1));
    }
    @Test void impactAndReinforcementReflectCommittedArrivalFaction(){
        BattleFx fx=new BattleFx();GameWorld w=world();fx.reset(w);
        Base base=w.getBase(1);base.recordArrival(Faction.ENEMY);
        assertEquals(SoundCue.IMPACT,fx.observe(w,.05));
        assertEquals(BattleFx.Kind.IMPACT,fx.active().iterator().next().kind());
        assertNull(fx.observe(w,.06));assertEquals(1,fx.active().size());
        base.recordArrival(Faction.PLAYER);
        assertEquals(SoundCue.REINFORCE,fx.observe(w,.1));
        assertEquals(BattleFx.Kind.REINFORCE,fx.active().iterator().next().kind());
        fx.observe(w,1.0);assertTrue(fx.active().isEmpty());
    }
    @Test void captureOutranksUpgradeAndLaterWavesDoNotCutCaptureEffect(){
        BattleFx fx=new BattleFx();GameWorld w=world();fx.reset(w);
        assertTrue(w.getBase(1).upgrade(Faction.PLAYER));
        assertNull(fx.observe(w,.05));
        w.getBase(1).produce(3.5);
        Base neutral=w.getBase(2);neutral.capture(Faction.PLAYER,70);neutral.recordArrival(Faction.PLAYER);
        assertEquals(SoundCue.CAPTURE,fx.observe(w,.1));
        assertEquals(2,fx.active().size());
        assertTrue(fx.active().stream().anyMatch(c->c.kind()==BattleFx.Kind.UPGRADE));
        neutral.recordArrival(Faction.PLAYER);
        assertEquals(SoundCue.REINFORCE,fx.observe(w,.2));
        assertTrue(fx.active().stream().anyMatch(c->c.baseId()==2&&c.kind()==BattleFx.Kind.CAPTURE));
    }
    @Test void manyWavesCoalesceWithoutUnboundedVisualsAndRestartClears(){
        BattleFx fx=new BattleFx();GameWorld w=world();fx.reset(w);
        for(int i=0;i<100;i++){w.getBase(1).recordArrival(Faction.ENEMY);fx.observe(w,i*.01);}
        assertEquals(1,fx.active().size());
        assertNull(fx.observe(world(),0));assertTrue(fx.active().isEmpty());
    }
}
