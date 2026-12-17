package input;

import java.nio.file.Path;

public class UrlReaderTest {

    public static void main(String[] args) throws Exception {
        UrlReadResult result = UrlListReader.read(
                Path.of("urls.txt")
        );

        System.out.println("VALID URLS:");

        for (String url : result.validUrls()) {
            System.out.println(url);
        }

        System.out.println("\nINVALID LINES:");

        for (String line : result.invalidLines()) {
            System.out.println(line);
        }
    }
}