# Консольний застосунок обробки туристичних маршрутів (Варіант 26)

Консольний застосунок на Java 21 для зчитування, валідації, типобезпечного зберігання, потокової аналітики (Stream API) та універсального рефлексивного CSV-експорту / round-trip відновлення даних про туристичні маршрути.

## Структура проєкту (версія 1.5.0)

* **`Route` (`HikingRoute`, `CyclingRoute`), `RouteKind`** — незмінна поліморфна ієрархія (`sealed class`) з перевіркою інваріантів у конструкторі.
* **`Repository<T>`** — параметризоване сховище в пам'яті без raw types (`add`, незмінний знімок `all`, пошук `find(Predicate<? super T>)`).
* **`RouteRecord`** — плоский незмінний запис варіанта 26 для CSV-експорту й відновлення (`name`, `kind`, `lengthKm`, `elevationMeters`, `difficulty`, `days`) із анотаціями `@CsvColumn`.
* **`@CsvColumn`** — власна анотація (`@Retention(RUNTIME)`, `@Target(FIELD)`) із заголовком CSV-стовпця.
* **`CsvExporter`** — універсальний рефлексивний експортер довільного плоского класу з `@CsvColumn` у UTF-8 CSV із детермінованим порядком стовпців.
* **`CsvParser`** — документний CSV-парсер із машиною станів для полів із комами, подвійними лапками та перенесеннями рядків.
* **`DataStorageException`** — власний checked-виняток із збереженням ланцюга першопричин (`Throwable cause`).
* **`RouteStreamQueries` & `RouteSummary`** — декларативні запити Stream API та зведені показники.
* **`RouteController`, `FileReport`, `ArgsParser`, `AppVersion`, `Main`** — CLI-інтерфейс, керування обробкою, звітуванням та динамічне зчитування версії з `pom.xml`.

## Команди збірки та запуску

```powershell
# Тестування, статичний аналіз SpotBugs та пакування виконуваного JAR
.\mvnw.cmd clean verify package

# Запуск програми (звіт, Stream API аналітика та CSV-експорт у out/routes-export.csv)
java -jar target/kzp-yastremskyi-1.5.0.jar

# Перевірка версії з pom.xml
java -jar target/kzp-yastremskyi-1.5.0.jar --version