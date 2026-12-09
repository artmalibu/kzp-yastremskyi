package ua.lviv.iot;

/**
 * Повідомляє про помилку зберігання даних, формату CSV, файлової системи або рефлексії.
 */
public class DataStorageException extends Exception {

    /**
     * Створює виняток із описом помилки.
     *
     * @param message повідомлення про причину помилки
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із описом помилки та першопричиною.
     *
     * @param message повідомлення про причину помилки
     * @param cause   першопричина винятку
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}