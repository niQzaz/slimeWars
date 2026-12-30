package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Army;
import io.github.niqzaz.slimewars.model.Faction;
import io.github.niqzaz.slimewars.model.GameWorld;
import io.github.niqzaz.slimewars.model.Position;
import io.github.niqzaz.slimewars.simulation.GameSimulation;

import java.util.Objects;
import java.util.List;
import java.util.LinkedHashSet;

/**
 * Headless match controller. Translates a player selection/dispatch into a validated
 * command, owns the match lifecycle and keeps presentation out of the game model.
 */
public final class BattleSession {
    public enum Action {
        SELECTED, CANCELLED, BLOCKED, SENT, SENT_BOOSTED, GROUP_SENT, GROUP_SENT_BOOSTED, UPGRADE_STARTED, UPGRADE_IN_PROGRESS, UPGRADE_TOO_EXPENSIVE, MAX_LEVEL, NO_BASE, NOT_OWNED, NO_UNITS, MATCH_OVER, PAUSED
    }

    private ReplayGoal.Tracker replay;
    public void startReplayGoal(ReplayGoal goal) {
        if (getTick()!=0 || replay!=null) throw new IllegalStateException("Only at launch");
        replay=new ReplayGoal.Tracker(Objects.requireNonNull(goal));
    }
    public ReplayGoal replayGoal(){return replay==null?null:replay.goal;}
    public int replayCount(){return replay==null?0:replay.count;}
    public boolean replayWon(){
        return replay!=null && state==MatchState.VICTORY && replay.count==replay.goal.required;
    }

    private final GameWorld world;
    private final GameSimulation simulation;
    private final EnemyAi opponent;
    private final ExpeditionGoal goal;
    private final FrontMap front;
    private Rematch rematch;
    public Rematch rematch(){return rematch;}
    BattleSession(Rematch rule, GameWorld world, EnemyAi ai){
        this(world,ai);
        rematch=Objects.requireNonNull(rule);
    }
    private final int evolutionStage, evolutionStages;
    private MatchState state;
    private boolean paused;
    private Integer selectedBaseId;
    private long selectedOwnershipRevision;
    private DispatchShare share = DispatchShare.HALF;

    /** Passive session remains available for deterministic fixtures and training scenarios. */
    public BattleSession(GameWorld world) {
        this(world, null);
    }

    /** A new session gets its own opponent and tick schedule. */
    public BattleSession(GameWorld world, EnemyAi opponent) {
        this(world,opponent,null);
    }

    public BattleSession(GameWorld world, EnemyAi opponent, Expedition expedition) {
        this(world,opponent,expedition,0);
    }
    public BattleSession(GameWorld world, EnemyAi opponent, Expedition expedition,int evolutionStage){
        this(world,opponent,expedition,evolutionStage,evolutionStage>0?3:0);
    }
    public BattleSession(GameWorld world, EnemyAi opponent, Expedition expedition,int evolutionStage,int evolutionStages){
        this(world,opponent,expedition,evolutionStage,evolutionStages,expedition==null?ExpeditionObjective.CONQUEST:ExpeditionObjective.legacy(expedition));
    }
    public BattleSession(GameWorld world,EnemyAi opponent,Expedition expedition,int evolutionStage,int evolutionStages,ExpeditionObjective objective){
        this(world, opponent, expedition, evolutionStage, evolutionStages, objective, null);
    }
    BattleSession(GameWorld world, EnemyAi opponent, Expedition expedition, int evolutionStage,
                  int evolutionStages, ExpeditionObjective objective, FrontMap front) {
        this.front = front;
        if(evolutionStage<0||evolutionStage>evolutionStages)throw new IllegalArgumentException("Invalid run stage");
        this.evolutionStage=evolutionStage;this.evolutionStages=evolutionStages;
        this.opponent = opponent;
        this.goal=front!=null ? new ExpeditionGoal(objective,front) : expedition==null?null:new ExpeditionGoal(expedition,Objects.requireNonNull(objective));
        this.world = Objects.requireNonNull(world, "world");
        if(objective.apex()!=(world.apex()!=null)||(objective.apex()&&world.apex().kind()!=objective.apexKind()))
            throw new IllegalArgumentException("Apex objective and world must agree");
        this.simulation = new GameSimulation(world);
        this.state = MatchState.evaluate(world);
    }

    public FrontMap front() { return front; }
    public int evolutionStage(){return evolutionStage;}
    public int evolutionStages(){return evolutionStages;}
    public Expedition expedition(){return goal==null?null:goal.expedition;}
    public ExpeditionObjective objective(){return goal==null?ExpeditionObjective.CONQUEST:goal.objective;}
    public List<Integer> objectiveTargets(){return rematch!=null?List.of(rematch.active()):goal==null?List.of():goal.targets;}
    public int objectiveOwned(Faction faction){return goal==null?0:goal.owned(world,faction);}
    public int requiredHoldTicks(){return goal==null?0:goal.requiredTicks();}
    public int expeditionHeldTicks(){return goal==null?0:goal.held();}
    public Faction expeditionHolder(){return goal==null?Faction.NEUTRAL:goal.holder();}
    public boolean expeditionTrailMastered(){return goal!=null&&goal.mastered();}
    private MatchState evaluate(){return rematch!=null?rematch.state(world):goal==null?MatchState.evaluate(world):goal.state(world);}

    public GameWorld getWorld() { return world; }
    public MatchState getState() { return state; }
    public long getTick() { return simulation.getTick(); }
    public DispatchShare getShare() { return share; }
    public boolean isPaused() { return paused; }

    public void pause() {
        if (state == MatchState.RUNNING) {
            paused = true;
            cancelSelection();
        }
    }

    public void resume() {
        paused = false;
    }

    public void setShare(DispatchShare share) {
        this.share = Objects.requireNonNull(share, "share");
    }

    public Base getSelectedBase() {
        Base selected = selectedBaseId == null ? null : world.getBase(selectedBaseId);
        return selected != null && selected.getOwner() == Faction.PLAYER
            && selected.getOwnershipRevision() == selectedOwnershipRevision ? selected : null;
    }

    public int getSelectedSendSize() {
        Base selected = getSelectedBase();
        return selected == null ? 0 : sendSizeFrom(selected);
    }

    /** Count for any owned source using the current global dispatch fraction. */
    public int sendSizeFrom(Base source) {
        return source == null || source.getOwner() != Faction.PLAYER
            ? 0 : share.unitsFrom(source.getGarrison());
    }

    public double getRenderOffsetSeconds() { return simulation.getRenderOffsetSeconds(); }

    public void cancelSelection() {
        selectedBaseId = null;
    }

    /** Active match time ends on the exact decisive tick, not on the next render frame. */
    public void update(double seconds) {
        if (state != MatchState.RUNNING || paused) {
            return;
        }
        simulation.updateWhile(seconds, () -> evaluate() == MatchState.RUNNING, () -> {
            if (opponent != null) {
                if(rematch!=null){
                    int remaining=rematch.goal()-rematch.score(Faction.PLAYER);
                    opponent.updateObjective(world,simulation.getTick(),rematch.active(),
                        rematch.moving()?Math.min(remaining,rematch.untilSwitch()):remaining);
                } else if (front != null && objective() == ExpeditionObjective.RELAY_HOLD) {
                    opponent.updateHold(world, simulation.getTick(), goal.targets.get(0),
                        Expedition.HOLD_TICKS - (goal.holder()==Faction.PLAYER ? goal.held() : 0));
                } else opponent.update(world, simulation.getTick());
            }
        }, () -> {if(goal!=null)goal.tick(world);if(rematch!=null)rematch.tick(world);});
        state = evaluate();
        if (state != MatchState.RUNNING || getSelectedBase() == null) {
            cancelSelection();
        }
    }

    public Action clickAt(Position position) {
        return clickAt(position, LevelFactory.BASE_RADIUS);
    }

    /** Presentation can enlarge touch hit targets without changing simulation geometry. */
    public Action clickAt(Position position, double hitRadius) {
        Objects.requireNonNull(position, "position");
        if (!Double.isFinite(hitRadius) || hitRadius <= 0) {
            throw new IllegalArgumentException("Invalid hit radius");
        }
        if (state != MatchState.RUNNING) {
            return Action.MATCH_OVER;
        }
        if (paused) return Action.PAUSED;
        Base closest = findBaseAt(position, hitRadius);
        if (closest == null) {
            cancelSelection();
            return Action.NO_BASE;
        }
        return clickBase(closest.getId());
    }

    /** Shared hit testing for tap and drag; equal distances resolve by stable base ID. */
    public Base findBaseAt(Position position, double hitRadius) {
        Objects.requireNonNull(position, "position");
        if (!Double.isFinite(hitRadius) || hitRadius <= 0) {
            throw new IllegalArgumentException("Invalid hit radius");
        }
        Base closest = null;
        double closestDistance = hitRadius;
        // Ties use the first base in stable ID order.
        for (Base base : world.getBases()) {
            double distance = position.distanceTo(base.getPosition());
            if (distance <= hitRadius
                && (closest == null || distance < closestDistance)) {
                closest = base;
                closestDistance = distance;
            }
        }
        return closest;
    }

    public Action clickBase(int baseId) {
        if (state != MatchState.RUNNING) {
            return Action.MATCH_OVER;
        }
        if (paused) return Action.PAUSED;
        Base target = world.getBase(baseId);
        if (target == null) {
            cancelSelection();
            return Action.NO_BASE;
        }

        Base source = getSelectedBase();
        if (source == null) {
            cancelSelection();
            if (target.getOwner() != Faction.PLAYER) {
                return Action.NOT_OWNED;
            }
            selectedBaseId = target.getId();
            selectedOwnershipRevision = target.getOwnershipRevision();
            return Action.SELECTED;
        }
        if (source.getId() == target.getId()) {
            return upgradeBase(target.getId());
        }

        return dispatchFrom(source.getId(), target.getId());
    }

    /** Validate and spend exactly once when the construction begins. */
    public Action upgradeBase(int baseId) {
        if (state != MatchState.RUNNING) return Action.MATCH_OVER;
        if (paused) return Action.PAUSED;
        Base base = world.getBase(baseId);
        if (base == null) return Action.NO_BASE;
        if (base.getOwner() != Faction.PLAYER) return Action.NOT_OWNED;
        cancelSelection();
        if (base.isConstructing()) return Action.UPGRADE_IN_PROGRESS;
        if (base.getLevel().next() == null) return Action.MAX_LEVEL;
        if(!base.upgrade(Faction.PLAYER))return Action.UPGRADE_TOO_EXPENSIVE;
        if(replay!=null)replay.add(ReplayGoal.BUILD);
        return Action.UPGRADE_STARTED;
    }

    /** All validated sources issue their own existing army command at the current
     * simulation tick. Selection order is stable, duplicates and self-sends are ignored.
     * No simulation advance, resource sharing, or change to per-route trail bonuses. */
    public Action dispatchGroup(List<Integer> sourceIds,int targetId){
        if(state!=MatchState.RUNNING)return Action.MATCH_OVER;
        if(paused)return Action.PAUSED;
        if(world.getBase(targetId)==null){cancelSelection();return Action.NO_BASE;}
        // Validate the entire group before spending any units. Sweeping a friendly post
        // on the way to an illegal target must not accidentally fire from that post.
        var sources=new LinkedHashSet<>(sourceIds);
        Base target=world.getBase(targetId);
        for (int id:sources) {
            Base b=world.getBase(id);
            if (b!=target && sendSizeFrom(b)>0 && !world.canMarch(b,target)) {
                cancelSelection();
                return Action.BLOCKED;
            }
        }
        int sent=0;
        boolean boosted=false;
        for(int id:sources){
            if(id==targetId)continue;
            Base source=world.getBase(id);
            if(source==null||source.getOwner()!=Faction.PLAYER||sendSizeFrom(source)==0)continue;
            Action action=dispatchFrom(id,targetId);
            if(action==Action.SENT||action==Action.SENT_BOOSTED){
                sent++;boosted|=action==Action.SENT_BOOSTED;
            }
        }
        cancelSelection();
        if(sent==0)return Action.NO_UNITS;
        if(sent==1)return boosted?Action.SENT_BOOSTED:Action.SENT;
        if(replay!=null && target.getOwner()==Faction.ENEMY) replay.add(ReplayGoal.GROUP);
        return boosted?Action.GROUP_SENT_BOOSTED:Action.GROUP_SENT;
    }

    /** A gesture names its actual source; a previous tap selection cannot redirect it. */
    public Action dispatchFrom(int sourceId, int targetId) {
        if (state != MatchState.RUNNING) return Action.MATCH_OVER;
        if (paused) return Action.PAUSED;
        Base source = world.getBase(sourceId);
        Base target = world.getBase(targetId);
        if (source == null || target == null) return Action.NO_BASE;
        if (source.getOwner() != Faction.PLAYER) return Action.NOT_OWNED;
        if (sourceId == targetId) return Action.CANCELLED;
        if (!world.canMarch(source,target)) {
            cancelSelection();
            return Action.BLOCKED;
        }
        int units = sendSizeFrom(source);
        if (units == 0) {
            return Action.NO_UNITS;
        }
        Army army = new SendArmyCommand(Faction.PLAYER, source.getId(), target.getId(), units).execute(world);
        cancelSelection();
        if(replay!=null)replay.sent(source,target,share,army.isTrailBoosted(),world.border());
        return army.isTrailBoosted() ? Action.SENT_BOOSTED : Action.SENT;
    }
}

