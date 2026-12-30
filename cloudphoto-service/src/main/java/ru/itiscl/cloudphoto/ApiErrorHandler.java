package ru.itiscl.cloudphoto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;

@RestControllerAdvice
public class ApiErrorHandler {

    public record ErrorDetails(String code, String message) {}
    public record ErrorResponse(ErrorDetails error) {}

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse invalidField(IllegalArgumentException error) {
        return new ErrorResponse(new ErrorDetails("BAD_REQUEST", error.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse invalidJson() {
        return new ErrorResponse(new ErrorDetails("BAD_REQUEST", "Некорректный JSON"));
    }

    @ExceptionHandler(SdkException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse storageError() {
        return new ErrorResponse(new ErrorDetails("INTERNAL_ERROR", "Ошибка Object Storage"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> requestError(ResponseStatusException error) {
        HttpStatus status = HttpStatus.valueOf(error.getStatusCode().value());
        ErrorResponse body = new ErrorResponse(new ErrorDetails(status.name(), error.getReason()));
        return ResponseEntity.status(status).body(body);
    }
}
