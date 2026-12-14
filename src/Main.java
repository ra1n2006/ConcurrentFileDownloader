import model.DownloadInfo;
import model.DownloadStatus;
import thread.DownloadTask;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        DownloadInfo info = new DownloadInfo(1, "https://www.google.com/robots.txt", DownloadStatus.RUNNING);
        new DownloadTask(info, Path.of("downloads")).download();
        System.out.println(info.getDownloadedBytes() + " / " + info.getTotalBytes());
    }
}