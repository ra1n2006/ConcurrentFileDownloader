package cli;

import manager.DownloadManager;
import model.DownloadInfo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/** Читает команды из stdin в отдельном потоке: list, cancel <id>, quit. */
public class CommandLineInterface implements Runnable {
    private final DownloadManager manager;

    public CommandLineInterface(DownloadManager manager) {
        this.manager = manager;
    }

    @Override
    public void run() {
        System.out.println("Команды: list | cancel <id> | quit");
        try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = in.readLine()) != null) {
                handle(line.trim());
            }
        } catch (IOException e) {
            System.err.println("Ошибка чтения команд: " + e.getMessage());
        }
    }

    private void handle(String line) {
        if (line.isEmpty()) {
            return;
        }
        String[] parts = line.split("\\s+");
        switch (parts[0]) {
            case "list" -> {
                for (DownloadInfo i : manager.getAll()) {
                    System.out.printf("%d  %-9s %d/%d  %s%n", i.getId(), i.getStatus(),
                            i.getDownloadedBytes(), i.getTotalBytes(), i.getUrl());
                }
            }
            case "cancel" -> {
                if (parts.length < 2) {
                    System.out.println("Использование: cancel <id>");
                    return;
                }
                try {
                    int id = Integer.parseInt(parts[1]);
                    System.out.println(manager.cancel(id)
                            ? "Отмена запрошена: " + id
                            : "Нельзя отменить (нет такой загрузки или она завершена): " + id);
                } catch (NumberFormatException e) {
                    System.out.println("id должен быть числом");
                }
            }
            case "quit" -> manager.cancelAll();
            default -> System.out.println("Неизвестная команда: " + parts[0]);
        }
    }
}
