package ua.lviv.iot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Контролер для керування читанням, валідацією, зберіганням у {@link Repository},
 * звітуванням, потоковою аналітикою та CSV-експортом маршрутів.
 */
public final class RouteController {

    private final Repository<Route> routes = new Repository<>();
    private final List<String> errors = new ArrayList<>();

    /**
     * Обробляє список рядків із CSV-файлу та зберігає коректні об'єкти у {@link Repository}.
     *
     * @param lines список рядків
     */
    public void processLines(List<String> lines) {
        routes.clear();
        errors.clear();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            try {
                Route route = Route.fromCsv(line);
                routes.add(route);
            } catch (IllegalArgumentException e) {
                errors.add(String.format(Locale.ROOT, "Рядок %d: %s", i + 1, e.getMessage()));
            }
        }
    }

    /**
     * Формує текст підсумкового звіту (повна сумісність із ЛР № 1–4).
     *
     * @return текстовий звіт
     */
    public String buildReport() {
        List<Route> allRoutes = routes.all();
        RouteSummary summary = RouteSummary.fromRoutes(allRoutes);
        StringBuilder sb = new StringBuilder();

        sb.append(String.format(Locale.ROOT, "=== ЗВІТ ОБРОБКИ ТУРИСТИЧНИХ МАРШРУТІВ ===%n"));
        sb.append(String.format(Locale.ROOT, "%-30s %d%n", "Коректних записів:", summary.validCount()));
        sb.append(String.format(Locale.ROOT, "%-30s %.2f км%n", "Середня довжина:", summary.averageLengthKm()));
        sb.append(String.format(Locale.ROOT, "%-30s %d м%n", "Максимальний набір висоти:", summary.maxElevationM()));
        sb.append(String.format(Locale.ROOT, "%-30s %d днів%n", "Сумарна тривалість:", summary.totalDays()));
        sb.append(String.format(Locale.ROOT, "%-30s %d%n", "Помилок у файлі:", errors.size()));

        if (!errors.isEmpty()) {
            sb.append(String.format(Locale.ROOT, "%nДеталі помилок:%n"));
            for (String err : errors) {
                sb.append(String.format(Locale.ROOT, "- %s%n", err));
            }
        }

        return sb.toString();
    }

    /**
     * Формує текстовий блок результатів потокової аналітики Stream API (ЛР № 4).
     *
     * @param maxDifficulty   поріг складності для фільтрування
     * @param topLimit        кількість елементів у вибірці top-N
     * @param searchRouteName назва маршруту для Optional-пошуку
     * @return форматований звіт Stream API запитів
     */
    public String buildStreamAnalyticsReport(int maxDifficulty, int topLimit, String searchRouteName) {
        List<Route> allRoutes = routes.all();
        List<Route> filtered = RouteStreamQueries.filterByMaxDifficulty(allRoutes, maxDifficulty);
        List<String> names = RouteStreamQueries.mapToNames(allRoutes);
        Map<RouteKind, Double> lengthByKind = RouteStreamQueries.totalLengthByKind(allRoutes);
        IntSummaryStatistics elevationStats = RouteStreamQueries.elevationStatistics(allRoutes);
        List<Route> topRoutes = RouteStreamQueries.topLongestRoutes(allRoutes, topLimit);
        Optional<Route> found = RouteStreamQueries.findFirstByName(allRoutes, searchRouteName);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "%n=== ПОТОКОВА АНАЛІТИКА STREAM API ===%n"));
        sb.append(String.format(Locale.ROOT, "Маршрути зі складністю <= %d: %d%n", maxDifficulty, filtered.size()));
        sb.append(String.format(Locale.ROOT, "Усі назви: %s%n", names));
        sb.append(String.format(Locale.ROOT, "Сумарна довжина за видами (км): %s%n", lengthByKind));

        if (elevationStats.getCount() == 0) {
            sb.append(String.format(Locale.ROOT, "Статистика набору висоти: порожній набір (count=0)%n"));
        } else {
            sb.append(String.format(Locale.ROOT,
                    "Статистика набору висоти (м): count=%d, sum=%d, min=%d, avg=%.2f, max=%d%n",
                    elevationStats.getCount(),
                    elevationStats.getSum(),
                    elevationStats.getMin(),
                    elevationStats.getAverage(),
                    elevationStats.getMax()));
        }

        sb.append(String.format(Locale.ROOT, "Топ-%d найдовших маршрутів: %s%n",
                topLimit, RouteStreamQueries.mapToNames(topRoutes)));
        sb.append(String.format(Locale.ROOT, "Пошук '%s': %s%n",
                searchRouteName,
                found.map(Route::toString).orElse("не знайдено")));

        return sb.toString();
    }

    /**
     * Експортує поточні записи зі сховища у UTF-8 CSV через {@link CsvExporter},
     * виконує зворотне читання (round-trip) та формує звітний блок ЛР № 5.
     *
     * @param exportPath шлях до вихідного CSV-файлу
     * @return форматований звіт про CSV-експорт та round-trip перевірку
     * @throws DataStorageException якщо експорт або відновлення завершилися помилкою
     */
    public String exportAndVerifyRoundTrip(Path exportPath) throws DataStorageException {
        List<RouteRecord> originalRecords = routes.all().stream()
                .map(RouteRecord::fromRoute)
                .toList();

        CsvExporter.write(exportPath, RouteRecord.class, originalRecords);

        String csvContent;
        try {
            csvContent = Files.readString(exportPath, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException(
                    String.format(Locale.ROOT, "Не вдалося прочитати CSV-файл: %s", exportPath),
                    exception);
        }

        List<List<String>> parsedRows = CsvParser.parseDocument(csvContent);
        List<RouteRecord> restoredRecords = new ArrayList<>();
        for (int i = 1; i < parsedRows.size(); i++) {
            restoredRecords.add(RouteRecord.fromFields(parsedRows.get(i)));
        }

        String header = parsedRows.isEmpty() ? "" : String.join(",", parsedRows.get(0));
        boolean roundTripOk = originalRecords.equals(restoredRecords);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "%n=== CSV-ЕКСПОРТ ТА ROUND-TRIP (ЛР № 5) ===%n"));
        sb.append(String.format(Locale.ROOT, "Файл експорту: %s%n", exportPath));
        sb.append(String.format(Locale.ROOT, "Записів у Repository<Route>: %d%n", originalRecords.size()));
        sb.append(String.format(Locale.ROOT, "CSV-рядків із заголовком: %d%n", parsedRows.size()));
        sb.append(String.format(Locale.ROOT, "Заголовок CSV: %s%n", header));
        sb.append(String.format(Locale.ROOT, "Відновлено об'єктів RouteRecord: %d%n", restoredRecords.size()));
        sb.append(String.format(Locale.ROOT, "Round-trip перевірка (equals): %s%n", roundTripOk));

        return sb.toString();
    }

    /**
     * Повертає незмінний знімок усіх збережених маршрутів зі сховища.
     *
     * @return список коректних маршрутів
     */
    public List<Route> getRoutes() {
        return routes.all();
    }

    /**
     * Повертає копію списку помилок розбору вхідного файлу.
     *
     * @return список повідомлень про помилки
     */
    public List<String> getErrors() {
        return new ArrayList<>(errors);
    }
}