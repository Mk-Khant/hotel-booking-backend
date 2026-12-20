package org.example.hotelmanagementbackend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dto.LoginResponse;
import org.example.hotelmanagementbackend.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    public record LoginRequest(
            @NotBlank(message = "username must not be blank") String username,
            @NotBlank(message = "password must not be blank") String password) {
    }

    public record RegisterRequest(
            @NotBlank(message = "username must not be blank")
            @Size(min = 3, max = 50, message = "username must be 3 to 50 characters") String username,
            @NotBlank(message = "password must not be blank")
            @Size(min = 8, max = 100, message = "password must be 8 to 100 characters")
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).*$",
                    message = "password must contain an uppercase letter, a lowercase letter, a number and a special character") String password,
            @Email(message = "email is not a valid email address") String email,
            @Size(max = 30, message = "phoneNumber must be at most 30 characters") String phoneNumber) {
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String returnString = authService.register(
                request.username(), request.password(), request.email(), request.phoneNumber());
        return ResponseEntity.ok().body(Map.of(
                "Return String", returnString,
                "status", "successfully register"
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request.username(), request.password()));
    }
}
