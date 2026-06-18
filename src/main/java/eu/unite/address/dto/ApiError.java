package eu.unite.address.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

/**
 * Consistent, structured error body returned for all failed requests so clients can rely on a
 * single error shape.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    Map<String, String> fieldErrors) {

  public static ApiError of(int status, String error, String message, String path) {
    return new ApiError(Instant.now(), status, error, message, path, null);
  }

  public static ApiError of(
      int status, String error, String message, String path, Map<String, String> fieldErrors) {
    return new ApiError(Instant.now(), status, error, message, path, fieldErrors);
  }
}
