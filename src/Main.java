import model.DownloadInfo;
import model.DownloadStatus;
import thread.DownloadTask;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        DownloadInfo info = new DownloadInfo(1, "https://proof.ovh.net/files/100Mb.dat", DownloadStatus.PENDING);
        Thread t = new Thread(new DownloadTask(info, Path.of("downloads"))::call);
        t.start();
        Thread.sleep(1500);
        t.interrupt();
        t.join();
        System.out.println(info.getStatus());
    }
}