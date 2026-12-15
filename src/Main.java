import cli.CommandLineInterface;
import manager.DownloadManager;
import model.DownloadInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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

        // TODO (Ч3): заменить на UrlListReader.read(...)
        List<String> urls = Files.readAllLines(Path.of(args[0])).stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !s.startsWith("#"))
                .toList();

        DownloadManager manager = new DownloadManager(outDir);
        Runtime.getRuntime().addShutdownHook(new Thread(manager::cancelAll));

        long startedAt = System.currentTimeMillis();
        manager.start(urls, n);

        Thread cli = new Thread(new CommandLineInterface(manager), "cli");
        cli.setDaemon(true); // не мешает JVM завершиться, пока cli ждёт stdin
        cli.start();

        // TODO (Ч3): ProgressPrinter.start(manager.getAll());
        manager.awaitAll();

        long totalMs = System.currentTimeMillis() - startedAt;
        // TODO (Ч3): ReportBuilder.build(manager.getAll(), totalMs);
        for (DownloadInfo i : manager.getAll()) {
            System.out.printf("%d  %-9s %s %s%n", i.getId(), i.getStatus(), i.getUrl(),
                    i.getErrorMsg() == null ? "" : i.getErrorMsg());
        }
        System.out.println("Всего: " + totalMs + " мс");
    }
}
