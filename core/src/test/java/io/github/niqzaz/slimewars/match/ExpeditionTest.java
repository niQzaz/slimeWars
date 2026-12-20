package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class ExpeditionTest {
    @Test void sectorsHaveStableSeparatedSymmetricDistinctBoards(){
        Set<String> layouts=new HashSet<>();
        for(int n=1;n<=Expedition.COUNT;n++){
            Expedition e=new Expedition(n);
            GameWorld a=e.newWorld(),b=e.newWorld();
            assertEquals(snapshot(a),snapshot(b));
            assertTrue(layouts.add(snapshot(a)));
            assertTrue(a.isLivingTrailsEnabled());
            var bases=new ArrayList<>(a.getBases());
            assertEquals(Faction.NEUTRAL,a.getBase(e.targetId()).getOwner());
            if(e.control())assertEquals(BaseRole.RELAY,a.getBase(e.targetId()).getRole());
            for(Base base:bases){
                assertTrue(base.getPosition().y()>=210&&base.getPosition().y()<=520);
                for(Base other:bases)if(other!=base)
                    assertTrue(base.getPosition().distanceTo(other.getPosition())>=110,n+" "+base.getId()+"/"+other.getId());
                if(base.getId()==e.targetId())continue;
                Base mirror=a.getBase(base.getId()%2==1?base.getId()+1:base.getId()-1);
                assertEquals(1100,base.getPosition().x()+mirror.getPosition().x());
                assertEquals(base.getPosition().y(),mirror.getPosition().y());
                assertEquals(base.getGarrison(),mirror.getGarrison());assertEquals(base.getRole(),mirror.getRole());
                if(base.getOwner()==Faction.PLAYER)assertEquals(Faction.ENEMY,mirror.getOwner());
            }
        }
        assertThrows(IllegalArgumentException.class,()->new Expedition(0));
        assertThrows(IllegalArgumentException.class,()->new Expedition(25));
    }
    private static String snapshot(GameWorld w){
        StringBuilder out=new StringBuilder();
        for(Base b:w.getBases())out.append(b.getPosition()).append(b.getOwner()).append(b.getRole()).append(b.getGarrison()).append('|');
        return out.toString();
    }
    @Test void controlRequiresContinuousOwnershipAndStopsExactlyAtDecisiveTick(){
        Expedition e=new Expedition(2);GameWorld w=e.newWorld();BattleSession session=new BattleSession(w,null,e);
        Base target=w.getBase(e.targetId());target.capture(Faction.PLAYER,25);
        session.update(10.0);assertEquals(199,session.expeditionHeldTicks());
        session.pause();session.update(80);assertEquals(199,session.expeditionHeldTicks());
        session.resume();
        target.capture(Faction.ENEMY,20);target.capture(Faction.PLAYER,20); // even same-tick recapture resets
        session.update(.05);assertEquals(0,session.expeditionHeldTicks());
        session.update(19.95);assertEquals(MatchState.RUNNING,session.getState());
        session.update(5);assertEquals(MatchState.VICTORY,session.getState());
        assertEquals(601,session.getTick());assertEquals(Expedition.HOLD_TICKS,session.expeditionHeldTicks());
    }
    @Test void rivalCanWinByHoldingSameRelayAndNoControlWinInConquest(){
        for(int n:new int[]{1,2}){
            Expedition e=new Expedition(n);GameWorld w=e.newWorld();
            BattleSession s=new BattleSession(w,null,e);
            w.getBase(e.targetId()).capture(Faction.ENEMY,25);
            s.update(20.05);
            assertEquals(e.control()?MatchState.DEFEAT:MatchState.RUNNING,s.getState());
            assertEquals(0,e.medals(s));
        }
    }
    @Test void deterministicWithFramePartitioning(){
        Expedition e=new Expedition(4);BattleSession a=e.newSession(Difficulty.NORMAL),b=e.newSession(Difficulty.NORMAL);
        for(int i=0;i<1200;i++){a.update(.05);b.update(.01);b.update(.04);}
        assertEquals(a.getTick(),b.getTick());assertEquals(a.getState(),b.getState());
        assertEquals(a.expeditionHeldTicks(),b.expeditionHeldTicks());
        assertEquals(snapshot(a.getWorld()),snapshot(b.getWorld()));
    }
    @Test void masteryRequiresActualLevelTwoTrailAndVictory(){
        Expedition e=new Expedition(1);GameWorld w=e.newWorld();BattleSession s=new BattleSession(w,null,e);
        s.setShare(DispatchShare.HALF);s.dispatchFrom(1,3);s.update(5);
        assertFalse(s.expeditionTrailMastered());
        s.dispatchFrom(1,3);s.update(5);
        assertTrue(s.expeditionTrailMastered());assertEquals(0,e.medals(s));
        for(Base base:w.getBases())if(base.getOwner()==Faction.ENEMY)base.capture(Faction.PLAYER,1);
        s.update(.05);assertEquals(7,e.medals(s));
    }
    @Test void eachSectorCanBeWonWithOrdinaryCommands(){
        var failed=new ArrayList<String>();
        for(int n=1;n<=Expedition.COUNT;n++){
            Expedition e=new Expedition(n);
            for(Difficulty difficulty:Difficulty.values()){
                BattleSession victory=null;
                for(int opening=0;opening<5&&victory==null;opening++)
                  for(int cadence:new int[]{12,8,16,6,20,10,4,5,7,9,13,18,24,30}){
                    for(boolean focus:new boolean[]{true,false}){
                      for(int reserve:new int[]{15,8,-1}){
                        BattleSession session=e.newSession(difficulty);
                        if(opening>0){
                            session.setShare(opening==1||opening==3?DispatchShare.HALF:DispatchShare.THREE_QUARTERS);
                            session.dispatchFrom(1,e.control()?e.targetId():5);
                            if(opening>=3){session.setShare(DispatchShare.HALF);session.dispatchFrom(3,e.control()?e.targetId():7);}
                        }
                        for(int i=0;i<6000&&session.getState()==MatchState.RUNNING;i++){
                            if(i%cadence==0){
                                var order=LogisticsReferencePlayer.choose(session.getWorld(),e.control()&&focus?e.targetId():0);
                                if(order!=null){session.setShare(order.share());session.dispatchFrom(order.from(),order.to());}
                                else if(reserve>=0)LogisticsReferencePlayer.invest(session,reserve);
                            }
                            session.update(.05);
                        }
                        if(session.getState()==MatchState.VICTORY){victory=session;break;}
                      }
                      if(victory!=null)break;
                    }
                    if(victory!=null)break;
                }
                // Paid-upgrade opening: invest in the main tower, then commit the
                // remaining two armies to the flanks. Especially useful for hard sieges.
                if(victory==null && e.layout()==Expedition.Layout.SIEGE){
                    BattleSession session=e.newSession(difficulty);
                    assertEquals(BattleSession.Action.UPGRADE_STARTED,session.upgradeBase(1));
                    session.setShare(DispatchShare.ALL);
                    session.dispatchFrom(1,5);session.dispatchFrom(3,7);
                    for(int i=0;i<6000&&session.getState()==MatchState.RUNNING;i++){
                        if(i%16==0){
                            var order=LogisticsReferencePlayer.choose(session.getWorld());
                            if(order!=null){session.setShare(order.share());session.dispatchFrom(order.from(),order.to());}
                            else LogisticsReferencePlayer.invest(session,0);
                        }
                        session.update(.05);
                    }
                    if(session.getState()==MatchState.VICTORY)victory=session;
                }
                System.out.printf("Expedition %02d %s %s %s%n",n,e.layout(),difficulty,victory==null?"not cleared":"tick "+victory.getTick());
                if(victory==null)failed.add(n+" "+difficulty);
            }
        }
        assertTrue(failed.isEmpty(),failed.toString());
    }
}
