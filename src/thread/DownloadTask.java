package thread;

import model.DownloadInfo;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.net.http.HttpResponse;
import java.nio.file.Path;

public class DownloadTask {

    private DownloadInfo info;
    private String path;
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public DownloadTask(DownloadInfo info, String path) {
        this.info = info;
        this.path = path;
    }

    private void parseFileName() {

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
            // setTotalBytes
            return response;
        }

        response.body().close();
        throw new IOException("Ошибка при установлении соединения" + response.statusCode());
    }

    public void download() throws IOException, InterruptedException {
        HttpResponse<InputStream> response = establishConnection();
        InputStream inputStream = response.body();
        OutputStream outputStream = new FileOutputStream(path);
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
