package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.model.*;

public final class TacticalChecks {
    public static void main(String[] args) {
        if (!TacticalChecks.class.desiredAssertionStatus()) throw new IllegalStateException("Use -ea");
        var w=new GameWorld(true);
        w.addBase(new Base(1,new Position(200,300),Faction.PLAYER,60,1));
        w.addBase(new Base(2,new Position(600,300),Faction.ENEMY,30,1));
        var hard=new CampaignResponse(2,true);
        assert hard.choose(w,0)==null;
        new SendArmyCommand(Faction.PLAYER,1,2,54).execute(w);
        var reply=hard.choose(w,1);
        assert reply!=null && reply.sourceId()==2 && reply.targetId()==1;
        assert reply.units()>6 && reply.units()<=30;
        assert w.getArmies().size()==1 && w.getBase(2).getGarrison()==30;
        assert hard.choose(w,160)==null;
        assert hard.choose(w,161)!=null;
        assert hard.choose(w,321)==null;
        var normal=new CampaignResponse(1,false);
        assert normal.choose(w,1)!=null && normal.choose(w,161)==null;
        var safe=new GameWorld(true);
        safe.addBase(new Base(1,new Position(200,300),Faction.PLAYER,60,1));
        safe.addBase(new Base(2,new Position(600,300),Faction.ENEMY,120,1));
        new SendArmyCommand(Faction.PLAYER,1,2,54).execute(safe);
        assert new CampaignResponse(1,false).choose(safe,1)==null;
        var strike=new CampaignResponse(2,true).choose(safe,1);
        assert strike!=null && strike.units()<=60;
        var ai=EnemyAi.campaign(new EnemyAi.Settings(10,20,6,2),Difficulty.NORMAL);
        assert ai.update(w,9)==null;
        assert ai.update(w,10)!=null && w.getArmies().size()==2;
        assert ai.update(w,11)==null && w.getArmies().size()==2;
        System.out.println("PASS campaign response, read-only planning, budget, cooldown and single order");
    }
}
