package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.ai.Difficulty;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Hand-authored original maps. IDs are persistent; never reuse an old ID. */
public enum CampaignLevel {
    FIRST_CONTACT("first-contact", "First Contact", "TRAINING", "Capture, reinforce, then surf a trail.", null, 18, 32,
        List.of(p(1,270,375,70), n(2,535,375,7), e(3,835,375,12,0))),
    CROSSROADS("crossroads", "Crossroads", "EXPANSION", "Claim the center before your rival.", new EnemyAi.Settings(160,70,12,3), 35, 60,
        List.of(p(1,155,370,50), n(2,370,470,9), n(3,545,270,12), n(4,730,470,9), e(5,945,370,35,1))),
    SPLIT_STREAM("split-stream", "Split Stream", "TWO FRONTS", "Balance expansion on two fronts.", new EnemyAi.Settings(100,45,8,2), 45, 75,
        List.of(p(1,150,465,55), p(2,150,230,43), n(3,420,475,12), n(4,550,350,16),
            n(5,690,225,10), e(6,950,465,42,1), e(7,950,230,28,1))),
    BLOOM_BASIN("bloom-basin", "Bloom Basin", "LIVING TRAILS", "Link colonies and push through the basin.", new EnemyAi.Settings(60,30,6,2), 55, 90,
        List.of(p(1,150,375,73), p(2,310,195,52), n(3,280,510,9), n(4,550,500,18),
            n(5,550,350,22), n(6,550,195,14), n(7,820,510,9), e(8,950,375,48,1), e(9,790,195,34,1))),
    LANTERN_RIDGE("lantern-ridge", "Lantern Ridge", "RIDGE", "Capture the ridge before the rival links up.", new EnemyAi.Settings(55,26,6,2,true), 35, 65,
        List.of(p(1,150,350,85), p(2,340,505,60), n(3,340,195,12), n(4,550,350,18),
            n(5,750,505,13), n(6,750,195,14), e(7,950,350,48,1), e(8,950,515,26,1))),
    TWIN_DELTA("twin-delta", "Twin Delta", "TWO WINGS", "Win both wings and reinforce the center.", new EnemyAi.Settings(50,24,6,2,true), 24, 55,
        List.of(p(1,145,510,80), p(2,145,205,70), n(3,350,510,13), n(4,350,205,13),
            n(5,550,360,22), n(6,750,510,15), n(7,750,205,15), e(8,950,510,47,1), e(9,950,205,45,1))),
    SPORE_RING("spore-ring", "Spore Ring", "RING", "Expand around the ring; protect your rear.", new EnemyAi.Settings(45,22,5,2,true), 42, 75,
        List.of(p(1,150,360,100), p(2,340,515,65), p(3,340,205,54), n(4,550,515,18),
            n(5,550,205,18), n(6,550,360,26), n(7,760,515,16), n(8,760,205,16),
            e(9,950,360,57,1), e(10,950,515,38,1), e(11,950,205,38,1))),
    HEART_OF_GEL("heart-of-gel", "Heart of Gel", "FINALE", "Control the core and connect all fronts.", new EnemyAi.Settings(40,20,5,2,true), 55, 95,
        List.of(p(1,140,510,85), p(2,140,205,75), p(3,320,350,72), n(4,470,510,17),
            n(5,470,205,17), n(6,550,350,28), n(7,730,510,20), n(8,730,205,20),
            e(9,950,510,55,1), e(10,950,205,50,1), e(11,950,350,50,1))),
    ROOTWORKS("rootworks", "Rootworks", "NURSERY", "Capture nurseries to build a larger reserve.", new EnemyAi.Settings(100,35,7,2,true), 40, 75,
        List.of(p(1,145,365,78), p(2,315,515,45), role(n(3,350,335,8),BaseRole.NURSERY),
            role(n(4,600,490,11),BaseRole.NURSERY), n(5,590,220,12),
            e(6,925,365,46,1), e(7,875,515,28,1))),
    SHELL_PASS("shell-pass", "Shell Pass", "FORTRESS", "Gather a strong force to break the shield.", new EnemyAi.Settings(70,32,7,2,true), 50, 90,
        List.of(p(1,145,350,88), role(p(2,330,510,48),BaseRole.FORTRESS),
            role(n(3,380,220,11),BaseRole.NURSERY), role(n(4,550,365,18),BaseRole.FORTRESS),
            n(5,740,510,14), role(e(6,950,365,45,1),BaseRole.FORTRESS), e(7,850,205,36,1))),
    CURRENT_GATE("current-gate", "Current Gate", "RELAY", "Upgrade a relay route before the current fades.", new EnemyAi.Settings(90,28,6,2,true), 55, 95,
        List.of(role(p(1,155,350,82),BaseRole.RELAY), p(2,365,350,62),
            role(n(3,400,515,12),BaseRole.NURSERY), role(n(4,600,350,12),BaseRole.RELAY),
            n(5,620,205,12), e(6,950,510,48,1), role(e(7,950,230,38,1),BaseRole.RELAY))),
    MYCELIAL_SIEGE("mycelial-siege", "Mycelial Siege", "NETWORK", "Protect your junction and sever rival routes.", new EnemyAi.Settings(40,24,5,2,true), 65, 110,
        List.of(role(p(1,140,365,94),BaseRole.RELAY), role(p(2,330,515,64),BaseRole.NURSERY),
            role(p(3,330,220,60),BaseRole.FORTRESS), role(n(4,550,515,15),BaseRole.NURSERY),
            role(n(5,550,365,20),BaseRole.RELAY), role(n(6,550,220,16),BaseRole.FORTRESS),
            role(e(7,770,365,60,1),BaseRole.RELAY), role(e(8,950,515,59,1),BaseRole.NURSERY),
            e(9,950,220,54,1))),
    AMBER_BREACH("amber-breach", "Amber Breach", "GATE", "Supply the near post, then assault the facing tower.", new EnemyAi.Settings(115,38,8,2,true), 65, 110,
        List.of(role(p(1,155,225,65),BaseRole.NURSERY), p(2,215,483,52),
            role(p(3,405,350,24),BaseRole.RELAY), role(e(4,695,350,22,1),BaseRole.RELAY),
            e(5,945,225,32,1), role(e(6,885,483,28,1),BaseRole.NURSERY))),
    FLOODED_FLANK("flooded-flank", "Flooded Flank", "ASYMMETRY", "Expand from the nursery while defending the exposed outpost.", new EnemyAi.Settings(85,34,7,2,true), 70, 115,
        List.of(role(p(1,150,250,108),BaseRole.NURSERY), role(p(2,350,470,37),BaseRole.RELAY),
            role(n(3,340,230,10),BaseRole.NURSERY), n(4,550,240,15), role(n(5,550,480,18),BaseRole.FORTRESS),
            e(6,760,480,40,1), role(e(7,950,250,38,1),BaseRole.NURSERY), e(8,950,500,28,1))),
    BIFURCATED_FRONT("bifurcated-front", "Twin Gates", "TWO GATES", "Supply both crossings and exploit the weaker flank.", new EnemyAi.Settings(65,30,7,2,true), 85, 135,
        List.of(role(p(1,155,225,58),BaseRole.NURSERY), p(2,155,485,55),
            role(p(3,410,230,20),BaseRole.RELAY), p(4,410,475,28),
            role(e(5,690,230,18,1),BaseRole.RELAY), role(e(6,690,475,32,1),BaseRole.FORTRESS),
            e(7,945,225,32,1), role(e(8,945,485,40,1),BaseRole.NURSERY))),
    CITADEL_BREACH("citadel-breach", "Citadel Breach", "SIEGE", "Build reserves to break the fortified gate and capture the citadel.", new EnemyAi.Settings(50,26,6,2,true), 100, 160,
        List.of(role(p(1,145,225,108),BaseRole.NURSERY), p(2,145,485,86), role(n(3,345,205,12),BaseRole.NURSERY),
            role(p(4,410,380,35),BaseRole.RELAY), role(e(5,690,380,30,1),BaseRole.FORTRESS),
            e(6,850,205,30,1), role(e(7,950,380,42,1),BaseRole.RELAY), role(e(8,850,525,34,1),BaseRole.NURSERY)));

    public record Nest(int id, int x, int y, Faction owner, int garrison, double production, BaseRole role) {
        public Nest(int id,int x,int y,Faction owner,int garrison,double production) {
            this(id,x,y,owner,garrison,production,BaseRole.STANDARD);
        }
    }

    private final String id, title, difficulty, description;
    private final EnemyAi.Settings opponent;
    private final int goldSeconds,silverSeconds;
    private final List<Nest> nests;

    CampaignLevel(String id, String title, String difficulty, String description, EnemyAi.Settings opponent, int goldSeconds, int silverSeconds, List<Nest> nests) {
        this.id=id; this.title=title; this.difficulty=difficulty; this.description=description;
        this.opponent=opponent; this.goldSeconds=goldSeconds;this.silverSeconds=silverSeconds;this.nests=List.copyOf(nests);
    }
    public String id() { return id; }
    public String title() { return title; }
    public String difficulty() { return difficulty; }
    public String description() { return description; }
    public List<Nest> nests() { return nests; }
    public boolean hasSpecializations() { return ordinal()>=ROOTWORKS.ordinal(); }
    public boolean isFrontChapter() { return ordinal()>=AMBER_BREACH.ordinal(); }
    public Border border() {
        return switch(this) {
            case AMBER_BREACH -> new Border(550,List.of(new Border.Gate(3,4,350)));
            case BIFURCATED_FRONT -> new Border(550,List.of(new Border.Gate(3,5,230),new Border.Gate(4,6,475)));
            case CITADEL_BREACH -> new Border(550,List.of(new Border.Gate(4,5,380)));
            default -> Border.OPEN;
        };
    }
    public boolean isTutorial() { return this == FIRST_CONTACT; }
    public EnemyAi.Settings opponentSettings() { return opponent; }
    public CampaignLevel next() { return ordinal()+1 < values().length ? values()[ordinal()+1] : null; }

    /** Training is intentionally identical at every difficulty. */
    public Difficulty recordDifficulty(Difficulty difficulty) {
        java.util.Objects.requireNonNull(difficulty);
        return isTutorial()?Difficulty.NORMAL:difficulty;
    }
    public int goldSeconds() { return goldSeconds; }
    public int silverSeconds() { return silverSeconds; }
    public int stars(long ticks) {
        if(ticks<=0) return 0;
        return ticks<=goldSeconds()*20L?3:ticks<=silverSeconds()*20L?2:1;
    }
    public BattleSession newSession() { return newSession(Difficulty.NORMAL); }
    public BattleSession newSession(Difficulty difficulty) {
        java.util.Objects.requireNonNull(difficulty);
        GameWorld world=new GameWorld(true, io.github.niqzaz.slimewars.evolution.EvolutionRules.NONE, BiomeRule.NONE, border());
        // Campaign-only opening. Rematches keep their original map and records.
        for (Nest nest : nests) {
            BaseRole role=nest.role();
            int units=nest.garrison();
            if (nest.owner()==Faction.ENEMY) {
                switch (this) {
                    case LANTERN_RIDGE -> units+=20;
                    case TWIN_DELTA -> units+=16;
                    case SPORE_RING -> units+=24;
                    case HEART_OF_GEL -> units+=20;
                    case BLOOM_BASIN -> {
                        units+=4;
                        if(nest.id()==9) role=BaseRole.FORTRESS;
                    }
                    case ROOTWORKS -> units+=9;
                    case MYCELIAL_SIEGE -> {
                        if(nest.id()==8) role=BaseRole.FORTRESS;
                    }
                    default -> { }
                }
            }
            world.addBase(new Base(nest.id(),new Position(nest.x(),nest.y()),nest.owner(),units,nest.production(),role));
        }
        if (opponent==null) return new BattleSession(world,null);
        // Preserve introductory battles and the first nursery lesson.
        boolean middle = switch (this) {
            case LANTERN_RIDGE, TWIN_DELTA, SPORE_RING, HEART_OF_GEL -> true;
            default -> false;
        };
        var settings=middle || hasSpecializations() ? opponent.withStrategy() : opponent;
        // Keep a larger home guard on Normal in the highlands and network.
        // Hard can commit these units to earlier attacks. Gate supply stays unchanged.
        if (difficulty==Difficulty.NORMAL && !isFrontChapter() && (middle || hasSpecializations())
                && nests.stream().filter(n -> n.owner()==Faction.ENEMY).count()>=3) {
            settings=new EnemyAi.Settings(settings.initialDelayTicks(),settings.decisionIntervalTicks(),
                    settings.reserve()+4,settings.captureMargin(),settings.tactical(),settings.strategic());
        }
        var ai=middle || (hasSpecializations() && this!=ROOTWORKS)
                ? EnemyAi.campaign(settings,difficulty) : new EnemyAi(difficulty.tune(settings));
        return new BattleSession(world,ai);
    }
    private static Nest role(Nest n,BaseRole role) {
        return new Nest(n.id(),n.x(),n.y(),n.owner(),n.garrison(),n.production(),role);
    }
    private static Nest p(int id,int x,int y,int garrison) { return new Nest(id,x,y,Faction.PLAYER,garrison,1); }
    private static Nest n(int id,int x,int y,int garrison) { return new Nest(id,x,y,Faction.NEUTRAL,garrison,1); }
    private static Nest e(int id,int x,int y,int garrison,double production) { return new Nest(id,x,y,Faction.ENEMY,garrison,production); }
}
