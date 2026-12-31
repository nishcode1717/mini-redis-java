
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        synchronized (RedisCommands.lock) {
            RedisCommands.database.clear();
            RedisCommands.expiry.clear();

            RedisCommands.setStorageFile(
                tempDir.resolve("concurrency-test-data.txt")
            );
        }
    }

    @AfterEach
    void tearDown() {
        synchronized (RedisCommands.lock) {
            RedisCommands.database.clear();
            RedisCommands.expiry.clear();

            RedisCommands.resetStorageFile();
        }
    }

    @Test
    void shouldHandleMultipleClients() throws Exception {

        int clientCount = 5;

        ExecutorService executor =
            Executors.newFixedThreadPool(clientCount);

        CountDownLatch ready =
            new CountDownLatch(clientCount);

        CountDownLatch start =
            new CountDownLatch(1);

        try {
            Future<Boolean>[] results = new Future[clientCount];

            for (int i = 0; i < clientCount; i++) {

                results[i] = executor.submit(() -> {

                    try (java.net.Socket socket =
                            new java.net.Socket("localhost", 6379)) {

                        ready.countDown();
                        start.await();

                        java.io.PrintWriter writer =
                            new java.io.PrintWriter(
                                socket.getOutputStream(), true
                            );

                        java.io.BufferedReader reader =
                            new java.io.BufferedReader(
                                new java.io.InputStreamReader(
                                    socket.getInputStream()
                                )
                            );

                        writer.print("*1\r\n$4\r\nPING\r\n");
                        writer.flush();

                        return "+PONG".equals(reader.readLine());

                    } catch (Exception e) {
                        return false;
                    }
                });
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            for (Future<Boolean> result : results) {
                assertTrue(result.get(5, TimeUnit.SECONDS));
            }

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void shouldHandleConcurrentDatabaseWrites()
            throws Exception {

        int threadCount = 10;

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        try {
            Future<?>[] tasks = new Future[threadCount];

            for (int i = 0; i < threadCount; i++) {

                final int id = i;

                tasks[i] = executor.submit(() -> {

                    RedisCommands.execute(
                        "SET",
                        "key" + id,
                        "value" + id
                    );
                });
            }

            for (Future<?> task : tasks) {
                task.get();
            }

            for (int i = 0; i < threadCount; i++) {

                assertEquals(
                    "value" + i,
                    RedisCommands.database.get("key" + i)
                );
            }

        } finally {
            executor.shutdownNow();
        }
    }
}
