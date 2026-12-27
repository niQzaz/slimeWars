package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.*;
import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;
import java.util.Set;

/** Optional alternate objectives on completed maps. All durations are simulation ticks. */
public final class Rematch {
    public static final int SWITCH = 240, HOLD = 400, SCORE = 500;
    private final List<Integer> route;
    private int elapsed, player, rival;
    private Faction holder=Faction.NEUTRAL;
    private long revision=-1;

    public static List<Integer> route(CampaignLevel level) {
        return switch(level) {
            case FIRST_CONTACT -> List.of(2);
            case CROSSROADS -> List.of(2,4,3);
            case SPLIT_STREAM -> List.of(4);
            case BLOOM_BASIN -> List.of(4,6,5);
            case LANTERN_RIDGE -> List.of(5);
            case TWIN_DELTA -> List.of(3,6,4,5);
            case SPORE_RING -> List.of(6);
            case HEART_OF_GEL -> List.of(5,7,6);
            case ROOTWORKS -> List.of(3,4,5);
            case SHELL_PASS -> List.of(4);
            case CURRENT_GATE -> List.of(3,5,4);
            case MYCELIAL_SIEGE -> List.of(4);
            case AMBER_BREACH -> List.of(4,3);
            case FLOODED_FLANK -> List.of(4);
            case BIFURCATED_FRONT -> List.of(6,3,5,4);
            case CITADEL_BREACH -> List.of(3,5,6,4);
        };
    }
    Rematch(CampaignLevel level){route=route(level);}
    public static BattleSession start(CampaignLevel level,Difficulty difficulty) {
        Rematch rule=new Rematch(level);
        GameWorld w=new GameWorld(true,io.github.niqzaz.slimewars.evolution.EvolutionRules.NONE,
            BiomeRule.NONE,level.border());
        for(var n:level.nests()){
            // Cap both sides’ starting garrisons, preserving roles and gates.
            int strength=n.owner()==Faction.NEUTRAL?n.garrison():Math.min(n.garrison(),level==CampaignLevel.HEART_OF_GEL?55:36);
            if(level.isTutorial()&&n.owner()!=Faction.NEUTRAL)strength=38;
            w.addBase(new Base(n.id(),new Position(n.x(),n.y()),n.owner(),strength,1,n.role()));
        }
        EnemyAi.Settings settings=new EnemyAi.Settings(rule.moving()?64:44,rule.moving()?36:30,6,2,true);
        var ai=new EnemyAi(difficulty.tune(settings.withStrategy()),Set.of(rule.active()),true);
        return new BattleSession(rule,w,ai);
    }
    public boolean moving(){return route.size()>1;}
    public int active(){return route.get((elapsed/SWITCH)%route.size());}
    public int next(){return route.get((elapsed/SWITCH+1)%route.size());}
    public int untilSwitch(){return SWITCH-elapsed%SWITCH;}
    public int goal(){return moving()?SCORE:HOLD;}
    public int score(Faction side){return side==Faction.PLAYER?player:side==Faction.ENEMY?rival:0;}
    void tick(GameWorld world){
        Base base=world.getBase(active());
        Faction owner=base.getOwner();
        if(!moving()&&(owner!=holder||revision!=base.getOwnershipRevision())){
            player=rival=0;
        }else if(owner==Faction.PLAYER)player++;
        else if(owner==Faction.ENEMY)rival++;
        holder=owner;
        revision=base.getOwnershipRevision();
        elapsed++;
    }
    MatchState state(GameWorld world){
        MatchState elimination=MatchState.evaluate(world);
        if(elimination!=MatchState.RUNNING)return elimination;
        if(player>=goal())return MatchState.VICTORY;
        if(rival>=goal())return MatchState.DEFEAT;
        return MatchState.RUNNING;
    }
}
