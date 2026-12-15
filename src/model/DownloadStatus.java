package model;

public enum DownloadStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    CANCELLED,
    FAILED;

    public boolean finished() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }
}
