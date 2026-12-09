package ua.lviv.iot;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Плоский незмінний запис туристичного маршруту для CSV-експорту та імпорту (Варіант 26).
 */
public final class RouteRecord {

    @CsvColumn("назва")
    private final String name;

    @CsvColumn("вид")
    private final RouteKind kind;

    @CsvColumn("довжина")
    private final double lengthKm;

    @CsvColumn("набір висоти")
    private final int elevationMeters;

    @CsvColumn("складність")
    private final int difficulty;

    @CsvColumn("дні")
    private final int days;

    /**
     * Створює перевірений запис туристичного маршруту.
     *
     * @param name            назва маршруту
     * @param kind            вид маршруту ({@link RouteKind})
     * @param lengthKm        довжина в км (&gt; 0)
     * @param elevationMeters набір висоти в м (&gt;= 0)
     * @param difficulty      складність (1..5)
     * @param days            тривалість у днях (&gt; 0)
     */
    public RouteRecord(
            String name,
            RouteKind kind,
            double lengthKm,
            int elevationMeters,
            int difficulty,
            int days) {
        this.name = Objects.requireNonNull(name, "Назва маршруту не може бути null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Назва маршруту не може бути порожньою");
        }
        this.kind = Objects.requireNonNull(kind, "Вид маршруту не може бути null");
        if (lengthKm <= 0 || !Double.isFinite(lengthKm)) {
            throw new IllegalArgumentException("Довжина маршруту має бути додатним скінченним числом");
        }
        if (elevationMeters < 0) {
            throw new IllegalArgumentException("Набір висоти не може бути від'ємним");
        }
        if (difficulty < 1 || difficulty > 5) {
            throw new IllegalArgumentException("Складність маршруту має бути від 1 до 5");
        }
        if (days <= 0) {
            throw new IllegalArgumentException("Тривалість маршруту має бути додатним числом");
        }
        this.lengthKm = lengthKm;
        this.elevationMeters = elevationMeters;
        this.difficulty = difficulty;
        this.days = days;
    }

    /**
     * Створює запис {@link RouteRecord} із поліморфного об'єкта {@link Route}.
     *
     * @param route об'єкт предметної області
     * @return плоский запис для експорту
     */
    public static RouteRecord fromRoute(Route route) {
        Objects.requireNonNull(route, "Маршрут не може бути null");
        return new RouteRecord(
                route.getName(),
                route.getKind(),
                route.getLengthKm(),
                route.getElevationM(),
                route.getDifficulty(),
                route.getDays());
    }

    /**
     * Відновлює запис з одного CSV-рядка в алфавітному порядку імен полів:
     * {@code days, difficulty, elevationMeters, kind, lengthKm, name}.
     *
     * @param line CSV-рядок без переносу в кінці
     * @return відновлений об'єкт {@link RouteRecord}
     * @throws DataStorageException якщо формат рядка або значення полів некоректні
     */
    public static RouteRecord fromCsv(String line) throws DataStorageException {
        List<String> fields = CsvParser.parse(line);
        return fromFields(fields);
    }

    /**
     * Відновлює запис зі списку вже розібраних шести CSV-полів.
     *
     * @param fields список із 6 полів у порядку {@code days, difficulty, elevationMeters, kind, lengthKm, name}
     * @return відновлений об'єкт {@link RouteRecord}
     * @throws DataStorageException якщо кількість полів не дорівнює 6 або значення невалідні
     */
    public static RouteRecord fromFields(List<String> fields) throws DataStorageException {
        Objects.requireNonNull(fields, "Список полів не може бути null");
        if (fields.size() != 6) {
            throw new DataStorageException(
                    String.format(Locale.ROOT, "Очікується 6 CSV-полів, отримано: %d", fields.size()));
        }
        try {
            int parsedDays = Integer.parseInt(fields.get(0).trim());
            int parsedDifficulty = Integer.parseInt(fields.get(1).trim());
            int parsedElevation = Integer.parseInt(fields.get(2).trim());
            RouteKind parsedKind = RouteKind.valueOf(fields.get(3).trim().toUpperCase(Locale.ROOT));
            double parsedLength = Double.parseDouble(fields.get(4).trim());
            String parsedName = fields.get(5);
            return new RouteRecord(
                    parsedName,
                    parsedKind,
                    parsedLength,
                    parsedElevation,
                    parsedDifficulty,
                    parsedDays);
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("Некоректні дані рядка туристичного маршруту", exception);
        }
    }

    public String getName() {
        return name;
    }

    public RouteKind getKind() {
        return kind;
    }

    public double getLengthKm() {
        return lengthKm;
    }

    public int getElevationMeters() {
        return elevationMeters;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public int getDays() {
        return days;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RouteRecord record)) {
            return false;
        }
        return Double.compare(record.lengthKm, lengthKm) == 0
                && elevationMeters == record.elevationMeters
                && difficulty == record.difficulty
                && days == record.days
                && name.equals(record.name)
                && kind == record.kind;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, kind, lengthKm, elevationMeters, difficulty, days);
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "RouteRecord[name=%s, kind=%s, lengthKm=%.2f, elevationMeters=%d, difficulty=%d, days=%d]",
                name,
                kind,
                lengthKm,
                elevationMeters,
                difficulty,
                days);
    }
}