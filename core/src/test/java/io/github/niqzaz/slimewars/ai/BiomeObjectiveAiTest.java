package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.evolution.EvolutionRules;
import io.github.niqzaz.slimewars.model.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BiomeObjectiveAiTest {
    @Test void opponentPrioritizesEitherUncapturedMarkedRelay(){
        for(int captured:new int[]{7,8}){
            GameWorld w=new GameWorld(true,EvolutionRules.NONE,BiomeRule.CRYSTAL);
            w.addBase(new Base(1,new Position(50,100),Faction.PLAYER,300));
            w.addBase(new Base(2,new Position(650,100),Faction.ENEMY,100));
            w.addBase(new Base(5,new Position(550,100),Faction.NEUTRAL,4));
            w.addBase(new Base(7,new Position(450,200),captured==7?Faction.ENEMY:Faction.NEUTRAL,10,1,BaseRole.RELAY));
            w.addBase(new Base(8,new Position(450,0),captured==8?Faction.ENEMY:Faction.NEUTRAL,10,1,BaseRole.RELAY));
            EnemyAi ai=new EnemyAi(new EnemyAi.Settings(0,30,8,2,true).withStrategy(),Set.of(7,8));
            Army sent=ai.update(w,0);
            assertNotNull(sent);
            assertEquals(captured==7?8:7,sent.getTargetBaseId());
            assertEquals(Faction.ENEMY,sent.getOwner());
        }
    }
}
