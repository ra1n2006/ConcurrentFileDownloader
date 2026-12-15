package manager;

import model.DownloadInfo;
import model.DownloadStatus;
import thread.DownloadTask;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Пул потоков, запуск, отмена и ожидание завершения загрузок. */
public class DownloadManager {
    private final Map<Integer, DownloadInfo> infos = new ConcurrentSkipListMap<>();
    private final Map<Integer, Future<?>> futures = new ConcurrentSkipListMap<>();
    private final Path outDir;
    private ExecutorService pool;

    public DownloadManager(Path outDir) {
        this.outDir = outDir;
    }

    /** Создаёт пул из n потоков и отправляет в него задачу на каждый URL. */
    public synchronized void start(List<String> urls, int n) {
        if (n < 1) {
            throw new IllegalArgumentException("Число потоков должно быть >= 1");
        }
        if (pool != null) {
            throw new IllegalStateException("Менеджер уже запущен");
        }
        pool = Executors.newFixedThreadPool(n);
        int id = 1;
        for (String url : urls) {
            DownloadInfo info = new DownloadInfo(id, url, DownloadStatus.PENDING);
            infos.put(id, info);
            futures.put(id, pool.submit(new DownloadTask(info, outDir)));
            id++;
        }
    }

    /**
     * Запрашивает отмену. Возвращает false, если такой загрузки нет
     * или она уже завершена.
     */
    public boolean cancel(int id) {
        DownloadInfo info = infos.get(id);
        Future<?> future = futures.get(id);
        if (info == null || future == null || info.getStatus().finished()) {
            return false;
        }
        // задача ещё в очереди: call() не выполнится, статус ставим сами
        info.transition(DownloadStatus.PENDING, DownloadStatus.CANCELLED);
        // задача выполняется: interrupt, статус CANCELLED поставит сама задача
        future.cancel(true);
        return true;
    }

    public void cancelAll() {
        for (int id : infos.keySet()) {
            cancel(id);
        }
    }

    public Collection<DownloadInfo> getAll() {
        return infos.values();
    }

    public DownloadInfo get(int id) {
        return infos.get(id);
    }

    /** Блокируется, пока не завершатся все задачи. */
    public void awaitAll() throws InterruptedException {
        ExecutorService p;
        synchronized (this) {
            p = pool;
        }
        if (p == null) {
            return;
        }
        p.shutdown();
        while (!p.awaitTermination(1, TimeUnit.SECONDS)) {
            // ждём
        }
    }
}
