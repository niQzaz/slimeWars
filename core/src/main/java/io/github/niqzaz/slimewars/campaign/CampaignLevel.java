package io.github.niqzaz.slimewars.campaign;

import io.github.niqzaz.slimewars.ai.EnemyAi;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.*;
import java.util.List;

/** Hand-authored original maps. IDs are persistent; never reuse an old ID. */
public enum CampaignLevel {
    FIRST_CONTACT("first-contact", "First Contact", "TRAINING", "Capture, reinforce, then surf a trail.", null,
        List.of(p(1,270,375,70), n(2,535,375,7), e(3,835,375,12,0))),
    CROSSROADS("crossroads", "Crossroads", "EASY", "Claim the center before your rival.", new EnemyAi.Settings(160,70,12,3),
        List.of(p(1,155,370,50), n(2,370,470,9), n(3,545,270,12), n(4,730,470,9), e(5,945,370,35,1))),
    SPLIT_STREAM("split-stream", "Split Stream", "NORMAL", "Balance expansion on two fronts.", new EnemyAi.Settings(100,45,8,2),
        List.of(p(1,150,465,55), p(2,150,230,43), n(3,420,475,12), n(4,550,350,16),
            n(5,690,225,10), e(6,950,465,42,1), e(7,950,230,28,1))),
    BLOOM_BASIN("bloom-basin", "Bloom Basin", "HARD", "Link colonies and push through the basin.", new EnemyAi.Settings(60,30,6,2),
        List.of(p(1,150,375,73), p(2,310,195,52), n(3,280,510,9), n(4,550,500,18),
            n(5,550,350,22), n(6,550,195,14), n(7,820,510,9), e(8,950,375,48,1), e(9,790,195,34,1)));

    public record Nest(int id, int x, int y, Faction owner, int garrison, double production) {}

    private final String id, title, difficulty, description;
    private final EnemyAi.Settings opponent;
    private final List<Nest> nests;

    CampaignLevel(String id, String title, String difficulty, String description, EnemyAi.Settings opponent, List<Nest> nests) {
        this.id=id; this.title=title; this.difficulty=difficulty; this.description=description;
        this.opponent=opponent; this.nests=List.copyOf(nests);
    }
    public String id() { return id; }
    public String title() { return title; }
    public String difficulty() { return difficulty; }
    public String description() { return description; }
    public List<Nest> nests() { return nests; }
    public boolean isTutorial() { return this == FIRST_CONTACT; }
    public EnemyAi.Settings opponentSettings() { return opponent; }
    public CampaignLevel next() { return ordinal()+1 < values().length ? values()[ordinal()+1] : null; }

    public BattleSession newSession() {
        GameWorld world=new GameWorld(true);
        for (Nest nest : nests) world.addBase(new Base(nest.id(), new Position(nest.x(),nest.y()),
            nest.owner(),nest.garrison(),nest.production()));
        return new BattleSession(world,opponent==null?null:new EnemyAi(opponent));
    }
    private static Nest p(int id,int x,int y,int garrison) { return new Nest(id,x,y,Faction.PLAYER,garrison,1); }
    private static Nest n(int id,int x,int y,int garrison) { return new Nest(id,x,y,Faction.NEUTRAL,garrison,1); }
    private static Nest e(int id,int x,int y,int garrison,double production) { return new Nest(id,x,y,Faction.ENEMY,garrison,production); }
}
