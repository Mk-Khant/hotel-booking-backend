package org.example.hotelmanagementbackend.dao;

import jakarta.persistence.LockModeType;
import org.example.hotelmanagementbackend.dto.RoomDetailsInfo;
import org.example.hotelmanagementbackend.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomDao extends JpaRepository<Room, Integer> {

    Optional<Room> findByRoomName(String roomName);

    // ✅ အသစ်: အခန်းကို lock ချပြီး ယူမယ် (NEW: fetch the room and lock it)
    // နှစ်ယောက် တစ်ချိန်တည်း book ရင် တစ်ယောက်ကို စောင့်ခိုင်းမယ်
    // If two people book at once, the second one waits
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.roomName = :name")
    Optional<Room> findByRoomNameForUpdate(@Param("name") String name);

    @Query("""
        select new org.example.hotelmanagementbackend.dto.RoomDetailsInfo(r.id,
            r.roomName, r.roomDescription, r.fees,
            r.imageBase64)
        from Room r
    """)
    List<RoomDetailsInfo> findAllRoomsDetailsInfo();
}