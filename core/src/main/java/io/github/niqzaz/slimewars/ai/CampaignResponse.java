package io.github.niqzaz.slimewars.ai;

import io.github.niqzaz.slimewars.command.SendArmyCommand;
import io.github.niqzaz.slimewars.match.DispatchShare;
import io.github.niqzaz.slimewars.model.*;

/** Only campaign battles opt in. Forecast visible waves, never the next player order. */
final class CampaignResponse {
    private int remaining;
    private long next;
    private final boolean counter;
    CampaignResponse(int limit, boolean counter) { remaining=limit; this.counter=counter; }

    EnemyAi.Order choose(GameWorld world,long tick) {
        if (remaining==0 || tick<next || world.getArmies().isEmpty()) return null;
        EnemyAi.Order best=null;
        for (Base from:world.getBases()) {
            if (from.getOwner()!=Faction.ENEMY || from.getGarrison()<6 || from.isShielded()) continue;
            BattleForecast projected=new BattleForecast(world,from);
            var home=projected.baseline();
            if (!home.complete()) continue;
            boolean lost=home.owner()!=Faction.ENEMY;
            if (!lost && !counter) continue;
            for (Base target:world.getBases()) {
                if (target.getOwner()==Faction.ENEMY || target.isShielded() || !world.canMarch(from,target)) continue;
                boolean exposed=false;
                for (Army wave:world.getArmies()) {
                    if (wave.getOwner()==Faction.PLAYER && wave.getSourceBaseId()==target.getId()
                            && wave.getSourceRevision()==target.getOwnershipRevision()) {
                        exposed=true;
                        break;
                    }
                }
                if (!lost && !exposed) continue;
                var forecast=new BattleForecast(world,target);
                var before=forecast.baseline();
                if (!before.complete() || before.owner()==Faction.ENEMY) continue;
                double eta=world.distance(from,target)/world.getDispatchSpeed(Faction.ENEMY,from.getId(),target.getId(),SendArmyCommand.DEFAULT_ARMY_SPEED);
                for (var share:DispatchShare.values()) {
                    int units=share.unitsFrom(from.getGarrison());
                    if (units<4 || (!lost && (from.getGarrison()-units<6 || !projected.afterDeparture(units).holds(Faction.ENEMY)))) continue;
                    var arrival=forecast.withReinforcement(units,eta);
                    if (!arrival.complete() || arrival.owner()!=Faction.ENEMY || arrival.garrison()<3) continue;
                    double score=(lost?40:0)+(exposed?30:0)+Math.min(15,arrival.garrison())-eta*3;
                    if (best==null || score>best.score()) best=new EnemyAi.Order(from.getId(),target.getId(),units,score);
                    if (!lost) break;
                }
            }
        }
        if (best!=null) { remaining--; next=tick+160; }
        return best;
    }
}
