package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.campaign.CampaignLevel;
import io.github.niqzaz.slimewars.model.*;

/** Local replay challenges. Never consulted by the AI, victory evaluator or star calculation. */
public enum ReplayGoal {
    EXPAND(2), GROUP(1), BUILD(2), TRAIL(2), SHARES(3), SUPPLY(2), GATES(2);
    public final int required;
    ReplayGoal(int required){this.required=required;}

    public static ReplayGoal forStage(CampaignLevel level,int stage){
        if(stage<0 || stage>1) return null;
        return switch(level){
            case LANTERN_RIDGE -> stage==0?EXPAND:GROUP;
            case TWIN_DELTA -> stage==0?GROUP:SHARES;
            case SPORE_RING -> stage==0?BUILD:EXPAND;
            case HEART_OF_GEL -> stage==0?SHARES:TRAIL;
            case ROOTWORKS -> stage==0?EXPAND:BUILD;
            case SHELL_PASS -> stage==0?GROUP:BUILD;
            case CURRENT_GATE -> stage==0?TRAIL:SHARES;
            case MYCELIAL_SIEGE -> stage==0?SUPPLY:GROUP;
            case AMBER_BREACH -> stage==0?SUPPLY:TRAIL;
            case FLOODED_FLANK -> stage==0?BUILD:GROUP;
            case BIFURCATED_FRONT -> stage==0?GATES:SUPPLY;
            case CITADEL_BREACH -> stage==0?TRAIL:SUPPLY;
            default -> null;
        };
    }

    static final class Tracker {
        final ReplayGoal goal;
        int count;
        private int first=-1, shares;
        Tracker(ReplayGoal goal){this.goal=goal;}
        void add(ReplayGoal event){
            if(goal==event && count<goal.required) count++;
        }
        private void distinct(int id){
            if(first==id)return;
            first=id;
            add(goal);
        }
        void sent(Base from, Base to, DispatchShare share, boolean boosted, Border border){
            if(count>=goal.required)return;
            switch(goal){
                case EXPAND -> {if(to.getOwner()==Faction.NEUTRAL) distinct(to.getId());}
                case GATES -> {if(border.opposite(from.getId())==to.getId() && from.getPosition().x()<to.getPosition().x())distinct(from.getId());}
                case TRAIL -> {if(boosted)add(TRAIL);}
                case SHARES -> {shares|=1<<share.ordinal();count=Integer.bitCount(shares);}
                case SUPPLY -> {if(to.getOwner()==Faction.PLAYER)add(SUPPLY);}
                default -> { }
            }
        }
    }
}
