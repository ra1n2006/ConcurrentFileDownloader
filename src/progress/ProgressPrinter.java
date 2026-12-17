package progress;

import model.DownloadInfo;

import java.util.Collection;
import java.util.Locale;

public class ProgressPrinter implements Runnable {

    private final Collection<DownloadInfo> downloads;
    private volatile boolean running = true;

    public ProgressPrinter(Collection<DownloadInfo> downloads) {
        this.downloads = downloads;
    }

    @Override
    public void run() {
        while (running) {
            printProgress();

            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        printProgress();
    }

    public void stop() {
        running = false;
    }

    private void printProgress() {
        System.out.println("\n--- Прогресс загрузок ---");

        for (DownloadInfo info : downloads) {
            if (info.getStatus().finished()) {
                continue;
            }
            long downloaded = info.getDownloadedBytes();
            long total = info.getTotalBytes();

            String progress;

            if (total > 0) {
                double percent = downloaded * 100.0 / total;
                progress = String.format(Locale.ROOT, "%.1f%% (%d / %d байт)",
                        percent, downloaded, total);
            } else {
                progress = downloaded + " байт";
            }

            System.out.printf(
                    "ID: %d | %s | %s | %s%n",
                    info.getId(),
                    info.getStatus(),
                    info.getUrl(),
                    progress
            );
        }
    }
}