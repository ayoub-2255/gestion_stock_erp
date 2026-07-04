package ma.pfe.erp.common;

import java.time.Instant;

public record ApiError(Instant timestamp, String message, String path) {
    public static ApiError of(String message, String path) {
        return new ApiError(Instant.now(), message, path);
    }
}
