package ua.lviv.iot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Модульні тести JUnit 5 для перевірки Stream API запитів, Optional-пошуку,
 * крайових випадків та еквівалентності цикловій реалізації (Варіант 26, ЛР № 4).
 */
class RouteStreamQueriesTest {

    // Набір із 7 поліморфних маршрутів:
    // - запис на межі фільтра (difficulty = 3)
    // - однакова довжина 42.0 км ("Мармароси" та "Боржава") для перевірки tie-breaker за назвою
    // - дубльована назва "Синевир" (спочатку HikingRoute, потім CyclingRoute) для перевірки findFirst
    // - 7 елементів для перевірки усікання top-5
    private final List<Route> sampleRoutes = List.of(
            new HikingRoute("Чорногірський хребет", 55.5, 2050, 4, 3, true),
            new HikingRoute("Мармароси", 42.0, 1600, 3, 2, false),
            new CyclingRoute("Боржава", 42.0, 1300, 4, 2, false),
            new CyclingRoute("Сколівські Бескиди", 48.5, 650, 2, 1, true),
            new HikingRoute("Синевир", 18.0, 500, 2, 1, false),
            new CyclingRoute("Синевир", 24.0, 420, 1, 1, true),
            new HikingRoute("Свидовець", 31.0, 1150, 3, 2, false)
    );

    @Test
    void shouldFilterRoutesByMaxDifficultyIncludingBoundary() {
        List<Route> easyAndMedium = RouteStreamQueries.filterByMaxDifficulty(sampleRoutes, 3);

        assertEquals(5, easyAndMedium.size());
        assertEquals(
                List.of("Мармароси", "Сколівські Бескиди", "Синевир", "Синевир", "Свидовець"),
                RouteStreamQueries.mapToNames(easyAndMedium)
        );
    }

    @Test
    void shouldMapRoutesToNamesInEncounterOrder() {
        List<String> names = RouteStreamQueries.mapToNames(sampleRoutes);

        assertEquals(7, names.size());
        assertEquals("Чорногірський хребет", names.get(0));
        assertEquals("Свидовець", names.get(6));
    }

    @Test
    void shouldGroupTotalLengthByRouteKind() {
        Map<RouteKind, Double> lengthByKind = RouteStreamQueries.totalLengthByKind(sampleRoutes);

        // HIKING: 55.5 + 42.0 + 18.0 + 31.0 = 146.5
        // CYCLING: 42.0 + 48.5 + 24.0 = 114.5
        assertEquals(2, lengthByKind.size());
        assertEquals(146.5, lengthByKind.get(RouteKind.HIKING), 0.001);
        assertEquals(114.5, lengthByKind.get(RouteKind.CYCLING), 0.001);
    }

    @Test
    void shouldComputeElevationSummaryStatistics() {
        IntSummaryStatistics stats = RouteStreamQueries.elevationStatistics(sampleRoutes);

        // 2050 + 1600 + 1300 + 650 + 500 + 420 + 1150 = 7670
        assertEquals(7, stats.getCount());
        assertEquals(7670L, stats.getSum());
        assertEquals(420, stats.getMin());
        assertEquals(2050, stats.getMax());
        assertEquals(7670.0 / 7.0, stats.getAverage(), 0.001);
    }

    @Test
    void shouldSelectTopLongestRoutesWithSecondaryNameTieBreakerAndHandleEdgeLimits() {
        // Top-5: 55.5 -> 48.5 -> 42.0 ("Боржава") -> 42.0 ("Мармароси") -> 31.0
        List<Route> top5 = RouteStreamQueries.topLongestRoutes(sampleRoutes, 5);
        assertEquals(
                List.of("Чорногірський хребет", "Сколівські Бескиди", "Боржава", "Мармароси", "Свидовець"),
                RouteStreamQueries.mapToNames(top5)
        );

        // limit = 0 -> порожній список
        assertTrue(RouteStreamQueries.topLongestRoutes(sampleRoutes, 0).isEmpty());

        // limit > size -> усі 7 елементів
        assertEquals(7, RouteStreamQueries.topLongestRoutes(sampleRoutes, 20).size());

        // limit < 0 -> IllegalArgumentException
        assertThrows(IllegalArgumentException.class,
                () -> RouteStreamQueries.topLongestRoutes(sampleRoutes, -1));
    }

    @Test
    void shouldFindFirstMatchingRouteOrReturnEmptyOptional() {
        Optional<Route> firstSynevyr = RouteStreamQueries.findFirstByName(sampleRoutes, "  синевир ");
        assertTrue(firstSynevyr.isPresent());
        assertInstanceOf(HikingRoute.class, firstSynevyr.get());
        assertEquals(18.0, firstSynevyr.get().getLengthKm(), 0.001);

        Optional<Route> missing = RouteStreamQueries.findFirstByName(sampleRoutes, "Неіснуючий маршрут");
        assertTrue(missing.isEmpty());
    }

    @Test
    void shouldMatchLegacyLoopCalculationsAndNotMutateSourceList() {
        List<Route> snapshotBefore = List.copyOf(sampleRoutes);

        // Цикловий підрахунок для порівняння еквівалентності
        double loopTotalLength = 0.0;
        int loopMaxElevation = 0;
        int loopTotalDays = 0;
        for (Route r : sampleRoutes) {
            loopTotalLength += r.getLengthKm();
            if (r.getElevationM() > loopMaxElevation) {
                loopMaxElevation = r.getElevationM();
            }
            loopTotalDays += r.getDays();
        }
        double loopAvgLength = loopTotalLength / sampleRoutes.size();

        RouteSummary streamSummary = RouteSummary.fromRoutes(sampleRoutes);
        assertEquals(sampleRoutes.size(), streamSummary.validCount());
        assertEquals(loopAvgLength, streamSummary.averageLengthKm(), 0.001);
        assertEquals(loopMaxElevation, streamSummary.maxElevationM());
        assertEquals(loopTotalDays, streamSummary.totalDays());

        // Виклик усіх запитів не змінює вихідну колекцію
        RouteStreamQueries.filterByMaxDifficulty(sampleRoutes, 3);
        RouteStreamQueries.mapToNames(sampleRoutes);
        RouteStreamQueries.totalLengthByKind(sampleRoutes);
        RouteStreamQueries.elevationStatistics(sampleRoutes);
        RouteStreamQueries.topLongestRoutes(sampleRoutes, 5);
        RouteStreamQueries.findFirstByName(sampleRoutes, "Мармароси");

        assertEquals(snapshotBefore, sampleRoutes);
    }

    @Test
    void shouldHandleEmptyInputSafely() {
        List<Route> empty = List.of();

        assertTrue(RouteStreamQueries.filterByMaxDifficulty(empty, 5).isEmpty());
        assertTrue(RouteStreamQueries.mapToNames(empty).isEmpty());
        assertTrue(RouteStreamQueries.totalLengthByKind(empty).isEmpty());

        IntSummaryStatistics emptyStats = RouteStreamQueries.elevationStatistics(empty);
        assertEquals(0L, emptyStats.getCount());
        assertEquals(0L, emptyStats.getSum());
        assertEquals(0.0, emptyStats.getAverage(), 0.001);

        assertTrue(RouteStreamQueries.topLongestRoutes(empty, 5).isEmpty());
        assertFalse(RouteStreamQueries.findFirstByName(empty, "Будь-який").isPresent());
    }
}