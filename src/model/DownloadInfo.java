package model;

import java.util.concurrent.atomic.AtomicLong;

enum DownloadStatus {
    RUNNING,
    COMPLETED,
    FAILED;

    public boolean finished() {
        return this == COMPLETED || this == FAILED;
    }
}
public class DownloadInfo {
    private int id;
    private String url;
    private DownloadStatus status;
    private volatile long totalBytes;
    private final AtomicLong downloadedBytes = new AtomicLong();

    public DownloadInfo(int id, String url, DownloadStatus status) {
        this.id = id;
        this.url = url;
        this.status = status;
    }

    public String getUrl() {
        return url;
    }
}
