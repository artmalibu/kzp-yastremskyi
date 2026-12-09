package ua.lviv.iot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Документний CSV-парсер із підтримкою полів у подвійних лапках, ком та перенесень рядків.
 */
public final class CsvParser {

    private CsvParser() {
    }

    /**
     * Розбирає один CSV-рядок на список значень полів.
     *
     * @param line один CSV-рядок
     * @return незмінний список значень полів
     * @throws DataStorageException якщо рядок null, порожній або містить більше одного запису
     */
    public static List<String> parse(String line) throws DataStorageException {
        List<List<String>> records = parseDocument(line);
        if (records.size() != 1) {
            throw new DataStorageException(
                    String.format(Locale.ROOT, "Очікується рівно один CSV-рядок, отримано: %d", records.size()));
        }
        return records.get(0);
    }

    /**
     * Розбирає весь текст CSV-документа на список записів.
     *
     * @param text повний вміст CSV-файлу
     * @return незмінний список записів, де кожен запис є незмінним списком полів
     * @throws DataStorageException якщо порушено правила лапок у CSV
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        if (text.isEmpty()) {
            return List.of();
        }

        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean quoteClosed = false;

        for (int index = 0; index < text.length(); index++) {
            char symbol = text.charAt(index);
            if (symbol == '"' && !quoteClosed && !quoted && current.length() == 0) {
                quoted = true;
            } else if (symbol == '"' && quoted && index + 1 < text.length() && text.charAt(index + 1) == '"') {
                current.append('"');
                index++;
            } else if (symbol == '"' && quoted) {
                quoted = false;
                quoteClosed = true;
            } else if (symbol == ',' && !quoted) {
                fields.add(current.toString());
                current.setLength(0);
                quoteClosed = false;
            } else if ((symbol == '\r' || symbol == '\n') && !quoted) {
                fields.add(current.toString());
                records.add(List.copyOf(fields));
                fields = new ArrayList<>();
                current.setLength(0);
                quoteClosed = false;
                if (symbol == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
            } else {
                if (quoteClosed) {
                    throw new DataStorageException("Неприпустимий символ після закритих CSV-лапок");
                }
                current.append(symbol);
            }
        }

        if (quoted) {
            throw new DataStorageException("Незакриті подвійні лапки у CSV-документі");
        }
        if (!fields.isEmpty() || current.length() > 0) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }

        return List.copyOf(records);
    }
}
