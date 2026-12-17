package org.example.hotelmanagementbackend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class RoomNotFoundException extends ResponseStatusException {

    // used when we look a room up by name (booking)
    public RoomNotFoundException(String roomName) {
        super(HttpStatus.NOT_FOUND, "Room does not exist: " + roomName);
    }

    // used when we look a room up by id (get / update / delete)
    public RoomNotFoundException(Integer id) {
        super(HttpStatus.NOT_FOUND, "Room not found with id: " + id);
    }
}