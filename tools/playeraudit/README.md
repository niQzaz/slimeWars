# SlimeWars 0.25.5-dev · Проверка игрового опыта

Версия исходников 40837befd87791f7d31d448a81d17f94a8cf9fb1. Нужен JDK 17+ и Python 3. Из директории с пробами укажите путь к lib распакованного SlimeWars-Lab-0.25.5-Desktop либо к lwjgl3/build/install/lwjgl3/lib после ./gradlew -Pandroid=false :lwjgl3:installDist. XML берутся из двух прогонов CI, в архиве они уже разложены. Вне архива интерпретатор пропускает отсутствующие XML.

~~~sh
LIB=/absolute/path/to/lib
mkdir -p out
javac --release 17 -cp "$LIB/*" -d out *.java
for pair in PlayerAudit:player ShareProbe:shares TrailProbe:trails CalendarProbe:calendar GoalProbe:goals; do
  java -Xmx360m -ea -cp "out:$LIB/*" "${pair%:*}" > "${pair#*:}.csv" || exit 1
done
java -ea -cp "out:$LIB/*" LearnProbe > lesson.txt
python3 interpret.py > numbers.txt
~~~

- Время в тиках по 50 мс. Для основной матрицы numbers.txt после признака смены сторон и плана идут прогоны, победы, незавершённые и победы без ускоренных отправок. В конце для долей приведены победы из 96 при интервалах 30, 60 и 100 тиков соответственно.
- player.csv содержит также 62 запуска первого боя декабря с повторяющимися условиями. Их не следует прибавлять к секторам или календарю. Смена сторон — диагностическая замена владельцев, без отражения геометрии. В контрольной паре троп совпадение проверено по всем записанным полям кроме имени группы. При изменении ИИ стенд следует перепроверить.
- GoalProbe основан на ReplayChecks версии 0.25.5 с дополнительным замером до общего завершения. Нулевой тик обозначает несколько легальных вызовов подряд без затрат времени на ввод. Это не замер реакции человека.
- Для скриншотов см. .github/workflows/player-audit.yml и tools/FrontSmoke.java в ветке аудита. Логи journey показывают место остановки. Переходы journey проверяются принудительной сменой владельца баз. Часть снимков показывает искусственно подготовленные состояния.
- CI сборки и core https://github.com/niQzaz/slimeWars/actions/runs/52843723008
- CI экранов и game https://github.com/niQzaz/slimeWars/actions/runs/52897774084
- SHA-256 APK Lab 0.25.5-dev 04b54e50b8e07b32a7d1ed9c592dbf644f9f76adb0cce58cb330ca6d2e36b27b
