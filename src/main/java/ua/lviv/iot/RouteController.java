package ua.lviv.iot;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Контролер для керування читанням, валідацією, звітуванням та потоковою аналітикою маршрутів.
 */
public final class RouteController {

    private final List<Route> routes = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    /**
     * Обробляє список рядків із CSV-файлу.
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
     * Формує текст підсумкового звіту (повна сумісність із ЛР № 1–3).
     *
     * @return текстовий звіт
     */
    public String buildReport() {
        RouteSummary summary = RouteSummary.fromRoutes(routes);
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
     * @param maxDifficulty  поріг складності для фільтрування
     * @param topLimit       кількість елементів у вибірці top-N
     * @param searchRouteName назва маршруту для Optional-пошуку
     * @return форматований звіт Stream API запитів
     */
    public String buildStreamAnalyticsReport(int maxDifficulty, int topLimit, String searchRouteName) {
        List<Route> filtered = RouteStreamQueries.filterByMaxDifficulty(routes, maxDifficulty);
        List<String> names = RouteStreamQueries.mapToNames(routes);
        Map<RouteKind, Double> lengthByKind = RouteStreamQueries.totalLengthByKind(routes);
        IntSummaryStatistics elevationStats = RouteStreamQueries.elevationStatistics(routes);
        List<Route> topRoutes = RouteStreamQueries.topLongestRoutes(routes, topLimit);
        Optional<Route> found = RouteStreamQueries.findFirstByName(routes, searchRouteName);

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

    public List<Route> getRoutes() {
        return new ArrayList<>(routes);
    }

    public List<String> getErrors() {
        return new ArrayList<>(errors);
    }
}