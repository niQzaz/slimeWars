package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

final class StrategicAiTest {
    private static EnemyAi ai(){return new EnemyAi(new EnemyAi.Settings(0,40,8,2,true).withStrategy());}
    private static Base add(GameWorld w,int id,double x,Faction owner,int garrison){
        Base b=new Base(id,new Position(x,0),owner,garrison,0);w.addBase(b);return b;
    }
    private static Army send(GameWorld w,Faction owner,int from,int to,int units){
        return new SendArmyCommand(owner,from,to,units).execute(w);
    }

    @Test void forecastMatchesRealWaveCombatWithArmorOwnershipChangesAndProduction(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.PLAYER,55);
        Base target=new Base(2,new Position(100,0),Faction.PLAYER,12,1,BaseRole.FORTRESS);w.addBase(target);
        add(w,3,250,Faction.ENEMY,60);
        send(w,Faction.PLAYER,1,2,7);
        send(w,Faction.ENEMY,3,2,12);
        new GameSimulation(w).update(.35);
        int garrison=target.getGarrison(),carry=target.getArmorCarry();double progress=target.getProductionProgress();
        double eta=1.5;int units=36;
        BattleForecast.Result predicted=new BattleForecast(w,target).withReinforcement(units,eta);
        assertTrue(predicted.complete());
        assertEquals(garrison,target.getGarrison());assertEquals(carry,target.getArmorCarry());assertEquals(progress,target.getProductionProgress());
        Army a=send(w,Faction.ENEMY,3,2,units);
        long end=DefenseForecast.arrivalTick(a.getSecondsUntilWaveArrival(a.getWaveCount()-1));
        GameSimulation s=new GameSimulation(w);for(int i=0;i<end;i++)s.step();
        assertEquals(predicted.owner(),target.getOwner());assertEquals(predicted.garrison(),target.getGarrison());
    }

    @Test void sameTickCaptureCannotBeUndoneByCallingItDefense(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.PLAYER,40);Base target=add(w,2,100,Faction.ENEMY,2);
        add(w,3,200,Faction.ENEMY,40);
        send(w,Faction.PLAYER,1,2,3);
        var predicted=new BattleForecast(w,target).withReinforcement(10,1);
        assertEquals(Faction.ENEMY,predicted.owner());
        assertEquals(20,predicted.firstLossTick());assertFalse(predicted.holds(Faction.ENEMY));
        Army response=ai().update(w,0);
        assertTrue(response==null||response.getTargetBaseId()!=2);
    }

    @Test void timelySharePreventsCaptureAndKeepsDonorSafe(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.PLAYER,40);Base target=add(w,2,100,Faction.ENEMY,11);
        Base donor=add(w,3,220,Faction.ENEMY,40);
        send(w,Faction.PLAYER,1,2,15);
        Army response=ai().update(w,0);
        assertNotNull(response);assertEquals(2,response.getTargetBaseId());
        assertEquals(10,response.getInitialSize());assertEquals(30,donor.getGarrison());
        new GameSimulation(w).update(4);
        assertEquals(Faction.ENEMY,target.getOwner());
    }

    @Test void noDispatchedOrderStripsAColonyFacingVisibleLoss(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.PLAYER,45);Base source=add(w,2,100,Faction.ENEMY,30);
        add(w,3,200,Faction.NEUTRAL,1);
        send(w,Faction.PLAYER,1,2,25);
        assertNull(ai().update(w,0));assertEquals(30,source.getGarrison());
    }

    @Test void skipsRedundantCaptureSupport(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.ENEMY,40);add(w,2,100,Faction.ENEMY,30);
        add(w,3,200,Faction.PLAYER,8);
        send(w,Faction.ENEMY,2,3,20);
        Army extra=ai().update(w,0);
        assertTrue(extra==null||extra.getTargetBaseId()!=3);
    }

    @Test void prefersCounterattackOnExposedLaunchPoint(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.ENEMY,60);add(w,2,100,Faction.PLAYER,20);
        add(w,3,-100,Faction.PLAYER,30);add(w,4,-500,Faction.NEUTRAL,150);
        send(w,Faction.PLAYER,3,4,10);
        Army attack=ai().update(w,0);
        assertNotNull(attack);assertEquals(3,attack.getTargetBaseId());
        assertEquals(30,attack.getInitialSize());
    }

    @Test void renewsUsefulRelayRouteWithRealBoostAndNoClassicBoost(){
        for(boolean trails:new boolean[]{true,false}){
            GameWorld w=new GameWorld(trails);
            w.addBase(new Base(1,new Position(0,0),Faction.ENEMY,50,0,BaseRole.RELAY));
            add(w,2,200,Faction.ENEMY,10);add(w,3,400,Faction.PLAYER,200);
            send(w,Faction.ENEMY,1,2,6);new GameSimulation(w).update(3);
            Army transfer=ai().update(w,w.getTick());
            assertNotNull(transfer);assertEquals(2,transfer.getTargetBaseId());assertEquals(trails,transfer.isTrailBoosted());
            if(trails){
                new GameSimulation(w).update(5);
                LivingTrail route=w.getTrail(1,2);
                assertNotNull(route);assertEquals(2,route.level());assertEquals(400,route.lifetimeTicks());
            }else assertTrue(w.getTrails().isEmpty());
        }
    }

    @Test void prioritizesConnectedHubAndItsCaptureSeversNetwork(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.ENEMY,80);
        add(w,2,100,Faction.PLAYER,12);
        add(w,3,-100,Faction.PLAYER,6);
        add(w,4,-350,Faction.PLAYER,100);
        send(w,Faction.PLAYER,4,3,6);
        new GameSimulation(w).update(3);
        assertEquals(12,w.getBase(3).getGarrison());
        assertEquals(1,w.networkImportance(3));
        Army attack=ai().update(w,w.getTick());
        assertNotNull(attack);assertEquals(3,attack.getTargetBaseId());
        new GameSimulation(w).update(4);
        assertEquals(Faction.ENEMY,w.getBase(3).getOwner());assertNull(w.getTrail(4,3));
        assertNotNull(w.getTrail(1,3)); // capturing order earns its own new route
    }

    @Test void boundedForecastAvoidsSpeculatingBeyondKnownHorizon(){
        GameWorld w=new GameWorld();
        add(w,1,0,Faction.PLAYER,100);Base source=add(w,2,100,Faction.ENEMY,40);
        add(w,3,200,Faction.NEUTRAL,1);
        new SendArmyCommand(Faction.PLAYER,1,2,30,.01).execute(w);
        assertFalse(new BattleForecast(w,source).baseline().complete());
        assertNull(ai().update(w,0));
    }

    @Test void everyStrategicOrderUsesPlayerSharesAndSameMovementRules(){
        for(Difficulty d:Difficulty.values()){
            GameWorld world=LevelFactory.createSpecializedSkirmish(true);
            EnemyAi enemy=new EnemyAi(d.tune(new EnemyAi.Settings(0,40,8,2,true).withStrategy()));
            GameSimulation simulation=new GameSimulation(world);
            int orders=0;
            for(int i=0;i<600;i++){
                Map<Integer,Integer> garrisons=new HashMap<>();
                for(Base b:world.getBases())garrisons.put(b.getId(),b.getGarrison());
                Army a=enemy.update(world,world.getTick());
                if(a!=null){
                    orders++;
                    int before=garrisons.get(a.getSourceBaseId());
                    assertTrue(Arrays.stream(DispatchShare.values()).anyMatch(sh->sh.unitsFrom(before)==a.getInitialSize()));
                    assertEquals(world.getDispatchSpeed(Faction.ENEMY,a.getSourceBaseId(),a.getTargetBaseId(),100),a.getSpeed());
                    assertEquals(before-a.getInitialSize(),world.getBase(a.getSourceBaseId()).getGarrison());
                }
                simulation.step();
            }
            assertTrue(orders>0);
        }
    }

    @Test void strategicCampaignRemainsDeterministicAcrossFramePartitions(){
        BattleSession a=CampaignLevel.MYCELIAL_SIEGE.newSession(Difficulty.HARD),b=CampaignLevel.MYCELIAL_SIEGE.newSession(Difficulty.HARD);
        a.dispatchFrom(1,5);b.dispatchFrom(1,5);
        a.update(20);for(int i=0;i<1200;i++)b.update(1.0/60);
        assertEquals(a.getTick(),b.getTick());
        assertEquals(snapshot(a),snapshot(b));
    }
    private static List<?> snapshot(BattleSession s){
        return List.of(s.getState(),s.getWorld().getTrails(),
            s.getWorld().getBases().stream().map(b->List.of(b.getOwner(),b.getGarrison(),b.getLevel(),b.getArmorCarry(),b.getProductionProgress())).toList(),
            s.getWorld().getArmies().stream().map(a->List.of(a.getId(),a.getSourceBaseId(),a.getTargetBaseId(),a.getSize(),a.getPosition(),a.getResolvedWaves())).toList());
    }
}
