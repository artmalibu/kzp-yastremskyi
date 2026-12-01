package ua.lviv.iot;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Pure Stream API queries and Optional-based search operations for a polymorphic
 * collection of {@link Route} instances (Variant 26).
 */
public final class RouteStreamQueries {

    private RouteStreamQueries() {
        // Utility class
    }

    /**
     * 1. Filter: selects routes whose difficulty does not exceed the given threshold.
     *
     * @param routes        source collection of routes
     * @param maxDifficulty maximum allowed difficulty level
     * @return immutable list of matching routes
     */
    public static List<Route> filterByMaxDifficulty(List<? extends Route> routes, int maxDifficulty) {
        Objects.requireNonNull(routes, "routes must not be null");
        return routes.stream()
                .filter(Objects::nonNull)
                .map(Route.class::cast)
                .filter(route -> route.getDifficulty() <= maxDifficulty)
                .toList();
    }

    /**
     * 2. Map: extracts route names in encounter order.
     *
     * @param routes source collection of routes
     * @return immutable list of route names
     */
    public static List<String> mapToNames(List<? extends Route> routes) {
        Objects.requireNonNull(routes, "routes must not be null");
        return routes.stream()
                .filter(Objects::nonNull)
                .map(Route::getName)
                .toList();
    }

    /**
     * 3. GroupingBy: calculates total route length in kilometers grouped by {@link RouteKind}.
     * Uses {@link EnumMap} to ensure deterministic enum key ordering.
     *
     * @param routes source collection of routes
     * @return ordered map of route kind to total length in km
     */
    public static Map<RouteKind, Double> totalLengthByKind(List<? extends Route> routes) {
        Objects.requireNonNull(routes, "routes must not be null");
        return routes.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        Route::getKind,
                        () -> new EnumMap<>(RouteKind.class),
                        Collectors.summingDouble(Route::getLengthKm)
                ));
    }

    /**
     * 4. SummarizingInt: computes summary statistics (count, sum, min, average, max)
     * for route elevation gain in meters.
     *
     * @param routes source collection of routes
     * @return {@link IntSummaryStatistics} for elevation gain
     */
    public static IntSummaryStatistics elevationStatistics(List<? extends Route> routes) {
        Objects.requireNonNull(routes, "routes must not be null");
        return routes.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.summarizingInt(Route::getElevationM));
    }

    /**
     * 5. Top-N: selects up to {@code limit} routes ordered by length descending,
     * and then by name ascending for deterministic tie-breaking.
     *
     * @param routes source collection of routes
     * @param limit  maximum number of elements to return (must be >= 0)
     * @return immutable list of top-N routes
     * @throws IllegalArgumentException if {@code limit < 0}
     */
    public static List<Route> topLongestRoutes(List<? extends Route> routes, int limit) {
        Objects.requireNonNull(routes, "routes must not be null");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative: " + limit);
        }
        if (limit == 0) {
            return List.of();
        }
        return routes.stream()
                .filter(Objects::nonNull)
                .map(Route.class::cast)
                .sorted(Comparator.comparingDouble(Route::getLengthKm)
                        .reversed()
                        .thenComparing(Route::getName))
                .limit(limit)
                .toList();
    }

    /**
     * 6. Optional search: finds the first route matching the given name (case-insensitive, trimmed).
     *
     * @param routes source collection of routes
     * @param name   target route name
     * @return {@link Optional} containing the first matching route, or {@link Optional#empty()}
     */
    public static Optional<Route> findFirstByName(List<? extends Route> routes, String name) {
        Objects.requireNonNull(routes, "routes must not be null");
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String normalizedTarget = name.trim();
        return routes.stream()
                .filter(Objects::nonNull)
                .map(Route.class::cast)
                .filter(route -> route.getName().trim().equalsIgnoreCase(normalizedTarget))
                .findFirst();
    }
}