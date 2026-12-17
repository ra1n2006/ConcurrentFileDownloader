
package report;

import model.DownloadInfo;
import model.DownloadStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

public class ReportBuilder {

    public static void build(
            Collection<DownloadInfo> downloads,
            long totalMs,
            List<String> invalidLines,
            Path outDir
    ) throws IOException {

        int completed = 0;
        int failed = 0;
        int cancelled = 0;

        StringBuilder report = new StringBuilder();

        report.append("===== ОТЧЁТ О ЗАГРУЗКАХ =====\n\n");

        for (DownloadInfo info : downloads) {
            DownloadStatus status = info.getStatus();

            switch (status) {
                case COMPLETED -> completed++;
                case FAILED -> failed++;
                case CANCELLED -> cancelled++;
                default -> {
                }
            }

            report.append("ID: ").append(info.getId()).append('\n');
            report.append("URL: ").append(info.getUrl()).append('\n');
            report.append("Статус: ").append(status).append('\n');
            report.append("Загружено: ")
                    .append(info.getDownloadedBytes()).append(" байт\n");
            report.append("Попыток: ").append(info.getAttempts()).append('\n');
            report.append("Время загрузки: ")
                    .append(info.getDurationMs()).append(" мс\n");

            if (info.getErrorMsg() != null) {
                report.append("Причина ошибки: ")
                        .append(info.getErrorMsg()).append('\n');
            }

            report.append("------------------------------\n");
        }

        report.append("\n===== ИТОГИ =====\n");
        report.append("Всего загрузок: ").append(downloads.size()).append('\n');
        report.append("Успешно: ").append(completed).append('\n');
        report.append("Ошибок: ").append(failed).append('\n');
        report.append("Отменено: ").append(cancelled).append('\n');
        report.append("Общее время: ").append(totalMs).append(" мс\n");

        if (!invalidLines.isEmpty()) {
            report.append("\n===== НЕКОРРЕКТНЫЕ СТРОКИ =====\n");

            for (String line : invalidLines) {
                report.append(line).append('\n');
            }
        }

        Files.createDirectories(outDir);

        Path reportPath = outDir.resolve("report.txt");
        Files.writeString(reportPath, report.toString());

        System.out.println(report);
        System.out.println("Отчёт сохранён: " + reportPath.toAbsolutePath());
    }
}
