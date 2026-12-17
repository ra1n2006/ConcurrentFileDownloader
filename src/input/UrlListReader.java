package input;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class UrlListReader {

    public static UrlReadResult read(Path path) throws IOException {
        List<String> validUrls = new ArrayList<>();
        List<String> invalidLines = new ArrayList<>();

        List<String> lines = Files.readAllLines(path);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            // Пропускаем пустые строки и комментарии
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            if (isValidUrl(line)) {
                validUrls.add(line);
            } else {
                invalidLines.add("Строка " + (i + 1) + ": " + line);
            }
        }

        return new UrlReadResult(validUrls, invalidLines);
    }

    private static boolean isValidUrl(String url) {
        try {
            URI uri = new URI(url);

            String scheme = uri.getScheme();

            return uri.isAbsolute()
                    && uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme));

        } catch (Exception e) {
            return false;
        }
    }
}