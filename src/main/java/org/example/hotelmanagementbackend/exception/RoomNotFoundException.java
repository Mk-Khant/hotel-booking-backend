package org.example.hotelmanagementbackend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class RoomNotFoundException extends ResponseStatusException {
    public RoomNotFoundException(String roomName) {
        super(HttpStatus.NOT_FOUND, "Room does not exist: " + roomName);
    }

    public RoomNotFoundException(Integer id) {
        super(HttpStatus.NOT_FOUND, "Room not found with id: " + id);
    }
}