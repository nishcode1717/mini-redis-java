
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.*;

class RedisCommandsTest {

    @BeforeEach
    void clearDatabase() {
        synchronized (RedisCommands.lock) {
            RedisCommands.database.clear();
            RedisCommands.expiry.clear();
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
}
