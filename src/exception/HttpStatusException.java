package exception;

import java.io.IOException;

public class HttpStatusException extends IOException {
    private final int statusCode;

    public HttpStatusException(int statusCode) {
        super("HTTP " + statusCode);
        this.statusCode = statusCode;
    }

    public boolean isTemporary() {
        return statusCode / 100 == 5 || statusCode == 429;
    }
}
