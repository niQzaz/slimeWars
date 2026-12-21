package io.github.niqzaz.slimewars.match;

import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.model.*;
import java.util.Random;
import java.util.Set;
import io.github.niqzaz.slimewars.evolution.EvolutionRules;

/** Stable offline sectors. Evolution of this generator requires new sector IDs to preserve records. */
public record Expedition(int number) {
    public static final int COUNT=24;
    public static final int HOLD_TICKS=400;
    public static final int VICTORY_MEDAL=1, SPEED_MEDAL=2, TRAIL_MEDAL=4;
    public Expedition {
        if(number<1||number>COUNT)throw new IllegalArgumentException("Invalid sector");
    }
    public enum Layout { CROSSING, FLANKS, SIEGE }
    public Layout layout(){return Layout.values()[(number-1)%3];}
    public boolean control(){return number%2==0;}
    public int targetId(){return layout()==Layout.FLANKS?11:9;}
    public int speedSeconds(){return control()?80:120;}
    public int biomeIndex(){return (number-1)%8;}
    public GameWorld newWorld(){return newWorld(EvolutionRules.NONE);}
    public GameWorld newWorld(EvolutionRules rules){
        return newWorld(rules,BiomeRule.NONE);
    }
    public GameWorld newWorld(EvolutionRules rules,BiomeRule biome){
        return createField(true, rules, biome);
    }
    GameWorld createField(boolean trails, EvolutionRules rules, BiomeRule biome) {
        Random rng=new Random(0x534C494D45L+number*1009L);
        GameWorld world=new GameWorld(trails,rules,biome);
        // Paired positions, roles, production and garrisons are exactly mirrored.
        pair(world,1,145+rng.nextInt(26),355+rng.nextInt(31),Faction.PLAYER,58+rng.nextInt(7),BaseRole.STANDARD);
        pair(world,3,240+rng.nextInt(26),layout()==Layout.SIEGE?495:215,Faction.PLAYER,36+rng.nextInt(5),BaseRole.NURSERY);
        switch(layout()){
            case CROSSING -> {
                pair(world,5,378+rng.nextInt(24),510,Faction.NEUTRAL,9+rng.nextInt(5),BaseRole.NURSERY);
                pair(world,7,378+rng.nextInt(24),238,Faction.NEUTRAL,8+rng.nextInt(5),BaseRole.RELAY);
            }
            case FLANKS -> {
                pair(world,5,285+rng.nextInt(12),510,Faction.NEUTRAL,10+rng.nextInt(5),BaseRole.NURSERY);
                pair(world,7,430+rng.nextInt(12),225,Faction.NEUTRAL,10+rng.nextInt(5),BaseRole.RELAY);
                pair(world,9,430+rng.nextInt(12),510,Faction.NEUTRAL,16+rng.nextInt(5),BaseRole.FORTRESS);
            }
            case SIEGE -> {
                pair(world,5,370+rng.nextInt(20),220,Faction.NEUTRAL,9+rng.nextInt(5),BaseRole.NURSERY);
                pair(world,7,385+rng.nextInt(20),495,Faction.NEUTRAL,16+rng.nextInt(5),BaseRole.FORTRESS);
            }
        }
        BaseRole central=control()?BaseRole.RELAY:layout()==Layout.SIEGE?BaseRole.FORTRESS:BaseRole.RELAY;
        add(world,targetId(),550,365+rng.nextInt(20),Faction.NEUTRAL,14+rng.nextInt(7),central);
        return world;
    }
    private static void pair(GameWorld w,int id,int x,int y,Faction owner,int n,BaseRole role){
        add(w,id,x,y,owner,n,role);
        add(w,id+1,1100-x,y,owner==Faction.PLAYER?Faction.ENEMY:owner,n,role);
    }
    private static void add(GameWorld world,int id,int x,int y,Faction owner,int n,BaseRole role){
        world.addBase(new Base(id,new Position(x,y),owner,n,Base.DEFAULT_PRODUCTION_RATE,role));
    }
    /** New original, asymmetric boss arena. No fixed sector map is changed. */
    private GameWorld apexWorld(EvolutionRules rules,BiomeRule biome,ExpeditionObjective objective){
        GameWorld world=new GameWorld(true,rules,biome);
        add(world,1,160,365,Faction.PLAYER,68,BaseRole.STANDARD);
        add(world,3,235,515,Faction.PLAYER,48,BaseRole.NURSERY);
        add(world,5,375,215,Faction.NEUTRAL,10,BaseRole.NURSERY);
        add(world,6,460,495,Faction.NEUTRAL,14,BaseRole.FORTRESS);
        add(world,7,650,215,Faction.ENEMY,20,BaseRole.RELAY);
        add(world,8,650,505,Faction.ENEMY,22,BaseRole.RELAY);
        add(world,2,935,525,Faction.ENEMY,25,BaseRole.STANDARD);
        world.addBase(new Base(ApexColony.CORE,new Position(895,355),Faction.ENEMY,44,.65,BaseRole.STANDARD));
        world.configureApex(objective.apexKind());
        return world;
    }
    public BattleSession newSession(Difficulty difficulty){return newSession(difficulty,EvolutionRules.NONE,0);}
    public BattleSession newSession(Difficulty difficulty,EvolutionRules rules,int evolutionStage){
        return newSession(difficulty,rules,evolutionStage,evolutionStage>0?3:0,false);
    }
    /** Elite foes act sooner and more frequently, with identical units and rules. */
    public BattleSession newSession(Difficulty difficulty,EvolutionRules rules,int stage,int total,boolean elite){
        return newSession(difficulty,rules,stage,total,elite,BiomeRule.NONE,ExpeditionObjective.legacy(this));
    }
    public BattleSession newSession(Difficulty difficulty,EvolutionRules rules,int stage,int total,boolean elite,BiomeRule biome,ExpeditionObjective objective){
        EnemyAi.Settings base=new EnemyAi.Settings(elite?50:80,elite?28:40,8,2,true).withStrategy();
        if(objective.apex()){
            if(stage!=5||total!=5||!layout().equals(Layout.SIEGE)||control())throw new IllegalArgumentException("Apex is a route finale");
            EnemyAi ai=new EnemyAi(difficulty.tune(base),Set.of(ApexColony.FEEDER_A,ApexColony.FEEDER_B,ApexColony.CORE));
            return new BattleSession(apexWorld(rules,biome,objective),ai,this,stage,total,objective);
        }
        EnemyAi ai=new EnemyAi(difficulty.tune(base),Set.copyOf(objective.targets(this)));
        return new BattleSession(newWorld(rules,biome),ai,this,stage,total,objective);
    }
    public int medals(BattleSession session){
        if(!equals(session.expedition())||session.getState()!=MatchState.VICTORY||session.evolutionStage()>0
            ||session.getWorld().biome()!=BiomeRule.NONE||session.objective()!=ExpeditionObjective.legacy(this))return 0;
        return VICTORY_MEDAL|(session.getTick()<=speedSeconds()*20L?SPEED_MEDAL:0)
            |(session.expeditionTrailMastered()?TRAIL_MEDAL:0);
    }
}
