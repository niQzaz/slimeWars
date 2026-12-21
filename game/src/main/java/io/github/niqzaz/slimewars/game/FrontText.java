package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.match.FrontMap;
import io.github.niqzaz.slimewars.match.BattleSession;
import io.github.niqzaz.slimewars.model.Faction;

final class FrontText {
    private FrontText() {}
    static String name(FrontMap map,UiText ui) {
        boolean ru = ui == UiText.RU;
        return switch (map) {
            case LAST_WAVE -> ru ? "Последняя волна" : "Last wave";
            case CENTER -> ru ? "Спорный центр" : "Contested center";
            case WINGS -> ru ? "Два крыла" : "Split wings";
            case NURSERY_PASS -> ru ? "Янтарные врата" : "Amber gates";
        };
    }
    static String task(FrontMap map,UiText ui) {
        boolean ru = ui == UiText.RU;
        return switch (map) {
            case LAST_WAVE -> ru ? "Защита / 20 с" : "Defend / 20 s";
            case CENTER -> ru ? "Захват / 20 с" : "Hold / 20 s";
            case WINGS -> ru ? "Двое ворот / 10 с" : "Two gates / 10 s";
            case NURSERY_PASS -> ru ? "Одни ворота" : "One gate";
        };
    }
    static String gateRule(BattleSession s, UiText ui) {
        boolean ru = ui == UiText.RU;
        return s.front()==FrontMap.WINGS
            ? (ru ? "Сверху связаны башни 7 и 6, снизу 5 и 8." : "Only 7 and 6 can cross above, 5 and 8 below.")
            : (ru ? "Ворота связывают только башни 5 и 6. Сначала пополни свою." : "Only towers 5 and 6 can cross. Reinforce yours first.");
    }
    static String hint(BattleSession s,UiText ui) {
        boolean ru = ui == UiText.RU;
        if (s.front()==FrontMap.LAST_WAVE && s.getWorld().getBase(8).getOwner()!=Faction.PLAYER)
            return ru ? "Верни узел до конца отсчёта противника." : "Retake the relay before your rival finishes the hold.";
        return switch (s.front()) {
            case LAST_WAVE -> !s.getWorld().isLivingTrailsEnabled()
                ? (ru ? "Тропы отключены. Сравни время подхода с обеих сторон." : "Trails off. Compare arrival times from both bases.")
                : (ru ? "Подкрепи узел заранее. Следующий отряд по тропе придёт быстрее." : "Reinforce early. The next march along the trail is faster.");
            case CENTER -> ru ? "Оставь резерв на случай второй атаки." : "Keep a reserve for the second attack.";
            case WINGS -> switch(s.expeditionHolder()) {
                case PLAYER -> ru ? "Оба узла твои. Успей подкрепить их до контратаки." : "Both relays secured. Send help before the counterattack.";
                case ENEMY -> ru ? "Верни любой узел, чтобы прервать отсчёт врага." : "Take either relay to stop the enemy timer.";
                default -> gateRule(s,ui);
            };
            case NURSERY_PASS -> {
                if (s.getWorld().getBase(5).getOwner()!=Faction.PLAYER)
                    yield ru ? "Верни башню 5, чтобы открыть путь через ворота." : "Retake tower 5 to reopen the gate.";
                if (s.getWorld().getBase(6).getOwner()==Faction.PLAYER)
                    yield ru ? "Ворота твои. Атакуй тыл противника из башни 6." : "Gate secured. Strike the enemy rear from tower 6.";
                for (var army:s.getWorld().getArmies()) {
                    if (army.getOwner()!=Faction.PLAYER) continue;
                    if (army.getTargetBaseId()==6)
                        yield ru ? "Штурм начался. Оставь резерв для второй атаки." : "Assault underway. Keep a reserve for a second attack.";
                    if (army.getTargetBaseId()==5)
                        yield ru ? "Дождись подкрепления. Затем проведи отряд из 5 в 6." : "Wait for reinforcements, then send troops from 5 to 6.";
                }
                yield ru ? "Пополни башню 5 из тыла и отправь из неё отряд к башне 6." : "Reinforce tower 5 from the rear. Then attack 6 from 5.";
            }
        };
    }
}
