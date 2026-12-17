package input;

import java.util.List;

public record UrlReadResult(
        List<String> validUrls,
        List<String> invalidLines
) {
}