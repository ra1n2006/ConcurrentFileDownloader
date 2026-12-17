
package report;

import model.DownloadInfo;
import model.DownloadStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportBuilderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldCreateReportFile() throws IOException {
        DownloadInfo info = createDownload(1, DownloadStatus.COMPLETED);

        ReportBuilder.build(
                List.of(info),
                500,
                List.of(),
                tempDir
        );

        Path reportPath = tempDir.resolve("report.txt");

        assertTrue(Files.exists(reportPath));
        assertTrue(Files.readString(reportPath).contains("Успешно: 1"));
    }

    @Test
    void shouldCountAllDownloadStatuses() throws IOException {
        DownloadInfo completed = createDownload(1, DownloadStatus.COMPLETED);
        DownloadInfo failed = createDownload(2, DownloadStatus.FAILED);
        DownloadInfo cancelled = createDownload(3, DownloadStatus.CANCELLED);

        ReportBuilder.build(
                List.of(completed, failed, cancelled),
                1500,
                List.of(),
                tempDir
        );

        String report = Files.readString(tempDir.resolve("report.txt"));

        assertTrue(report.contains("Успешно: 1"));
        assertTrue(report.contains("Ошибок: 1"));
        assertTrue(report.contains("Отменено: 1"));
        assertTrue(report.contains("Всего загрузок: 3"));
    }

    @Test
    void shouldIncludeDownloadMetrics() throws IOException {
        DownloadInfo info = createDownload(1, DownloadStatus.COMPLETED);

        info.incrementAttempts();
        info.incrementAttempts();
        info.setStartedAt(1000);
        info.setFinishedAt(1500);

        ReportBuilder.build(
                List.of(info),
                500,
                List.of(),
                tempDir
        );

        String report = Files.readString(tempDir.resolve("report.txt"));

        assertTrue(report.contains("Попыток: 2"));
        assertTrue(report.contains("Время загрузки: 500 мс"));
    }

    @Test
    void shouldIncludeInvalidLines() throws IOException {
        DownloadInfo info = createDownload(1, DownloadStatus.COMPLETED);

        List<String> invalidLines = List.of(
                "Строка 4: ftp://example.com/file.txt",
                "Строка 5: not-a-url"
        );

        ReportBuilder.build(
                List.of(info),
                500,
                invalidLines,
                tempDir
        );

        String report = Files.readString(tempDir.resolve("report.txt"));

        assertTrue(report.contains("НЕКОРРЕКТНЫЕ СТРОКИ"));
        assertTrue(report.contains("Строка 4: ftp://example.com/file.txt"));
        assertTrue(report.contains("Строка 5: not-a-url"));
    }

    private DownloadInfo createDownload(int id, DownloadStatus finalStatus) {
        DownloadInfo info = new DownloadInfo(
                id,
                "https://example.com/file.txt",
                DownloadStatus.PENDING
        );

        info.transition(DownloadStatus.PENDING, DownloadStatus.RUNNING);
        info.transition(DownloadStatus.RUNNING, finalStatus);

        return info;
    }
}
