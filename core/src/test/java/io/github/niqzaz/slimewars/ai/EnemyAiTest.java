package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.LevelFactory;
import io.github.niqzaz.slimewars.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnemyAiTest {
    private static EnemyAi ai() { return new EnemyAi(new EnemyAi.Settings(0, 40, 8, 2)); }

    @Test
    void capturesAffordableNeutralAndRetainsReserve() {
        GameWorld world = new GameWorld();
        add(world, 1, 0, Faction.ENEMY, 30);
        add(world, 2, 100, Faction.NEUTRAL, 6);
        add(world, 3, 500, Faction.PLAYER, 100);
        Army army = ai().update(world, 0);
        assertNotNull(army);
        assertEquals(Faction.ENEMY, army.getOwner());
        assertEquals(2, army.getTargetBaseId());
        assertEquals(8, army.getSize());
        assertEquals(22, world.getBase(1).getGarrison());
    }

    @Test
    void decisionCadenceAndAlreadyTargetedBasePreventSpam() {
        GameWorld world = new GameWorld();
        add(world, 1, 0, Faction.ENEMY, 50);
        add(world, 2, 100, Faction.NEUTRAL, 3);
        add(world, 3, 600, Faction.PLAYER, 100);
        EnemyAi ai = new EnemyAi(new EnemyAi.Settings(20, 40, 8, 2));
        assertNull(ai.update(world, 19));
        assertNotNull(ai.update(world, 20));
        assertNull(ai.update(world, 21));
        // No other affordable target, and neutral base already has an enemy army incoming.
        assertNull(ai.update(world, 60));
        assertEquals(1, world.getArmies().size());
    }

    @Test
    void sendsTimelyDefensiveReinforcements() {
        GameWorld world = new GameWorld();
        add(world, 1, 0, Faction.PLAYER, 40);
        add(world, 2, 300, Faction.ENEMY, 3);
        add(world, 3, 350, Faction.ENEMY, 50);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 20).execute(world);
        Army reinforcement = ai().update(world, 0);
        assertNotNull(reinforcement);
        assertEquals(Faction.ENEMY, reinforcement.getOwner());
        assertEquals(2, reinforcement.getTargetBaseId());
        assertEquals(19, reinforcement.getSize());
    }

    @Test
    void willNotStripBaseThreatenedByVisiblePlayerArmy() {
        GameWorld world = new GameWorld();
        add(world, 1, 0, Faction.PLAYER, 100);
        add(world, 2, 100, Faction.ENEMY, 15);
        add(world, 3, 200, Faction.NEUTRAL, 1);
        new SendArmyCommand(Faction.PLAYER, 1, 2, 20).execute(world);
        assertNull(ai().update(world, 0));
        assertEquals(15, world.getBase(2).getGarrison());
    }

    @Test
    void predictsTravelProductionAndDoesNotMakeHopelessAttack() {
        GameWorld world = new GameWorld();
        world.addBase(new Base(1, new Position(0, 0), Faction.ENEMY, 17, 0));
        world.addBase(new Base(2, new Position(500, 0), Faction.PLAYER, 5, 1));
        assertNull(ai().update(world, 0)); // 9 available, at least 12 required on arrival.
    }

    @Test
    void stableAiResultsAreIndependentOfRenderFramePartitioning() {
        BattleSession a = new BattleSession(LevelFactory.createPrototype(), new EnemyAi(EnemyAi.Settings.standard()));
        BattleSession b = new BattleSession(LevelFactory.createPrototype(), new EnemyAi(EnemyAi.Settings.standard()));
        a.update(20);
        for (int i = 0; i < 1200; i++) b.update(1.0 / 60.0);
        assertEquals(a.getTick(), b.getTick());
        assertEquals(snapshot(a), snapshot(b));
        assertTrue(a.getWorld().getBases().stream().filter(base -> base.getOwner() == Faction.ENEMY).count() > 2);
    }

    @Test
    void pauseFreezesAiMovementAndProductionAndRejectsOrders() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype(), new EnemyAi(EnemyAi.Settings.standard()));
        session.clickBase(1);
        session.pause();
        session.update(100);
        assertEquals(0, session.getTick());
        assertNull(session.getSelectedBase());
        assertEquals(BattleSession.Action.PAUSED, session.clickBase(1));
        assertTrue(session.getWorld().getArmies().isEmpty());
        session.resume();
        session.update(4.05);
        assertEquals(81, session.getTick());
        assertFalse(session.getWorld().getArmies().isEmpty());
    }

    @Test
    void touchRadiusMayBeEnlargedWithoutChangingDefaultHitRules() {
        BattleSession session = new BattleSession(LevelFactory.createPrototype());
        Position justOutside = new Position(150 + 45, 378);
        assertEquals(BattleSession.Action.NO_BASE, session.clickAt(justOutside));
        assertEquals(BattleSession.Action.SELECTED, session.clickAt(justOutside, 55));
    }

    @Test void difficultyTunesCadenceAndTacticsNotTroops(){
        var standard=EnemyAi.Settings.standard();
        var easy=Difficulty.EASY.tune(standard);
        var hard=Difficulty.HARD.tune(standard);
        assertTrue(easy.initialDelayTicks()>standard.initialDelayTicks());
        assertTrue(easy.decisionIntervalTicks()>standard.decisionIntervalTicks());
        assertEquals(standard,Difficulty.NORMAL.tune(standard));
        assertTrue(hard.initialDelayTicks()<standard.initialDelayTicks());
        assertTrue(hard.decisionIntervalTicks()<standard.decisionIntervalTicks());
        assertTrue(hard.tactical());assertFalse(easy.tactical());
    }
    @Test void tacticalAiCanSupportAnInsufficientVisibleAttackButNotSpamASufficientOne(){
        GameWorld world=new GameWorld();
        add(world,1,0,Faction.ENEMY,50);
        add(world,2,150,Faction.ENEMY,15);
        add(world,3,300,Faction.PLAYER,25);
        new SendArmyCommand(Faction.ENEMY,2,3,15).execute(world);
        GameWorld classic=new GameWorld();
        add(classic,1,0,Faction.ENEMY,50);add(classic,2,150,Faction.ENEMY,15);add(classic,3,300,Faction.PLAYER,25);
        new SendArmyCommand(Faction.ENEMY,2,3,15).execute(classic);
        Army basic=ai().update(classic,0);
        assertTrue(basic==null||basic.getTargetBaseId()!=3); // classic may consolidate
        EnemyAi tactical=new EnemyAi(new EnemyAi.Settings(0,40,8,2,true));
        Army support=tactical.update(world,0);
        assertNotNull(support);assertEquals(3,support.getTargetBaseId());
        assertEquals(12,support.getSize());assertEquals(38,world.getBase(1).getGarrison());
        assertNull(tactical.update(world,1)); // same decision interval

        GameWorld sufficient=new GameWorld();
        add(sufficient,1,0,Faction.ENEMY,50);
        add(sufficient,2,150,Faction.ENEMY,40);
        add(sufficient,3,300,Faction.PLAYER,25);
        new SendArmyCommand(Faction.ENEMY,2,3,40).execute(sufficient);
        Army extra=new EnemyAi(new EnemyAi.Settings(0,40,8,2,true)).update(sufficient,0);
        assertTrue(extra==null||extra.getTargetBaseId()!=3);
    }
    @Test void tacticalModeRemainsDeterministicAcrossFrameSizes(){
        var level=io.github.niqzaz.slimewars.campaign.CampaignLevel.HEART_OF_GEL;
        BattleSession a=level.newSession(Difficulty.HARD),b=level.newSession(Difficulty.HARD);
        a.update(20);
        for(int i=0;i<1200;i++)b.update(1.0/60.0);
        assertEquals(a.getTick(),b.getTick());assertEquals(snapshot(a),snapshot(b));
    }
    private void add(GameWorld world, int id, double x, Faction owner, int garrison) {
        world.addBase(new Base(id, new Position(x, 0), owner, garrison, 0));
    }

    private List<?> snapshot(BattleSession session) {
        return List.of(
            session.getState(), session.getWorld().getTrails(),
            session.getWorld().getBases().stream().map(base -> List.of(base.getId(), base.getOwner(),
                base.getGarrison(), base.getLevel(), base.getProductionProgress())).toList(),
            session.getWorld().getArmies().stream().map(army -> List.of(army.getId(), army.getOwner(),
                army.getSize(), army.getPosition(), army.getTargetBaseId(), army.getResolvedWaves(), army.getElapsedSeconds(), army.isTrailBoosted())).toList()
        );
    }
}
