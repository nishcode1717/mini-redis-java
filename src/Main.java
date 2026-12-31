
import java.net.*;
import java.io.*;
import java.util.*;

public class Main {

    public static void main(String[] args) throws Exception {

        RedisCommands.loadData();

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
                String response;

                if (operation.equals("PING") && command.size() == 1) {
                    response = "+PONG\r\n";

                } else if (operation.equals("SET") &&
                    (command.size() == 3 || command.size() == 5)) {

                    String key = command.get(1);
                    String value = command.get(2);

                    if (command.size() == 5 &&
                        command.get(3).equalsIgnoreCase("EX")) {

                        try {
                            long seconds = Long.parseLong(command.get(4));

                            if (seconds <= 0) {
                                response = "-ERR invalid expiry time\r\n";
                            } else {
                                response = RedisCommands.setWithExpiry(
                                    key, value, seconds
                                );
                            }

                        } catch (NumberFormatException e) {
                            response = "-ERR invalid expiry time\r\n";
                        }

                    } else if (command.size() == 5) {
                        response = "-ERR invalid SET options\r\n";

                    } else {
                        response = RedisCommands.execute("SET", key, value);
                    }

                } else if (command.size() == 2 &&
                    (operation.equals("GET") ||
                     operation.equals("DEL") ||
                     operation.equals("EXISTS") ||
                     operation.equals("INCR"))) {

                    response = RedisCommands.execute(
                        operation, command.get(1), null
                    );

                } else {
                    response = "-ERR unknown or invalid command\r\n";
                }

                writer.print(response);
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
}
