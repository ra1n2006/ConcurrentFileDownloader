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
import java.time.Duration;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.concurrent.Callable;

public class DownloadTask implements Callable<DownloadInfo> {

    private DownloadInfo info;
    private Path path;
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final int MAX_ATTEMPTS = 3;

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

    private String parseFileName() {
        String path = URI.create(info.getUrl()).getPath();
        String name = (path == null) ? "" : path.substring(path.lastIndexOf('/') + 1);
        return name.isBlank() ? "download_" + info.getId() : name;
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
        Path target = path.resolve(parseFileName());

        try (InputStream inputStream = response.body();
             OutputStream outputStream = Files.newOutputStream(target)) {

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

            long total = info.getTotalBytes();
            if (total >= 0 && info.getDownloadedBytes() != total) {
                throw new IOException("Файл скачан не полностью");
            }

        } catch (IOException | InterruptedException e) {
            Files.deleteIfExists(target);
            throw e;
        }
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
