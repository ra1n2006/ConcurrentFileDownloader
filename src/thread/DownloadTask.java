package thread;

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

    public DownloadTask(DownloadInfo info, Path path) {
        this.info = info;
        this.path = path;
    }

    @Override
    public DownloadInfo call() {
        info.setStatus(DownloadStatus.RUNNING);
        try {
            download();
            info.setStatus(DownloadStatus.COMPLETED);
        } catch (InterruptedException e) {
            info.setStatus(DownloadStatus.INTERRUPTED);
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            info.setStatus(DownloadStatus.FAILED);
        }
        return info;
    }

    private String parseFileName() {
        String path = URI.create(info.getUrl()).getPath();
        String name = (path == null) ? "" : path.substring(path.lastIndexOf('/') + 1);
        return name.isBlank() ? "download_" + info.getId() : name;
    }

    public HttpResponse<InputStream> establishConnection()  throws IOException, InterruptedException {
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
        throw new IOException("Ошибка при установлении соединения" + response.statusCode());
    }

    public void download() throws IOException, InterruptedException {
        HttpResponse<InputStream> response = establishConnection();

        Files.createDirectories(path);
        Path target = path.resolve(parseFileName());
        InputStream inputStream = response.body();
        OutputStream outputStream = Files.newOutputStream(target);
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

    }
}
