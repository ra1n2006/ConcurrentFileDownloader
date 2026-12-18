package thread;

import exception.HttpStatusException;
import model.DownloadInfo;
import model.DownloadStatus;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class DownloadTask implements Callable<DownloadInfo> {

    private DownloadInfo info;
    private Path path;
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final int MAX_ATTEMPTS = 3;
    private static final ScheduledExecutorService WATCHDOG =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "watchdog");
                t.setDaemon(true);
                return t;
            });
    private static final int STALL_TICKS = 6;

    public DownloadTask(DownloadInfo info, Path path) {
        this.info = info;
        this.path = path;
    }

    @Override
    public DownloadInfo call() {
        if (!info.transition(DownloadStatus.PENDING, DownloadStatus.RUNNING)) {
            return info;
        }

        info.setStartedAt(System.currentTimeMillis());

        try {
            downloadWithRetry();
            info.transition(DownloadStatus.RUNNING, DownloadStatus.COMPLETED);
        } catch (InterruptedException e) {
            info.transition(DownloadStatus.RUNNING, DownloadStatus.CANCELLED);
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            info.setErrorMsg(e.getMessage());
            info.transition(DownloadStatus.RUNNING, DownloadStatus.FAILED);
        } catch (RuntimeException e) {
            info.setErrorMsg(e.toString());
            info.transition(DownloadStatus.RUNNING, DownloadStatus.FAILED);
        } finally {
            info.setFinishedAt(System.currentTimeMillis());
        }

        return info;
    }

    private String safeFileName() {
        String urlPath = URI.create(info.getUrl()).getPath();
        String name = (urlPath == null) ? "" : urlPath.substring(urlPath.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return info.getId() + "_" + (name.isEmpty() ? "download" : name);
    }

    private HttpResponse<InputStream> establishConnection() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(info.getUrl()))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

        HttpResponse<InputStream> response =
                HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());

        if (response.statusCode() == 200) {
            info.setTotalBytes(response.headers().firstValueAsLong("Content-Length").orElse(-1));
            return response;
        }

        response.body().close();
        throw new HttpStatusException(response.statusCode());
    }

    public void download() throws IOException, InterruptedException {
        Files.createDirectories(path);
        HttpResponse<InputStream> response = establishConnection();
        String name = safeFileName();
        Path target = path.resolve(name);
        Path tmp = path.resolve(name + ".part");

        try (InputStream inputStream = response.body();
             OutputStream outputStream = Files.newOutputStream(tmp)) {

            AtomicBoolean stalled = new AtomicBoolean();
            long[] seen = {-1};
            int[] idle = {0};
            ScheduledFuture<?> guard = WATCHDOG.scheduleWithFixedDelay(() -> {
                long now = info.getDownloadedBytes();
                if (now == seen[0]) {
                    idle[0]++;
                } else {
                    seen[0] = now;
                    idle[0] = 0;
                }
                if (idle[0] >= STALL_TICKS) {
                    stalled.set(true);
                    try {
                        inputStream.close();
                    } catch (IOException ignored) {
                    }
                }
            }, 5, 5, TimeUnit.SECONDS);

            try {
                byte[] chunks = new byte[16 * 1024];
                while (true) {
                    int bytesRead = inputStream.read(chunks);
                    if (bytesRead == -1) {
                        break;
                    }
                    if (Thread.currentThread().isInterrupted()) {
                        throw new InterruptedException();
                    }
                    outputStream.write(chunks, 0, bytesRead);
                    info.addDownloadedBytes(bytesRead);
                }
            } finally {
                guard.cancel(false);
            }

            if (stalled.get()) {
                throw new IOException("Сервер перестал отправлять данные");
            }

            long total = info.getTotalBytes();
            if (total >= 0 && info.getDownloadedBytes() != total) {
                throw new IOException("Файл скачан не полностью");
            }

        } catch (IOException | InterruptedException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }

        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static boolean isTemporary(IOException e) {
        if (e instanceof HttpStatusException statusError) {
            return statusError.isTemporary();
        }
        return true;
    }

    public void downloadWithRetry() throws IOException, InterruptedException {
        int attempt = 0;

        while (true) {
            attempt++;
            info.incrementAttempts();
            info.setDownloadedBytes(0);

            try {
                download();
                return;
            } catch (IOException e) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }

                boolean errorIsTemporary = isTemporary(e);
                boolean attemptsLeft = attempt < MAX_ATTEMPTS;

                if (!errorIsTemporary || !attemptsLeft) {
                    throw e;
                }

                long pauseMs = 1000L * attempt;

                System.out.println("Не удалось скачать файл по причине: " + e.getMessage()
                        + "\nПовтор через " + pauseMs / 1000 + " с");

                Thread.sleep(pauseMs);
            }
        }
    }
}
