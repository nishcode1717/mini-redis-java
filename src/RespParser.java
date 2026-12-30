
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class RespParser {

    private static final int MAX_ARRAY_SIZE = 100;
    private static final int MAX_BULK_LENGTH = 1024 * 1024;
    private static final int MAX_LINE_LENGTH = 64;

    public static List<String> readCommand(InputStream in)
            throws IOException {

        int first = in.read();

        if (first == -1) {
            throw new EOFException("Client disconnected");
        }

        if (first != '*') {
            throw new IOException("Expected RESP array");
        }

        int count = parseNumber(readLine(in));

        if (count < 1 || count > MAX_ARRAY_SIZE) {
            throw new IOException("Invalid array size");
        }

        List<String> command = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            int type = in.read();

            if (type != '$') {
                throw new IOException("Expected bulk string");
            }

            int length = parseNumber(readLine(in));

            if (length < 0 || length > MAX_BULK_LENGTH) {
                throw new IOException("Invalid bulk string length");
            }

            byte[] data = in.readNBytes(length);

            if (data.length != length) {
                throw new EOFException("Incomplete bulk string");
            }

            if (in.read() != '\r' || in.read() != '\n') {
                throw new IOException("Invalid bulk string ending");
            }

            command.add(new String(data, StandardCharsets.UTF_8));
        }

        return command;
    }

    private static int parseNumber(String line) throws IOException {
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid RESP number");
        }
    }

    private static String readLine(InputStream in) throws IOException {

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int b;

        while ((b = in.read()) != -1 && b != '\r') {

            if (out.size() >= MAX_LINE_LENGTH) {
                throw new IOException("RESP line too long");
            }

            out.write(b);
        }

        if (b == -1 || in.read() != '\n') {
            throw new IOException("Invalid RESP line ending");
        }

        return out.toString(StandardCharsets.US_ASCII);
    }
}
