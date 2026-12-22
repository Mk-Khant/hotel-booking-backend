package org.example.hotelmanagementbackend.exception;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // ResponseStatusException အားလုံး (409, 400, 404 ...) ကို { message, code, timestamp } ပုံစံနဲ့ ပြန်မယ်
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleKnown(ResponseStatusException ex) {
        int status = ex.getStatusCode().value();
        return ResponseEntity.status(status)
                .body(new ApiError(ex.getReason(), status, LocalDateTime.now()));
    }

    // Username/password မှားရင် (wrong login)
    // username လား password လား မပြောဘူး၊ တိုက်ခိုက်သူကို အကြောင်းမပေးဖို့
    // We don't say which one was wrong, so attackers learn nothing
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex) {
        int status = HttpStatus.UNAUTHORIZED.value();
        return ResponseEntity.status(status).body(
                new ApiError("Invalid username or password", status, LocalDateTime.now()));
    }

    // Admin က ပိတ်ထားတဲ့ account (a disabled account tries to log in)
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiError> handleDisabled(DisabledException ex) {
        int status = HttpStatus.FORBIDDEN.value();
        return ResponseEntity.status(status).body(new ApiError(
                "This account has been disabled. Please contact the administrator",
                status, LocalDateTime.now()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(DataIntegrityViolationException ex) {
        int status = HttpStatus.CONFLICT.value();
        return ResponseEntity.status(status).body(new ApiError(
                "Data conflict: a value that must be unique already exists",
                status, LocalDateTime.now()));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = ex.getBindingResult().getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return badRequest(message);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = ex.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return badRequest(message);
    }

    private ResponseEntity<Object> badRequest(String message) {
        ApiError body = new ApiError(message, HttpStatus.BAD_REQUEST.value(), LocalDateTime.now());
        return ResponseEntity.badRequest().body((Object) body);
    }
}
