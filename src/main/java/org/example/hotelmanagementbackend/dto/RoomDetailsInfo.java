package org.example.hotelmanagementbackend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.example.hotelmanagementbackend.entity.Room;

import java.util.Base64;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class RoomDetailsInfo {
    int roomId;
    String roomName;
    String roomDescription;
    double fees;
    String imageBase64;

    public RoomDetailsInfo(int roomId,
                           String roomName,
                           String roomDescription,
                           double fees,
                           byte[] imageBase64) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.roomDescription = roomDescription;
        this.fees = fees;
        this.imageBase64 = imageBase64 != null ? Base64.getEncoder().encodeToString(imageBase64) : null;
    }

    // One place that converts Room entity -> DTO
    public static RoomDetailsInfo from(Room room) {
        return new RoomDetailsInfo(
                room.getId(),
                room.getRoomName(),
                room.getRoomDescription(),
                room.getFees(),
                room.getImageBase64());
    }
}