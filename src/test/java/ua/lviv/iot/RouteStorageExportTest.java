package ua.lviv.iot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Модульні тести для {@link Repository}, {@link CsvColumn}, {@link CsvExporter},
 * {@link CsvParser}, {@link RouteRecord} та {@link DataStorageException} (Варіант 26).
 */
class RouteStorageExportTest {

    @TempDir
    Path tempDir;

    /**
     * Сторонній плоский клас для перевірки універсальності {@link CsvExporter}.
     */
    private static final class SampleNote {

        @CsvColumn("Нотатка")
        private final String text;

        @CsvColumn("Код")
        private final int code;

        private SampleNote(String text, int code) {
            this.text = text;
            this.code = code;
        }
    }

    /**
     * Допоміжний клас без анотованих полів для перевірки помилки рефлексії.
     */
    private static final class PlainWithoutAnnotations {

        @SuppressWarnings("unused")
        private final String raw = "test";
    }

    @Test
    void repositoryStoresItemsReturnsImmutableSnapshotAndFindsByPredicate() {
        Repository<Route> repository = new Repository<>();
        Route hiking = new HikingRoute("Чорногірський хребет", 55.5, 2050, 4, 3);
        Route cycling = new CyclingRoute("Велокарпати", 74.0, 1100, 3, 2);

        repository.add(hiking);
        repository.add(cycling);

        List<Route> snapshot = repository.all();
        assertEquals(2, snapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(hiking));

        List<Route> found = repository.find(route -> route.getKind() == RouteKind.CYCLING);
        assertEquals(1, found.size());
        assertEquals("Велокарпати", found.get(0).getName());

        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }

    @Test
    void csvColumnAnnotationHasRuntimeRetention() {
        Retention retention = CsvColumn.class.getAnnotation(Retention.class);
        assertNotNull(retention);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
    }

    @Test
    void exporterWorksWithArbitraryAnnotatedClassAndDeterministicOrder() throws Exception {
        Path csvPath = tempDir.resolve("sample-notes.csv");
        List<SampleNote> notes = List.of(new SampleNote("Перевірка, що працює", 101));

        CsvExporter.write(csvPath, SampleNote.class, notes);

        String content = Files.readString(csvPath, StandardCharsets.UTF_8);
        List<List<String>> rows = CsvParser.parseDocument(content);
        assertEquals(2, rows.size());
        assertEquals(List.of("Код", "Нотатка"), rows.get(0));
        assertEquals(List.of("101", "Перевірка, що працює"), rows.get(1));
    }

    @Test
    void roundTripPreservesFiveRoutesWithCommasQuotesAndMultiline() throws Exception {
        List<RouteRecord> original = List.of(
                new RouteRecord("Чорногірський хребет", RouteKind.HIKING, 55.5, 2050, 4, 3),
                new RouteRecord("Мармароси, Гуцульські Альпи", RouteKind.HIKING, 42.0, 1600, 3, 2),
                new RouteRecord("Стежка \"Олекса Довбуш\"", RouteKind.HIKING, 18.2, 950, 2, 1),
                new RouteRecord("Велотур Карпати\nДругий день", RouteKind.CYCLING, 84.5, 1350, 4, 2),
                new RouteRecord("Боржава класична", RouteKind.HIKING, 31.0, 1280, 3, 2));

        Path csvPath = tempDir.resolve("routes-roundtrip.csv");
        CsvExporter.write(csvPath, RouteRecord.class, original);

        String csvText = Files.readString(csvPath, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("\"Мармароси, Гуцульські Альпи\""));
        assertTrue(csvText.contains("\"Стежка \"\"Олекса Довбуш\"\"\""));
        assertTrue(csvText.contains("\"Велотур Карпати\nДругий день\""));

        List<List<String>> rows = CsvParser.parseDocument(csvText);
        assertEquals(6, rows.size());
        assertEquals(
                List.of("дні", "складність", "набір висоти", "вид", "довжина", "назва"),
                rows.get(0));

        List<RouteRecord> restored = rows.stream()
                .skip(1)
                .map(fields -> {
                    try {
                        return RouteRecord.fromFields(fields);
                    } catch (DataStorageException exception) {
                        throw new IllegalStateException(exception);
                    }
                })
                .toList();

        assertEquals(original, restored);
        for (int i = 0; i < original.size(); i++) {
            assertEquals(original.get(i).getName(), restored.get(i).getName());
        }
    }

    @Test
    void emptyExportWritesOnlyHeaderAndRestoresEmptyList() throws Exception {
        Path csvPath = tempDir.resolve("empty-routes.csv");
        CsvExporter.write(csvPath, RouteRecord.class, List.of());

        String csvText = Files.readString(csvPath, StandardCharsets.UTF_8);
        List<List<String>> rows = CsvParser.parseDocument(csvText);

        assertEquals(1, rows.size());
        assertEquals(
                List.of("дні", "складність", "набір висоти", "вид", "довжина", "назва"),
                rows.get(0));
    }

    @Test
    void throwsDataStorageExceptionWhenClassHasNoCsvColumns() {
        Path csvPath = tempDir.resolve("no-annotations.csv");
        DataStorageException exception = assertThrows(
                DataStorageException.class,
                () -> CsvExporter.write(csvPath, PlainWithoutAnnotations.class, List.of()));
        assertTrue(exception.getMessage().contains("@CsvColumn"));
    }

    @Test
    void throwsDataStorageExceptionForInvalidFieldsCount() {
        DataStorageException exception = assertThrows(
                DataStorageException.class,
                () -> RouteRecord.fromCsv("3,4,2050,HIKING,55.5"));
        assertTrue(exception.getMessage().contains("Очікується 6 CSV-полів"));
    }

    @Test
    void wrapsNumberFormatExceptionAsCause() {
        DataStorageException exception = assertThrows(
                DataStorageException.class,
                () -> RouteRecord.fromCsv("не_число,4,2050,HIKING,55.5,Чорногора"));
        assertTrue(exception.getCause() instanceof NumberFormatException);
    }

    @Test
    void wrapsInvalidEnumAsCause() {
        DataStorageException exception = assertThrows(
                DataStorageException.class,
                () -> RouteRecord.fromCsv("3,4,2050,SWIMMING,55.5,Чорногора"));
        assertTrue(exception.getCause() instanceof IllegalArgumentException);
    }

    @Test
    void throwsDataStorageExceptionForUnclosedQuotes() {
        assertThrows(
                DataStorageException.class,
                () -> CsvParser.parseDocument("дні,складність,набір висоти,вид,довжина,назва\n3,4,2050,HIKING,55.5,\"Незакрита назва"));
    }

    @Test
    void wrapsIoExceptionAsCauseWhenTargetPathIsDirectory() throws Exception {
        Path directoryInsteadOfFile = tempDir.resolve("dir-target");
        Files.createDirectories(directoryInsteadOfFile);

        DataStorageException exception = assertThrows(
                DataStorageException.class,
                () -> CsvExporter.write(directoryInsteadOfFile, RouteRecord.class, List.of()));
        assertTrue(exception.getCause() instanceof IOException);
    }
}