
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RedisCommandsTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        synchronized (RedisCommands.lock) {
            RedisCommands.database.clear();
            RedisCommands.expiry.clear();

            RedisCommands.setStorageFile(
                tempDir.resolve("test-redis-data.txt")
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
    void shouldSetValue() {
        String result =
            RedisCommands.execute("SET", "name", "Alice");

        assertEquals("+OK\r\n", result);
        assertEquals("Alice", RedisCommands.database.get("name"));
    }

    @Test
    void shouldGetValue() {
        RedisCommands.execute("SET", "name", "Alice");

        assertEquals(
            "$5\r\nAlice\r\n",
            RedisCommands.execute("GET", "name", null)
        );
    }

    @Test
    void shouldReturnNullForMissingKey() {
        assertEquals(
            "$-1\r\n",
            RedisCommands.execute("GET", "unknown", null)
        );
    }

    @Test
    void shouldDeleteValue() {
        RedisCommands.execute("SET", "name", "Alice");

        assertEquals(
            ":1\r\n",
            RedisCommands.execute("DEL", "name", null)
        );

        assertFalse(RedisCommands.database.containsKey("name"));
    }

    @Test
    void shouldCheckIfKeyExists() {
        RedisCommands.execute("SET", "name", "Alice");

        assertEquals(
            ":1\r\n",
            RedisCommands.execute("EXISTS", "name", null)
        );
    }

    @Test
    void shouldExpireKeyAfterTTL() throws InterruptedException {
        RedisCommands.setWithExpiry("name", "Alice", 1);

        Thread.sleep(1500);

        assertEquals(
            "$-1\r\n",
            RedisCommands.execute("GET", "name", null)
        );
    }

    @Test
    void shouldReturnZeroWhenDeletingMissingKey() {
        assertEquals(
            ":0\r\n",
            RedisCommands.execute("DEL", "unknown", null)
        );
    }

    @Test
    void shouldReturnZeroWhenCheckingMissingKey() {
        assertEquals(
            ":0\r\n",
            RedisCommands.execute("EXISTS", "unknown", null)
        );
    }

    // INCR tests

    @Test
    void shouldIncrementValue() {
        RedisCommands.execute("SET", "counter", "5");

        assertEquals(
            ":6\r\n",
            RedisCommands.execute("INCR", "counter", null)
        );
    }

    @Test
    void shouldCreateKeyWithOneWhenMissing() {
        assertEquals(
            ":1\r\n",
            RedisCommands.execute("INCR", "counter", null)
        );

        assertEquals("1", RedisCommands.database.get("counter"));
    }

    @Test
    void shouldRejectNonIntegerValue() {
        RedisCommands.execute("SET", "name", "Alice");

        assertEquals(
            "-ERR value is not an integer\r\n",
            RedisCommands.execute("INCR", "name", null)
        );
    }

    @Test
    void shouldPreserveTTLWhenIncrementing() {
        RedisCommands.setWithExpiry("counter", "5", 60);

        long originalExpiry =
            RedisCommands.expiry.get("counter");

        RedisCommands.execute("INCR", "counter", null);

        assertEquals(
            originalExpiry,
            RedisCommands.expiry.get("counter")
        );
    }
}
