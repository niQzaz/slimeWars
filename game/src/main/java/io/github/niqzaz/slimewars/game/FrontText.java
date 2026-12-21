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
            case WINGS -> ru ? "Стены / 2 узла" : "Walls / 2 relays";
            case NURSERY_PASS -> ru ? "Стены / разгром" : "Walls / conquest";
        };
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
            case WINGS -> ru ? "Займи оба узла одновременно. Путь идёт через просветы в стенах." : "Take both relays together. Armies must cross through the gaps.";
            case NURSERY_PASS -> ru ? "Врата удлиняют путь с флангов. Сравни маршруты до отправки." : "The gates slow flank attacks. Check the route before sending.";
        };
    }
}
