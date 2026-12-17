package org.example.hotelmanagementbackend.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // Use the status that the exception itself carries (400, 404 ...)
    // and a clean message without the "404 NOT_FOUND" prefix.
    @ExceptionHandler({UserNameAlreadyExistException.class, RoomNotFoundException.class})
    public ResponseEntity<ApiError> handleKnown(ResponseStatusException ex) {
        int status = ex.getStatusCode().value();
        ApiError body = new ApiError(ex.getReason(), status, LocalDateTime.now());
        return ResponseEntity.status(status).body(body);
    }
}