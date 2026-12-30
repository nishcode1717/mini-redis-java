
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

class RespParserTest {

    @Test
    void shouldParsePingCommand() throws Exception {
        String input = "*1\r\n$4\r\nPING\r\n";

        ByteArrayInputStream stream =
            new ByteArrayInputStream(
                input.getBytes(StandardCharsets.US_ASCII)
            );

        List<String> result = RespParser.readCommand(stream);

        assertEquals(List.of("PING"), result);
    }

    @Test
    void shouldRejectInvalidCommand() {
        String input = "INVALID\r\n";

        ByteArrayInputStream stream =
            new ByteArrayInputStream(
                input.getBytes(StandardCharsets.US_ASCII)
            );

        assertThrows(
            IOException.class,
            () -> RespParser.readCommand(stream)
        );
    }

    @Test
    void shouldParseSetCommand() throws Exception {
        String input = "*3\r\n$3\r\nSET\r\n$3\r\nkey\r\n$5\r\nhello\r\n";

        ByteArrayInputStream stream =
            new ByteArrayInputStream(
                input.getBytes(StandardCharsets.US_ASCII)
            );

        List<String> result = RespParser.readCommand(stream);

        assertEquals(List.of("SET", "key", "hello"), result);
    }

    @Test
    void shouldRejectInvalidArraySize() {
        String input = "*0\r\n";

        ByteArrayInputStream stream =
            new ByteArrayInputStream(
                input.getBytes(StandardCharsets.US_ASCII)
            );

        assertThrows(
            IOException.class,
            () -> RespParser.readCommand(stream)
        );
    }

    @Test
    void shouldRejectIncompleteBulkString() {
        String input = "*1\r\n$5\r\nhel";

        ByteArrayInputStream stream =
            new ByteArrayInputStream(
                input.getBytes(StandardCharsets.US_ASCII)
            );

        assertThrows(
            IOException.class,
            () -> RespParser.readCommand(stream)
        );
    }
}
