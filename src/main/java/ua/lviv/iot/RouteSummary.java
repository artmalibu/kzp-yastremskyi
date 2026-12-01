package ua.lviv.iot;

import java.util.List;
import java.util.Objects;

/**
 * Record для збереження підсумкових показників обробки туристичних маршрутів.
 *
 * @param validCount      кількість коректних маршрутів
 * @param averageLengthKm середня довжина маршруту у км
 * @param maxElevationM   максимальний набір висоти у м
 * @param totalDays       сумарна тривалість у днях
 */
public record RouteSummary(int validCount, double averageLengthKm, int maxElevationM, int totalDays) {

    /**
     * Канонічний конструктор з валідацією показників.
     */
    public RouteSummary {
        if (validCount < 0 || averageLengthKm < 0 || maxElevationM < 0 || totalDays < 0
                || !Double.isFinite(averageLengthKm)) {
            throw new IllegalArgumentException("Показники звіту не можуть бути від'ємними або нескінченними");
        }
    }

    /**
     * Статична фабрика для потокового обчислення показників зі списку об'єктів Route.
     *
     * @param routes список коректних маршрутів
     * @return новий об'єкт RouteSummary
     */
    public static RouteSummary fromRoutes(List<? extends Route> routes) {
        Objects.requireNonNull(routes, "Список маршрутів не може бути null");
        List<Route> validRoutes = routes.stream()
                .filter(Objects::nonNull)
                .map(Route.class::cast)
                .toList();

        double averageLengthKm = validRoutes.stream()
                .mapToDouble(Route::getLengthKm)
                .average()
                .orElse(0.0);

        int maxElevationM = validRoutes.stream()
                .mapToInt(Route::getElevationM)
                .max()
                .orElse(0);

        int totalDays = validRoutes.stream()
                .mapToInt(Route::getDays)
                .sum();

        return new RouteSummary(validRoutes.size(), averageLengthKm, maxElevationM, totalDays);
    }
}