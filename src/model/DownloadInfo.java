package model;

import java.util.concurrent.atomic.AtomicLong;


public class DownloadInfo {
    private int id;
    private String url;
    private DownloadStatus status;
    private volatile long totalBytes;
    private final AtomicLong downloadedBytes = new AtomicLong();
    private String errorMsg;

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

    public void setDownloadedBytes(long n) {
        downloadedBytes.set(n);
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

    public DownloadStatus getStatus() {
        return status;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public String getErrorMsg() {
        return errorMsg;
    }
}
