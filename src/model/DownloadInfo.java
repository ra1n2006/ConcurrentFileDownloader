package model;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;


public class DownloadInfo {
    private int id;
    private String url;
    private final AtomicReference<DownloadStatus> status;
    private volatile long totalBytes;
    private final AtomicLong downloadedBytes = new AtomicLong();
    private volatile String errorMsg;

    public DownloadInfo(int id, String url, DownloadStatus status) {
        this.id = id;
        this.url = url;
        this.status = new AtomicReference<>(status);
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

    /** Атомарный переход: меняет статус, только если сейчас он равен from. */
    public boolean transition(DownloadStatus from, DownloadStatus to) {
        return status.compareAndSet(from, to);
    }

    public DownloadStatus getStatus() {
        return status.get();
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public String getErrorMsg() {
        return errorMsg;
    }
}
