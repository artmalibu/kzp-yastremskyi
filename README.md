# Консольний застосунок обробки туристичних маршрутів (Варіант 26)

Консольний Java-застосунок (Java 21, Maven) для зчитування, валідації, обчислення підсумкових показників та декларативної потокової аналітики туристичних маршрутів із CSV-файлу.

## Архітектура та модель даних (версія 1.4.0)

- **`Route`** — запечатаний абстрактний базовий клас (`abstract sealed class Route permits HikingRoute, CyclingRoute`) зі спільними незмінними полями, телескопічною валідацією інваріантів, узгодженими `equals`/`hashCode` та поліморфним методом `calculateComplexityScore()`.
- **`HikingRoute` / `CyclingRoute`** — конкретні підтипи пішого та велосипедного маршрутів із власною логікою розрахунку складності.
- **`RouteKind`** — перелічуваний тип (`HIKING`, `CYCLING`) із локалізованими підписами та регістронезалежним розбором `fromString()`.
- **`RouteStreamQueries`** — набір чистих потокових запитів Stream API та `Optional`-пошуку:
  1. `filterByMaxDifficulty` — відбір маршрутів за порогом складності (`filter`);
  2. `mapToNames` — отримання списку назв маршрутів (`map`);
  3. `totalLengthByKind` — групування сумарної довжини за видом маршруту (`groupingBy` + `EnumMap` + `summingDouble`);
  4. `elevationStatistics` — зведена статистика набору висоти (`summarizingInt`);
  5. `topLongestRoutes` — вибір топ-$N$ маршрутів за спаданням довжини та зростанням назви (`Comparator.comparingDouble(...).reversed().thenComparing(...)` + `sorted` + `limit`);
  6. `findFirstByName` — безпечний пошук маршруту за назвою з поверненням `Optional<Route>`.
- **`RouteSummary`** — незмінний `record` підсумкових показників звіту, обчислюваний потоковими операціями (`mapToDouble`, `mapToInt`).
- **`RouteController` / `ArgsParser` / `FileReport` / `AppVersion`** — оркестрація зчитування CSV, CLI-аргументів, UTF-8 файлового вводу-виводу та автоматичного читання версії з `pom.xml`.

## Команди збірки та запуску

```powershell
# Запуск модульних тестів (JUnit 5)
.\mvnw.cmd test

# Повна перевірка зі статичним аналізом SpotBugs
.\mvnw.cmd verify

# Пакування виконуваного JAR
.\mvnw.cmd package

# Запуск програми
java -jar target/kzp-yastremskyi-1.4.0.jar --version
java -jar target/kzp-yastremskyi-1.4.0.jar