
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Base64;

public class RedisCommands {

    static HashMap<String, String> database = new HashMap<>();
    static HashMap<String, Long> expiry = new HashMap<>();

    static final Object lock = new Object();

    static Path storageFile =
            Paths.get("data", "redis-data.txt");

    static void setStorageFile(Path path) {
        storageFile = path;
    }

    static void resetStorageFile() {
        storageFile = Paths.get("data", "redis-data.txt");
    }

    public static String execute(
            String operation, String key, String value) {

        synchronized (lock) {

            if (operation.equals("SET")) {
                database.put(key, value);
                expiry.remove(key);
                return saveAndRespond();
            }

            // INCR command
            if (operation.equals("INCR")) {

                checkExpiry(key);

                String currentValue = database.get(key);

                long number = 0;

                if (currentValue != null) {
                    try {
                        number = Long.parseLong(currentValue);
                    } catch (NumberFormatException e) {
                        return "-ERR value is not an integer\r\n";
                    }
                }

                if (number == Long.MAX_VALUE) {
                    return "-ERR increment would overflow\r\n";
                }

                number++;

                database.put(key, String.valueOf(number));

                String response = saveAndRespond();

                if (response.startsWith("-ERR")) {
                    return response;
                }

                return ":" + number + "\r\n";
            }

            if (operation.equals("GET")) {
                checkExpiry(key);

                String result = database.get(key);

                if (result == null) {
                    return "$-1\r\n";
                }

                int length =
                        result.getBytes(StandardCharsets.UTF_8).length;

                return "$" + length + "\r\n" + result + "\r\n";
            }

            if (operation.equals("DEL")) {
                int removed =
                        database.remove(key) != null ? 1 : 0;

                expiry.remove(key);

                String response = saveAndRespond();

                if (response.startsWith("-ERR")) {
                    return response;
                }

                return ":" + removed + "\r\n";
            }

            if (operation.equals("EXISTS")) {
                checkExpiry(key);

                return database.containsKey(key)
                        ? ":1\r\n"
                        : ":0\r\n";
            }
        }

        return "-ERR unknown command\r\n";
    }

    public static String setWithExpiry(
            String key, String value, long seconds) {

        synchronized (lock) {

            database.put(key, value);

            expiry.put(
                    key,
                    System.currentTimeMillis() + seconds * 1000
            );

            return saveAndRespond();
        }
    }

    static String saveAndRespond() {
        try {
            saveData();
            return "+OK\r\n";
        } catch (IOException e) {
            return "-ERR could not save data\r\n";
        }
    }

    static void checkExpiry(String key) {

        if (expiry.containsKey(key) &&
                System.currentTimeMillis() >= expiry.get(key)) {

            database.remove(key);
            expiry.remove(key);

            try {
                saveData();
            } catch (IOException e) {
                System.out.println(
                        "Could not save expired key removal!"
                );
            }
        }
    }

    // Atomic file persistence
    static void saveData() throws IOException {

        Path absolutePath = storageFile.toAbsolutePath();
        Path parent = absolutePath.getParent();

        Files.createDirectories(parent);

        Path tempFile = Files.createTempFile(
                parent,
                "redis-data-",
                ".tmp"
        );

        try {

            try (BufferedWriter writer = Files.newBufferedWriter(
                    tempFile,
                    StandardCharsets.UTF_8)) {

                for (String key : database.keySet()) {

                    String encodedKey =
                            Base64.getEncoder().encodeToString(
                                    key.getBytes(StandardCharsets.UTF_8)
                            );

                    String encodedValue =
                            Base64.getEncoder().encodeToString(
                                    database.get(key).getBytes(StandardCharsets.UTF_8)
                            );

                    long expiryTime =
                            expiry.getOrDefault(key, 0L);

                    writer.write(
                            encodedKey + "\t" +
                            encodedValue + "\t" +
                            expiryTime
                    );

                    writer.newLine();
                }
            }

            try {
                Files.move(
                        tempFile,
                        absolutePath,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                );

            } catch (AtomicMoveNotSupportedException e) {

                Files.move(
                        tempFile,
                        absolutePath,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    public static void loadData() throws IOException {

        if (!Files.exists(storageFile)) {
            return;
        }

        synchronized (lock) {

            try (BufferedReader reader = Files.newBufferedReader(
                    storageFile,
                    StandardCharsets.UTF_8)) {

                String line;

                while ((line = reader.readLine()) != null) {

                    String[] parts = line.split("\t", -1);

                    if (parts.length != 3) {
                        continue;
                    }

                    try {
                        String key =
                                new String(
                                        Base64.getDecoder().decode(parts[0]),
                                        StandardCharsets.UTF_8
                                );

                        String value =
                                new String(
                                        Base64.getDecoder().decode(parts[1]),
                                        StandardCharsets.UTF_8
                                );

                        long expiryTime =
                                Long.parseLong(parts[2]);

                        if (expiryTime == 0 ||
                                System.currentTimeMillis() < expiryTime) {

                            database.put(key, value);

                            if (expiryTime != 0) {
                                expiry.put(key, expiryTime);
                            }
                        }

                    } catch (IllegalArgumentException e) {
                        System.out.println(
                                "Skipping invalid saved record."
                        );
                    }
                }
            }
        }
    }
}
