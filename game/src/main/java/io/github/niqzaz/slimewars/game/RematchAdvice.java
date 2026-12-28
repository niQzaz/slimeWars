package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.match.MatchState;
import io.github.niqzaz.slimewars.model.Base;
import io.github.niqzaz.slimewars.model.Faction;

/** Read-only advice. Never issue an order or promise an outcome against incoming armies. */
public final class RematchAdvice {
    private RematchAdvice() {}

    public static Base target(BattleSession battle) {
        var rule = battle.rematch();
        if (rule == null || battle.getState() != MatchState.RUNNING || battle.getTick() < 720
                || rule.score(Faction.PLAYER) != 0 || rule.score(Faction.ENEMY) != 0) return null;
        if (rule.moving() && rule.untilSwitch() <= 100) return null;
        var world = battle.getWorld();
        Base target = world.getBase(rule.active());
        if (target.getOwner() != Faction.NEUTRAL || target.isShielded()) return null;
        for (var army : world.getArmies())
            if (army.getTargetBaseId() == target.getId()) return null;
        for (Base source : world.getBases())
            if (source.getOwner() == Faction.PLAYER && world.canMarch(source, target)) return target;
        return null;
    }

    static String hint(BattleSession battle, UiText ui, String fallback) {
        Base target = target(battle);
        if (target == null) return fallback;
        var rule = battle.rematch();
        long need = target.rawForDamage(1L + target.getGarrison());
        String now = ui == UiText.RU ? "На базу " + target.getId() + " нужно " + need + "+"
                : "Send " + need + "+ to base " + target.getId();
        if (!rule.moving()) return now + (ui == UiText.RU ? " · захвати её для отсчёта" : " to start the clock");
        int seconds = (rule.untilSwitch() + 19) / 20;
        return now + (ui == UiText.RU ? " · далее " + rule.next() + " через " + seconds + " с"
                : " · next " + rule.next() + " in " + seconds + " s");
    }
}
