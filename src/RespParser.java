import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class RespParser {

    public static List<String> readCommand(InputStream in) throws IOException {

        int first = in.read();

        if (first != '*') {
            throw new IOException("Expected RESP array");
        }

        String countLine = readLine(in);
        int count = Integer.parseInt(countLine);

        List<String> command = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            int type = in.read();

            if (type != '$') {
                throw new IOException("Expected bulk string");
            }

            int length = Integer.parseInt(readLine(in));

            byte[] data = in.readNBytes(length);

            if (data.length != length ||
                in.read() != '\r' || in.read() != '\n') {
                throw new IOException("Invalid bulk string");
            }

            command.add(new String(data, StandardCharsets.UTF_8));
        }

        return command;
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int b;
        while ((b = in.read()) != -1 && b != '\r') {
            out.write(b);
        }

        if (b == -1 || in.read() != '\n') {
            throw new IOException("Invalid RESP line");
        }

        return out.toString(StandardCharsets.US_ASCII);
    }
}