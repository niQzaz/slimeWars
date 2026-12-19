package io.github.niqzaz.slimewars.game;

import io.github.niqzaz.slimewars.ai.Difficulty;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import java.util.AbstractMap;

/** UI-only language catalog. Stable model IDs and saved data never depend on language. */
enum UiText {
    EN, RU;
    String t(String english){return this==EN?english:RUSSIAN.getOrDefault(english,english);}
    String difficulty(Difficulty difficulty){
        return t(switch(difficulty){case EASY->"Easy";case NORMAL->"Normal";case HARD->"Hard";});
    }
    String bases(int n){
        if(this==EN)return n+(n==1?" base":" bases");
        int last=n%10, lastTwo=n%100;
        return n+(lastTwo>=11&&lastTwo<=14?" баз":last==1?" база":last>=2&&last<=4?" базы":" баз");
    }
    static String stars(int stars){
        return switch(stars){case 0->"☆☆☆";case 1->"★☆☆";case 2->"★★☆";case 3->"★★★";default->throw new IllegalArgumentException("Invalid stars");};
    }
    @SafeVarargs private static Map<String,String> catalog(Map.Entry<String,String>... entries){
        Map<String,String> map=new HashMap<>();
        for(Map.Entry<String,String> entry:entries)
            if(map.put(entry.getKey(),entry.getValue())!=null)throw new IllegalArgumentException("Duplicate translation");
        return Collections.unmodifiableMap(map);
    }
    private static final Map<String,String> RUSSIAN=catalog(
        e("Expeditions","Экспедиции"),e("Sectors cleared","Секторов пройдено"),e("Medals","Медали"),
        e("Sector","Сектор"),e("Crossing","Переправа"),e("Twin fronts","Два фронта"),e("Shell siege","Осада панциря"),
        e("Total conquest","Полный захват"),e("Hold the relay","Удержание узла"),
        e("Hold the golden relay for 20 seconds.","Удерживай золотой узел 20 секунд."),
        e("Eliminate all enemy bases and armies.","Уничтожь все базы и армии врага."),
        e("Both sides can win by holding it.","Любая сторона может победить."),
        e("Win the battle","Победи в сражении"),e("Win within","Победи за"),e("sec","с"),
        e("Build a level II trail and win","Создай тропу II и победи"),
        e("Best time","Лучшее время"),e("Medals improve your record, not your army.","Медали не усиливают армию."),
        e("Trail medal ready: win to claim","Тропа II создана. Победи для медали."),
        e("Sector cleared","Сектор пройден"),e("Rival held the relay","Враг удержал узел"),e("Battle lost","Бой проигран"),
        e("Speed medal earned","Медаль скорости"),e("Trail medal earned","Медаль троп"),
        e("Capture. Connect. Conquer.","Захвати. Свяжи. Победи."),
        e("Offline colony strategy","Офлайн-стратегия колоний"),
        e("Start campaign","Начать кампанию"),e("Continue campaign","Продолжить кампанию"),e("Replay final mission","Повторить финал"),
        e("Choose level","Выбрать миссию"),e("Skirmish","Свободный бой"),e("Settings","Настройки"),
        e("CAMPAIGN COMPLETE","КАМПАНИЯ ПРОЙДЕНА"),e("NEXT MISSION","СЛЕДУЮЩАЯ МИССИЯ"),
        e("missions cleared","миссий пройдено"),e("Best times saved on this device","Рекорды сохранены на устройстве"),
        e("Campaign","Кампания"),e("Difficulty","Сложность"),e("Easy","Лёгкая"),e("Normal","Нормальная"),e("Hard","Сложная"),
        e("TRAINING","ОБУЧЕНИЕ"),e("EASY","ЛЁГКАЯ"),e("NORMAL","ОБЫЧНАЯ"),e("HARD","СЛОЖНАЯ"),
        e("EXPANSION","ЭКСПАНСИЯ"),e("TWO FRONTS","ДВА ФРОНТА"),e("LIVING TRAILS","ЖИВЫЕ ТРОПЫ"),
        e("RIDGE","ГРЕБЕНЬ"),e("TWO WINGS","ДВА ФЛАНГА"),e("RING","КОЛЬЦО"),e("FINALE","ФИНАЛ"),
        e("First Contact","Первый контакт"),e("Crossroads","Перекрёсток"),e("Split Stream","Два потока"),e("Bloom Basin","Цветущая чаша"),
        e("Lantern Ridge","Светящийся гребень"),e("Twin Delta","Двойная дельта"),e("Spore Ring","Кольцо спор"),e("Heart of Gel","Сердце желе"),
        e("Capture, reinforce, then surf a trail.","Захвати базу и используй тропу."),
        e("Claim the center before your rival.","Займи центр раньше соперника."),
        e("Balance expansion on two fronts.","Расширяйся на двух фронтах."),
        e("Link colonies and push through the basin.","Свяжи колонии и захвати чашу."),
        e("Capture the ridge before the rival links up.","Займи гребень раньше соперника."),
        e("Win both wings and reinforce the center.","Захвати фланги и укрепи центр."),
        e("Expand around the ring; protect your rear.","Расширяй кольцо и защищай тыл."),
        e("Control the core and connect all fronts.","Захвати ядро и объедини фронты."),
        e("NURSERY","ПИТОМНИК"),e("FORTRESS","КРЕПОСТЬ"),e("RELAY","РЕТРАНСЛЯТОР"),e("NETWORK","СЕТЬ"),
        e("Rootworks","Корневые сады"),e("Shell Pass","Панцирный перевал"),e("Current Gate","Врата течения"),e("Mycelial Siege","Осада мицелия"),
        e("Capture nurseries to build a larger reserve.","Захвати питомники и накопи резерв."),
        e("Gather a strong force to break the shield.","Собери крупный отряд для прорыва щита."),
        e("Upgrade a relay route before the current fades.","Усиль тропу ретранслятора до её исчезновения."),
        e("Protect your junction and sever rival routes.","Защити свою сеть и разорви тропы врага."),
        e("Grow your reserve","Накопи резерв"),e("Nurseries produce 35% more at the same level.","Питомники производят на 35% больше на том же уровне."),
        e("Break the shield","Пробей щит"),e("Fortresses absorb every third enemy slime. Send a larger force.","Крепость блокирует каждого третьего. Отправь крупный отряд."),
        e("Press the advantage","Развивай преимущество"),e("Reinforce your front, then finish the rival.","Укрепи фронт и победи соперника."),
        e("Recover a relay","Верни ретранслятор"),e("Capture a relay and connect it to a friendly base.","Захвати ретранслятор и свяжи его со своей базой."),
        e("Let the waves arrive","Дождись прибытия волн"),e("Create a relay route","Создай тропу"),e("Send at least 2 slimes from relay 1 to base 2.","Отправь 2+ слизней с ретранслятора 1 на базу 2."),
        e("Strengthen your route","Усиль тропу"),e("Send 6+ slimes again; let the wave finish before expiry.","Отправь 6+ слизней до истечения тропы и дождись прибытия."),
        e("Use your tier III route","Используй тропу III"),e("Relay routes last 16/20/24 s. Send reinforcements to the front.","Тропы ретранслятора живут 16/20/24с. Укрепи фронт."),
        e("Defend the junction","Защити узел"),e("Losing a hub destroys every trail attached to it.","Потеря узла разрушает все связанные тропы."),
        e("Sever the rival network","Разорви сеть врага"),e("Capture the connected hub to break its incoming and outgoing routes.","Захвати узел врага, чтобы разорвать его тропы."),
        e("Build a living network","Создай живую сеть"),e("Secure relays and link friendly bases; protect the junctions.","Захвати ретрансляторы, свяжи базы и защити узлы."),
        e("Best","Рекорд"),e("Win previous level","Пройди предыдущую"),e("Replay","Повтор"),e("Play","Играть"),e("Locked","Закрыто"),
        e("Back","Назад"),e("Previous","Пред."),e("Next","Далее"),
        e("Sound, motion and language","Звук, анимация и язык"),
        e("Music","Музыка"),e("Ambient Gel Garden soundtrack","Музыка Gel Garden"),
        e("Sound effects","Звуки"),e("Dispatch, impact, capture and victory cues","Отправка, атака, захват и победа"),
        e("Reduced motion","Меньше анимаций"),e("Less bounce and particles; instant share menu","Без подпрыгиваний и лишних частиц"),
        e("Language","Язык"),e("Interface language","Язык интерфейса"),e("ON","ВКЛ"),e("OFF","ВЫКЛ"),
        e("Newer save preserved. Progress is temporary.","Новый формат сохранён. Прогресс временный."),
        e("Invalid save. Fresh start; next win saves.","Ошибка сохранения. Начало заново."),
        e("Save unavailable. Progress is temporary.","Сохранение недоступно. Прогресс временный."),
        e("Could not save. Next victory retries.","Не удалось сохранить. Повтор при победе."),
        e("Settings could not be saved.","Не удалось сохранить настройки."),
        e("Settings unavailable. Defaults loaded.","Настройки недоступны. Выбраны стандартные."),
        e("Drag from a mint base to a target.","Проведи от зелёной базы к цели."),
        e("Source lost. Select another mint base.","База потеряна. Выбери другую."),
        e("Drag or tap a target to send.","Проведи или нажми на цель."),
        e("Army dispatched","Отряд отправлен"),e("Trail boost: army dispatched","Отряд ускорен по тропе"),
        e("Wait for production.","Дождись пополнения гарнизона."),e("Choose a mint base you own.","Выбери свою зелёную базу."),
        e("Match finished.","Бой завершён."),e("Match paused.","Бой на паузе."),
        e("1/3  Capture the free nest","1/3  Захвати свободную базу"),
        e("Watch your waves arrive.","Смотри, как прибывают отряды."),
        e("Drag mint 1 to grey 2. Tap-tap also works.","Проведи от базы 1 к базе 2 или нажми на обе."),
        e("2/3  Ride the living trail","2/3  Используй живую тропу"),
        e("Send 1 to 2 again while the trail is active.","Отправь отряд с 1 на 2 по активной тропе."),
        e("2/3  Create a living trail","2/3  Создай живую тропу"),
        e("Wait for the last wave to arrive.","Дождись последней волны."),
        e("Send 1 to 2 to renew the route.","Отправь отряд с 1 на 2, чтобы обновить тропу."),
        e("3/3  Defeat the rival","3/3  Победи соперника"),
        e("Choose a share in SEND; attack coral 3.","Выбери процент и атакуй красную базу 3."),
        e("SEND","ДОЛЯ"),e("TRAILS","ТРОПЫ"),e("CLASSIC","КЛАССИКА"),e("VS AI","ПРОТИВ ИИ"),
        e("YOU","ТЫ"),e("RIVAL","ВРАГ"),e("FREE","НЕЙТР."),e("TIME","ВРЕМЯ"),e("PAUSE","ПАУЗА"),
        e("Standard","Обычная"),e("Nursery","Питомник"),e("Fortress","Крепость"),e("Relay","Ретранслятор"),
        e("Standard production","Обычное производство"),e("+35% production","+35% производство"),
        e("Blocks every 3rd; -15% output","Блокирует каждого 3-го; -15% производство"),
        e("+4s outgoing trails","+4с исходящие тропы"),e("No trails in Classic","В классике троп нет"),
        e("Nursery +35% output / Fortress blocks every 3rd / Relay +4s trails","Питомник +35% / Крепость блокирует каждого 3-го / Ретранслятор +4с"),
        e("Nursery +35% output / Fortress blocks every 3rd / Relay idle","Питомник +35% / Крепость блокирует каждого 3-го / Ретранслятор без троп"),
        e("Base","База"),e("slimes","слизней"),e("Max level","Макс. уровень"),e("Next level: ","След. уровень: "),
        e("Release to send ","Отпустить: "),e("Send ","Отправить: "),e("TRAIL +25% SPEED","ТРОПА +25% СКОРОСТИ"),
        e("Choose how much to send","Выбери долю отправки"),
        e("Gel trail: send 6+ slimes again to upgrade","Тропа: отправь 6+ слизней для усиления"),
        e("Tap the send circle to change the share","Нажми на круг, чтобы изменить долю"),
        e("Paused","Пауза"),e("Victory","Победа"),e("Defeat","Поражение"),e("Draw","Ничья"),
        e("Campaign complete!","Кампания пройдена!"),e("Mission cleared.","Миссия пройдена."),e("3-star goal","Цель на 3 звезды"),e("No record","Нет рекорда"),
        e("Enemy forces eliminated","Враг повержен"),e("You lost your last base and army","Ты потерял все базы и отряды"),
        e("Both factions eliminated","Обе стороны уничтожены"),e("Resume","Продолжить"),e("Restart","Заново"),
        e("Restart: Classic","Бой: классика"),e("Restart: Trails","Бой: тропы"),e("Home","Меню"),
        e("Level select","Выбрать миссию"),e("Next level","Далее"),e("Retry","Повторить"),e("Levels","Миссии"),
        e("Replay mission","Повторить миссию"),e("Time","Время"),
        e("Beta tools","Бета-инструменты"),e("Progress and diagnostics","Прогресс и диагностика"),
        e("Copy the code to a safe place before reinstalling.","Перед переустановкой сохрани код вне игры."),
        e("Import adds progress and keeps the best records.","Импорт добавит прогресс и сохранит лучшие рекорды."),
        e("Copy save code","Копировать код"),e("Import from clipboard","Импорт из буфера"),
        e("Frame diagnostics","Диагностика кадров"),e("Show FPS / p95 frame time in battle","FPS и p95 времени кадра в бою"),
        e("Save unavailable for transfer.","Сохранение недоступно для переноса."),
        e("Code copied. Save it outside the game.","Код скопирован. Сохрани его вне игры."),
        e("Clipboard unavailable.","Буфер обмена недоступен."),
        e("Progress merged and saved.","Прогресс объединён и сохранён."),
        e("No new records to import.","Новых рекордов для импорта нет."),
        e("Invalid or incomplete save code.","Повреждённый или неполный код."),
        e("This code needs a newer game version.","Код требует более новой версии игры."),
        e("Import could not be saved. Try again.","Не удалось сохранить импорт. Повтори попытку."),
        e("Graphics quality","Качество графики"),e("Low","Низкое"),e("Medium","Среднее"),e("High","Высокое"),
        e("Glowing forest","Светящийся лес"),e("Crystal caverns","Кристальные пещеры"),
        e("Mushroom valley","Грибная долина"),e("Flooded ruins","Затопленные руины"),
        e("Frozen lands","Ледяные земли"),e("Volcanic wastes","Вулканические земли"),
        e("Luminous swamp","Светящееся болото"),e("Colony heart","Сердце колонии")
    );
    private static Map.Entry<String,String> e(String en,String ru){return new AbstractMap.SimpleImmutableEntry<>(en,ru);}
}
