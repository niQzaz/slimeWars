package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DefenseForecastTest {
    private GameWorld world(int garrison, double donorX) {
        GameWorld w=new GameWorld();
        w.addBase(new Base(1,new Position(0,0),Faction.PLAYER,60,0));
        w.addBase(new Base(2,new Position(100,0),Faction.ENEMY,garrison,0));
        w.addBase(new Base(3,new Position(donorX,0),Faction.ENEMY,40,0));
        return w;
    }
    @Test void friendlyWavesBetweenHostileWavesRemoveFalseEmergency() {
        GameWorld w=world(8,225);
        new SendArmyCommand(Faction.PLAYER,1,2,12).execute(w);
        new SendArmyCommand(Faction.ENEMY,3,2,6).execute(w);
        var p=DefenseForecast.evaluate(w,w.getBase(2),2);
        assertEquals(8,p.reserve());
        assertEquals(Long.MAX_VALUE,p.firstDeficitTick());
    }
    @Test void sameTickUsesExistingArmyOrder() {
        GameWorld a=world(3,200), b=world(3,200);
        new SendArmyCommand(Faction.PLAYER,1,2,3).execute(a);
        new SendArmyCommand(Faction.ENEMY,3,2,3).execute(a);
        new SendArmyCommand(Faction.ENEMY,3,2,3).execute(b);
        new SendArmyCommand(Faction.PLAYER,1,2,3).execute(b);
        assertEquals(new DefenseForecast.Pressure(5,20),DefenseForecast.evaluate(a,a.getBase(2),2));
        assertEquals(new DefenseForecast.Pressure(2,Long.MAX_VALUE),DefenseForecast.evaluate(b,b.getBase(2),2));
    }
    @Test void laterIdCannotCountWavesOnHostileDeadline() {
        assertEquals(3,DefenseForecast.unitsBefore(6,1.0,23));
        assertEquals(0,DefenseForecast.unitsBefore(6,1.0,20));
        assertEquals(6,DefenseForecast.unitsBefore(6,1.0,24));
    }
    @Test void tacticalAiCanReinforceAfterFirstWaveButBeforeDanger() {
        GameWorld w=world(11,220);
        new SendArmyCommand(Faction.PLAYER,1,2,15).execute(w);
        assertEquals(29,DefenseForecast.evaluate(w,w.getBase(2),2).firstDeficitTick());
        Army response=new EnemyAi(new EnemyAi.Settings(0,40,8,2,true)).update(w,0);
        assertNotNull(response);
        assertEquals(2,response.getTargetBaseId());
        assertEquals(6,response.getInitialSize());
        assertTrue(w.getBase(3).getGarrison()>=8);
    }
}
