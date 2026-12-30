
import java.net.*;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Main {

    static HashMap<String, String> database = new HashMap<>();
    static HashMap<String, Long> expiry = new HashMap<>();
    static final Object lock = new Object();

    public static void main(String[] args) throws Exception {

        loadData();

        ServerSocket server = new ServerSocket(6379);
        System.out.println("Redis server started!");

        while (true) {
            Socket client = server.accept();
            System.out.println("Client connected!");
            new Thread(() -> handleClient(client)).start();
        }
    }

    static void handleClient(Socket client) {
        try {
            PrintWriter writer =
                new PrintWriter(client.getOutputStream(), true);

            while (true) {
                List<String> command;

                try {
                    command = RespParser.readCommand(client.getInputStream());
                } catch (IOException e) {
                    break;
                }

                if (command.isEmpty()) break;

                String operation = command.get(0).toUpperCase();

                if (operation.equals("PING") && command.size() == 1) {
                    writer.print("+PONG\r\n");

                } else if (operation.equals("SET") &&
                        (command.size() == 3 || command.size() == 5)) {

                    String key = command.get(1);
                    String value = command.get(2);

                    try {
                        synchronized (lock) {
                            if (command.size() == 5) {
                                if (!command.get(3).equalsIgnoreCase("EX")) {
                                    writer.print("-ERR invalid SET options\r\n");
                                } else {
                                    long seconds = Long.parseLong(command.get(4));

                                    if (seconds <= 0) {
                                        writer.print("-ERR invalid expiry time\r\n");
                                    } else {
                                        database.put(key, value);
                                        expiry.put(key,
                                            System.currentTimeMillis() + seconds * 1000);
                                        saveData();
                                        writer.print("+OK\r\n");
                                    }
                                }
                            } else {
                                database.put(key, value);
                                expiry.remove(key);
                                saveData();
                                writer.print("+OK\r\n");
                            }
                        }
                    } catch (NumberFormatException e) {
                        writer.print("-ERR invalid expiry time\r\n");
                    }

                } else if (operation.equals("GET") && command.size() == 2) {
                    String value;

                    synchronized (lock) {
                        checkExpiry(command.get(1));
                        value = database.get(command.get(1));
                    }

                    if (value == null) {
                        writer.print("$-1\r\n");
                    } else {
                        int length = value.getBytes(StandardCharsets.UTF_8).length;
                        writer.print("$" + length + "\r\n" + value + "\r\n");
                    }

                } else if (operation.equals("DEL") && command.size() == 2) {
                    int removed;

                    synchronized (lock) {
                        removed = database.remove(command.get(1)) != null ? 1 : 0;
                        expiry.remove(command.get(1));
                        saveData();
                    }

                    writer.print(":" + removed + "\r\n");

                } else if (operation.equals("EXISTS") && command.size() == 2) {
                    int exists;

                    synchronized (lock) {
                        checkExpiry(command.get(1));
                        exists = database.containsKey(command.get(1)) ? 1 : 0;
                    }

                    writer.print(":" + exists + "\r\n");

                } else {
                    writer.print("-ERR unknown or invalid command\r\n");
                }

                writer.flush();
            }

        } catch (IOException e) {
            System.out.println("Client connection error!");
        } finally {
            try {
                client.close();
            } catch (IOException e) {
                System.out.println("Error closing client!");
            }
            System.out.println("Client disconnected!");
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
                System.out.println("Could not save expired key removal!");
            }
        }
    }

    static void saveData() throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter("data/redis-data.txt", StandardCharsets.UTF_8))) {

            for (String key : database.keySet()) {
                String encodedKey = Base64.getEncoder().encodeToString(
                    key.getBytes(StandardCharsets.UTF_8));

                String encodedValue = Base64.getEncoder().encodeToString(
                    database.get(key).getBytes(StandardCharsets.UTF_8));

                long expiryTime = expiry.getOrDefault(key, 0L);

                writer.write(encodedKey + "\t" + encodedValue + "\t" + expiryTime);
                writer.newLine();
            }
        }
    }

    static void loadData() throws IOException {
        File file = new File("data/redis-data.txt");

        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file, StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t", -1);

                if (parts.length == 3) {
                    String key = new String(
                        Base64.getDecoder().decode(parts[0]),
                        StandardCharsets.UTF_8);

                    String value = new String(
                        Base64.getDecoder().decode(parts[1]),
                        StandardCharsets.UTF_8);

                    long expiryTime = Long.parseLong(parts[2]);

                    if (expiryTime == 0 ||
                        System.currentTimeMillis() < expiryTime) {
                        database.put(key, value);

                        if (expiryTime != 0) {
                            expiry.put(key, expiryTime);
                        }
                    }
                }
            }
        }
    }
}
