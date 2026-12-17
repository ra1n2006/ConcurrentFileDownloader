import cli.CommandLineInterface;
import input.UrlListReader;
import input.UrlReadResult;
import manager.DownloadManager;

import java.nio.file.Path;
import java.util.List;

import progress.ProgressPrinter;
import report.ReportBuilder;

public class Main {
    private static final int MAX_THREADS = 32;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Использование: Main <urls.txt> <потоков> [папка]");
            return;
        }

        int n;
        try {
            n = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            System.out.println("Число потоков должно быть целым числом");
            return;
        }

        if (n < 1 || n > MAX_THREADS) {
            System.out.println("Число потоков: от 1 до " + MAX_THREADS);
            return;
        }

        Path outDir = Path.of(args.length > 2 ? args[2] : "downloads");

        UrlReadResult readResult = UrlListReader.read(Path.of(args[0]));
        List<String> urls = readResult.validUrls();
        List<String> invalidLines = readResult.invalidLines();

        DownloadManager manager = new DownloadManager(outDir);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            manager.cancelAll();
            try {
                manager.awaitAll();
            } catch (InterruptedException ignored) {
            }
        }));

        long startedAt = System.currentTimeMillis();
        manager.start(urls, n);

        Thread cli = new Thread(new CommandLineInterface(manager), "cli");
        cli.setDaemon(true);
        cli.start();

        ProgressPrinter progressPrinter = new ProgressPrinter(manager.getAll());
        Thread progressThread = new Thread(progressPrinter, "progress-printer");
        progressThread.start();

        manager.awaitAll();

        progressPrinter.stop();
        progressThread.interrupt();
        progressThread.join();

        long totalMs = System.currentTimeMillis() - startedAt;

        ReportBuilder.build(
                manager.getAll(),
                totalMs,
                invalidLines,
                outDir
        );
    }
}