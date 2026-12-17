
package progress;

import model.DownloadInfo;
import model.DownloadStatus;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProgressPrinterTest {

    @Test
    void shouldDisplayProgressPercentage() {
        DownloadInfo info = createDownload();

        info.setTotalBytes(1000);
        info.addDownloadedBytes(500);

        String output = captureOutput(
                new ProgressPrinter(List.of(info))
        );

        assertTrue(output.contains("50.0%"));
        assertTrue(output.contains("500 / 1000 байт"));
    }

    @Test
    void shouldDisplayDownloadedBytesWhenTotalUnknown() {
        DownloadInfo info = createDownload();

        info.addDownloadedBytes(500);

        String output = captureOutput(
                new ProgressPrinter(List.of(info))
        );

        assertTrue(output.contains("500 байт"));
        assertFalse(output.contains("%"));
    }

    @Test
    void shouldDisplayDownloadInformation() {
        DownloadInfo info = createDownload();

        String output = captureOutput(
                new ProgressPrinter(List.of(info))
        );

        assertTrue(output.contains("ID: 1"));
        assertTrue(output.contains("PENDING"));
        assertTrue(output.contains("https://example.com/file.txt"));
    }

    private DownloadInfo createDownload() {
        return new DownloadInfo(
                1,
                "https://example.com/file.txt",
                DownloadStatus.PENDING
        );
    }

    private String captureOutput(ProgressPrinter printer) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (PrintStream testOut = new PrintStream(output)) {
            System.setOut(testOut);

            // Прерываем поток сразу после первого вывода.
            Thread thread = new Thread(printer);
            thread.start();
            thread.interrupt();

            try {
                thread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Тестовый поток был прерван");
            }

            assertFalse(thread.isAlive(), "Поток должен завершиться");
        } finally {
            System.setOut(originalOut);
        }

        return output.toString();
    }
}
