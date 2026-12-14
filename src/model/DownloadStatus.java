package model;

public enum DownloadStatus {
    RUNNING,
    COMPLETED,
    INTERRUPTED,
    FAILED;

    public boolean finished() {
        return this == COMPLETED || this == FAILED;
    }
}
