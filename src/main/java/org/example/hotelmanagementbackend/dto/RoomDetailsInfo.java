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
    int totalRooms;
    int maxGuests;
    String imageBase64;
    // ရက်အလိုက် ရှာတဲ့အခါပဲ တန်ဖိုးပါမယ် (only filled by the availability search, otherwise null)
    Integer availableRooms;

    public RoomDetailsInfo(int roomId,
                           String roomName,
                           String roomDescription,
                           double fees,
                           int totalRooms,
                           int maxGuests,
                           byte[] imageBase64) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.roomDescription = roomDescription;
        this.fees = fees;
        this.totalRooms = totalRooms;
        this.maxGuests = maxGuests;
        this.imageBase64 = imageBase64 != null ? Base64.getEncoder().encodeToString(imageBase64) : null;
    }

    // One place that converts Room entity -> DTO
    public static RoomDetailsInfo from(Room room) {
        return new RoomDetailsInfo(
                room.getId(),
                room.getRoomName(),
                room.getRoomDescription(),
                room.getFees(),
                room.getTotalRooms(),
                room.getMaxGuests(),
                room.getImageBase64());
    }
}
