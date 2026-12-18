package org.example.hotelmanagementbackend.controller;

import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<String> createBooking(
            Authentication authentication,
            @RequestParam("customerName")
            @NotBlank(message = "customerName must not be blank") String customerName,
            @RequestParam("roomName")
            @NotBlank(message = "roomName must not be blank") String roomName,
            @RequestParam("checkInDate") LocalDate checkInDate,
            @RequestParam("checkOutDate") LocalDate checkOutDate,
            @RequestParam(value = "imageBase64", required = false) MultipartFile imageBase64
    ) throws IOException {
        String result = bookingService.createBooking(
                authentication.getName(),
                customerName,
                roomName,
                checkInDate,
                checkOutDate,
                imageBase64
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public List<BookingDetailsInfo> getBookings(Authentication authentication) {
        // ADMIN နဲ့ RECEPTIONIST က booking အားလုံးကြည့်ရ၊ GUEST က ကိုယ့်ဟာပဲ
        boolean canSeeAll = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_RECEPTIONIST"));
        return bookingService.findBookingDetailsFor(authentication.getName(), canSeeAll);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Void> updateBookingStatus(@PathVariable Integer id,
                                                    @RequestParam String status) {
        bookingService.updateBookingStatus(id, status);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Integer id) {
        bookingService.deleteBookingById(id);;
        return ResponseEntity.noContent().build();
    }
}