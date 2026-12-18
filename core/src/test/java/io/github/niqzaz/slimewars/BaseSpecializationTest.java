package io.github.niqzaz.slimewars;

import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.match.*;
import io.github.niqzaz.slimewars.model.*;
import io.github.niqzaz.slimewars.simulation.GameSimulation;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BaseSpecializationTest {
    private static Base base(int id,double x,Faction owner,int n,double rate,BaseRole role){
        return new Base(id,new Position(x,0),owner,n,rate,role);
    }
    private static Army send(GameWorld world,int a,int b,int n){
        return world.sendArmy(world.getBase(a).getOwner(),a,b,n,100);
    }
    private static void finish(GameSimulation sim,Army army){while(!army.isComplete())sim.step();}
    @Test void rolesModifyProductionWithoutChangingNeutralOrLevelRules(){
        for(Faction f:new Faction[]{Faction.PLAYER,Faction.ENEMY}){
            Base normal=base(1,0,f,0,1,BaseRole.STANDARD);
            Base nursery=base(2,0,f,0,1,BaseRole.NURSERY);
            Base fort=base(3,0,f,0,1,BaseRole.FORTRESS);
            assertEquals(1.35,nursery.getProductionRate(),1e-12);
            assertEquals(.85,fort.getProductionRate(),1e-12);
            normal.produce(20);nursery.produce(20);fort.produce(20);
            assertEquals(20,normal.getGarrison());assertEquals(27,nursery.getGarrison());assertEquals(17,fort.getGarrison());
            nursery.capture(f==Faction.PLAYER?Faction.ENEMY:Faction.PLAYER,1);
            assertEquals(BaseRole.NURSERY,nursery.getRole());assertEquals(1.35,nursery.getProductionRate(),1e-12);
        }
        Base neutral=base(4,0,Faction.NEUTRAL,10,1,BaseRole.NURSERY);
        neutral.produce(20);assertEquals(10,neutral.getGarrison());assertEquals(0,neutral.getProductionRate());
    }
    @Test void armorDoesNotDependOnWavePartitionOrFaction(){
        for(Faction attacker:new Faction[]{Faction.PLAYER,Faction.ENEMY}){
            Faction defender=attacker==Faction.PLAYER?Faction.ENEMY:Faction.PLAYER;
            for(boolean split:new boolean[]{false,true}){
                GameWorld world=new GameWorld();
                world.addBase(base(1,0,attacker,30,0,BaseRole.STANDARD));
                world.addBase(base(2,100,defender,10,0,BaseRole.FORTRESS));
                GameSimulation sim=new GameSimulation(world);
                if(split)for(int i=0;i<8;i++)finish(sim,send(world,1,2,1));
                else finish(sim,send(world,1,2,8));
                Base fort=world.getBase(2);
                assertEquals(4,fort.getGarrison());assertEquals(2,fort.getArmorCarry());
                // Friendly waves ignore and do not reset existing armor carry.
                world.addBase(base(3,200,defender,10,0,BaseRole.STANDARD));
                finish(sim,send(world,3,2,2));
                assertEquals(6,fort.getGarrison());assertEquals(2,fort.getArmorCarry());
                finish(sim,send(world,1,2,1));
                assertEquals(6,fort.getGarrison());assertEquals(0,fort.getArmorCarry());
                finish(sim,send(world,1,2,11));
                assertEquals(attacker,fort.getOwner());assertEquals(BaseRole.FORTRESS,fort.getRole());
                assertEquals(0,fort.getArmorCarry());
            }
        }
    }
    @Test void inverseArmorPredictionIsExactAcrossCarries(){
        for(int carry=0;carry<3;carry++)for(int need=1;need<500;need++){
            long raw=BaseRole.FORTRESS.rawForDamage(need,carry);
            assertEquals(need,BaseRole.FORTRESS.hostileDamage(raw,carry));
            assertTrue(BaseRole.FORTRESS.hostileDamage(raw-1,carry)<need);
        }
    }
    @Test void relayExtendsOutgoingOnlyAndRespectsTierLimitsAndClassic(){
        for(Faction owner:new Faction[]{Faction.PLAYER,Faction.ENEMY})for(boolean trails:new boolean[]{true,false}){
            GameWorld world=new GameWorld(trails);
            world.addBase(base(1,0,owner,100,0,BaseRole.RELAY));
            world.addBase(base(2,100,owner,100,0,BaseRole.STANDARD));
            GameSimulation sim=new GameSimulation(world);
            finish(sim,send(world,1,2,1));assertNull(world.getTrail(1,2));
            for(int i=0;i<4;i++){
                Army order=send(world,1,2,6);finish(sim,order);
                if(trails){
                    var t=world.getTrail(1,2);int tier=Math.min(i+1,3);
                    assertEquals(tier,t.level());assertEquals(320+80L*(tier-1),t.lifetimeTicks());
                    assertEquals(t.lifetimeTicks(),t.remainingTicks(world.getTick()));
                    assertEquals(tier==1?25:tier==2?40:55,t.speedBonusPercent());
                }else{assertNull(world.getTrail(1,2));assertEquals(100,order.getSpeed());}
            }
            finish(sim,send(world,2,1,6));
            if(trails){
                assertEquals(240,world.getTrail(2,1).lifetimeTicks());
                sim.update(24.05);assertNull(world.getTrail(1,2));
                finish(sim,send(world,1,2,6));assertEquals(1,world.getTrail(1,2).level());
                world.getBase(1).capture(owner==Faction.PLAYER?Faction.ENEMY:Faction.PLAYER,10);
                assertNull(world.getTrail(1,2));assertEquals(BaseRole.RELAY,world.getBase(1).getRole());
            }else assertTrue(world.getTrails().isEmpty());
        }
    }
    @Test void aiSendsEnoughRawUnitsToCaptureFortress(){
        for(boolean tactical:new boolean[]{true,false}){
            GameWorld world=new GameWorld();
            world.addBase(base(1,0,Faction.ENEMY,40,0,BaseRole.STANDARD));
            world.addBase(base(2,100,Faction.NEUTRAL,12,0,BaseRole.FORTRESS));
            Army order=new EnemyAi(new EnemyAi.Settings(0,40,8,2,tactical)).update(world,0);
            assertNotNull(order);assertEquals(2,order.getTargetBaseId());
            assertEquals(20,order.getInitialSize());
            finish(new GameSimulation(world),order);
            assertEquals(Faction.ENEMY,world.getBase(2).getOwner());
        }
    }
    @Test void existingCampaignRemainsStandardAndSkirmishRolesAreIndependent(){
        for(CampaignLevel level:CampaignLevel.values())if(!level.hasSpecializations())
            assertTrue(level.newSession().getWorld().getBases().stream().allMatch(b->b.getRole()==BaseRole.STANDARD));
        GameWorld trails=LevelFactory.createSpecializedSkirmish(true),classic=LevelFactory.createSpecializedSkirmish(false);
        assertEquals(9,trails.getBases().size());
        for(Base base:trails.getBases()){
            Base other=classic.getBase(base.getId());assertNotSame(base,other);
            assertEquals(base.getRole(),other.getRole());
            assertEquals(base.getGarrison(),other.getGarrison());
            assertEquals(base.getProductionRate(),other.getProductionRate());
        }
        assertEquals(4,trails.getBases().stream().map(Base::getRole).distinct().count());
    }
    @Test void specializedSimulationIsDeterministicAcrossFramePartition(){
        BattleSession a=new BattleSession(LevelFactory.createSpecializedSkirmish(true),new EnemyAi(EnemyAi.Settings.standard()));
        BattleSession b=new BattleSession(LevelFactory.createSpecializedSkirmish(true),new EnemyAi(EnemyAi.Settings.standard()));
        a.dispatchFrom(2,8);b.dispatchFrom(2,8);
        a.dispatchFrom(1,7);b.dispatchFrom(1,7);
        a.update(20);for(int i=0;i<1200;i++)b.update(1.0/60);
        assertEquals(a.getTick(),b.getTick());assertEquals(a.getWorld().getTrails(),b.getWorld().getTrails());
        assertEquals(snapshot(a),snapshot(b));
    }
    private static List<?> snapshot(BattleSession session){
        return session.getWorld().getBases().stream().map(b->List.of(b.getOwner(),b.getGarrison(),b.getRole(),b.getArmorCarry(),b.getProductionProgress())).toList();
    }
}
