package org.example.hotelmanagementbackend.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dto.RoomDetailsInfo;
import org.example.hotelmanagementbackend.service.RoomService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    public ResponseEntity<String> createRoom(
            @RequestParam("roomName")
            @NotBlank(message = "roomName must not be blank")
            @Size(max = 100, message = "roomName must be at most 100 characters") String roomName,
            @RequestParam("roomDescription")
            @NotBlank(message = "roomDescription must not be blank") String roomDescription,
            @RequestParam("fees")
            @Positive(message = "fees must be greater than 0") double fees,
            @RequestParam(value = "totalRooms", defaultValue = "10")
            @Min(value = 1, message = "totalRooms must be at least 1")
            @Max(value = 1000, message = "totalRooms must be at most 1000") int totalRooms,
            @RequestParam(value = "maxGuests", defaultValue = "2")
            @Min(value = 1, message = "maxGuests must be at least 1")
            @Max(value = 20, message = "maxGuests must be at most 20") int maxGuests,
            @RequestParam(value = "imageBase64", required = false) MultipartFile imageBase64
    ) throws IOException {
        String result = roomService.createRoom(roomName, roomDescription, fees, totalRooms, maxGuests, imageBase64);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public List<RoomDetailsInfo> getAllRoomsDetailsInfo() {
        return roomService.findAllRoomDetailsInfo();
    }

    // ရက်အလိုက် အခန်းကျန်ရှာ (public): GET /api/rooms/available?checkIn=2026-12-24&checkOut=2026-12-26
    @GetMapping("/available")
    public List<RoomDetailsInfo> getAvailableRooms(
            @RequestParam("checkIn") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam("checkOut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(value = "roomName", required = false) String roomName,
            @RequestParam(value = "guests", required = false) Integer guests) {
        return roomService.findAvailableRooms(checkIn, checkOut, roomName, guests);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomDetailsInfo> getRoomById(@PathVariable Integer id) {
        return ResponseEntity.ok(roomService.getRoomDetails(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoomDetailsInfo> updateRoom(
            @PathVariable Integer id,
            @RequestParam("roomName")
            @NotBlank(message = "roomName must not be blank")
            @Size(max = 100, message = "roomName must be at most 100 characters") String roomName,
            @RequestParam("roomDescription")
            @NotBlank(message = "roomDescription must not be blank") String roomDescription,
            @RequestParam("fees")
            @Positive(message = "fees must be greater than 0") double fees,
            @RequestParam(value = "totalRooms", defaultValue = "10")
            @Min(value = 1, message = "totalRooms must be at least 1")
            @Max(value = 1000, message = "totalRooms must be at most 1000") int totalRooms,
            @RequestParam(value = "maxGuests", defaultValue = "2")
            @Min(value = 1, message = "maxGuests must be at least 1")
            @Max(value = 20, message = "maxGuests must be at most 20") int maxGuests,
            @RequestParam(value = "imageBase64", required = false) MultipartFile imageBase64
    ) throws IOException {
        return ResponseEntity.ok(roomService.updateRoom(id, roomName, roomDescription, fees, totalRooms, maxGuests, imageBase64));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Integer id) {
        roomService.deleteRoomById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<RoomDetailsInfo>> searchRoomsByName(@RequestParam String roomName) {
        return ResponseEntity.ok(roomService.searchRoomsByName(roomName));
    }
}
