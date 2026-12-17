package org.example.hotelmanagementbackend.controller;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dto.RoomDetailsInfo;
import org.example.hotelmanagementbackend.service.RoomService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    public ResponseEntity<String> createRoom(
            @RequestParam("roomName") String roomName,
            @RequestParam("roomDescription") String roomDescription,
            @RequestParam("fees") double fees,
            @RequestParam(value = "imageBase64", required = false) MultipartFile imageBase64
    ) throws IOException {
        String result = roomService.createRoom(roomName, roomDescription, fees, imageBase64);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public List<RoomDetailsInfo> getAllRoomsDetailsInfo() {
        return roomService.findAllRoomDetailsInfo();
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomDetailsInfo> getRoomById(@PathVariable Integer id) {
        return ResponseEntity.ok(roomService.getRoomDetails(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoomDetailsInfo> updateRoom(
            @PathVariable Integer id,
            @RequestParam("roomName") String roomName,
            @RequestParam("roomDescription") String roomDescription,
            @RequestParam("fees") double fees,
            @RequestParam(value = "imageBase64", required = false) MultipartFile imageBase64
    ) throws IOException {
        return ResponseEntity.ok(roomService.updateRoom(id, roomName, roomDescription, fees, imageBase64));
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