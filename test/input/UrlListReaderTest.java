
package input;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UrlListReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldReadValidHttpAndHttpsUrls() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file,
                "http://example.com\nhttps://google.com");

        UrlReadResult result = UrlListReader.read(file);

        assertEquals(2, result.validUrls().size());
        assertTrue(result.invalidLines().isEmpty());
    }

    @Test
    void shouldRejectUnsupportedProtocol() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, "ftp://example.com");

        UrlReadResult result = UrlListReader.read(file);

        assertTrue(result.validUrls().isEmpty());
        assertEquals(1, result.invalidLines().size());
    }

    @Test
    void shouldSkipEmptyLinesAndComments() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file,
                "# comment\n\nhttp://example.com\n   \n");

        UrlReadResult result = UrlListReader.read(file);

        assertEquals(1, result.validUrls().size());
        assertTrue(result.invalidLines().isEmpty());
    }

    @Test
    void shouldRejectInvalidUrl() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, "not-a-url");

        UrlReadResult result = UrlListReader.read(file);

        assertTrue(result.validUrls().isEmpty());
        assertEquals(1, result.invalidLines().size());
    }

    @Test
    void shouldPreserveOriginalLineNumbers() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file,
                "# comment\n\nnot-a-url");

        UrlReadResult result = UrlListReader.read(file);

        assertEquals(
                "Строка 3: not-a-url",
                result.invalidLines().get(0)
        );
    }

    @Test
    void shouldThrowExceptionWhenFileDoesNotExist() {
        Path file = tempDir.resolve("missing.txt");

        assertThrows(
                IOException.class,
                () -> UrlListReader.read(file)
        );
    }

    @Test
    void shouldRejectUrlWithoutHost() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, "http://");

        UrlReadResult result = UrlListReader.read(file);

        assertTrue(result.validUrls().isEmpty());
        assertEquals(1, result.invalidLines().size());
    }

    @Test
    void shouldRejectUrlWithSpaces() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, "http://example.com/path with spaces");

        UrlReadResult result = UrlListReader.read(file);

        assertTrue(result.validUrls().isEmpty());
        assertEquals(1, result.invalidLines().size());
    }

    @Test
    void shouldAcceptUppercaseProtocol() throws IOException {
        Path file = tempDir.resolve("urls.txt");

        Files.writeString(file, "HTTPS://example.com");

        UrlReadResult result = UrlListReader.read(file);

        assertEquals(1, result.validUrls().size());
        assertTrue(result.invalidLines().isEmpty());
    }
}
