package model;

import java.util.concurrent.atomic.AtomicLong;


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

    public int getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public void addDownloadedBytes(long n) {
        downloadedBytes.addAndGet(n);
    }

    public long getDownloadedBytes() {
        return downloadedBytes.get();
    }

    public void setTotalBytes(long totalBytes) {
        this.totalBytes = totalBytes;
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    public void setStatus(DownloadStatus downloadStatus) {
        this.status = downloadStatus;
    }
}
