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

    // name ထပ်လား စစ်ဖို့ (is this name already used?)
    boolean existsByRoomName(String roomName);

    // update လုပ်ရင် ကိုယ့်ကိုယ်ကို မထည့်စစ်ဖို့ (same check, ignoring the room itself)
    boolean existsByRoomNameAndIdNot(String roomName, Integer id);

    // အခန်းကို lock ချပြီး ယူမယ် (fetch the room and lock it)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.roomName = :name")
    Optional<Room> findByRoomNameForUpdate(@Param("name") String name);

    @Query("""
        select new org.example.hotelmanagementbackend.dto.RoomDetailsInfo(r.id,
            r.roomName, r.roomDescription, r.fees, r.totalRooms, r.maxGuests,
            r.imageBase64)
        from Room r
    """)
    List<RoomDetailsInfo> findAllRoomsDetailsInfo();
}
