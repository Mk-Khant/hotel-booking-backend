package org.example.hotelmanagementbackend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dto.StaffInfo;
import org.example.hotelmanagementbackend.service.StaffService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// ADMIN ပဲ သုံးခွင့်ရှိ (SecurityConfig မှာ /api/admin/** = ADMIN)
// Only ADMIN may call these (see SecurityConfig: /api/admin/** = ADMIN)
@RestController
@RequestMapping("/api/admin/staff")
@RequiredArgsConstructor
public class AdminStaffController {

    private final StaffService staffService;

    public record CreateStaffRequest(
            @NotBlank(message = "username must not be blank")
            @Size(min = 3, max = 50, message = "username must be 3 to 50 characters") String username,
            @NotBlank(message = "password must not be blank")
            @Size(min = 8, max = 100, message = "password must be 8 to 100 characters")
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).*$",
                    message = "password must contain an uppercase letter, a lowercase letter, a number and a special character") String password,
            @Email(message = "email is not a valid email address") String email,
            @Size(max = 30, message = "phoneNumber must be at most 30 characters") String phoneNumber) {
    }

    @PostMapping
    public ResponseEntity<StaffInfo> create(@Valid @RequestBody CreateStaffRequest request) {
        StaffInfo created = staffService.createReceptionist(
                request.username(), request.password(), request.email(), request.phoneNumber());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<StaffInfo> list() {
        return staffService.listReceptionists();
    }

    @PutMapping("/{id}/enabled")
    public StaffInfo setEnabled(@PathVariable Integer id, @RequestParam boolean value) {
        return staffService.setEnabled(id, value);
    }
}
