package model;

public class DownloadInfo {
    private int id;
    private String url;
    private String status;

    public DownloadInfo(int id, String url, String status) {
        this.id = id;
        this.url = url;
        this.status = status;
    }

    public String getUrl() {
        return url;
    }
}
