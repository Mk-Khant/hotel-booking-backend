package org.example.hotelmanagementbackend.dao;

import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.entity.Booking;
import org.example.hotelmanagementbackend.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface BookingDao extends JpaRepository<Booking, Integer> {
    // rejected bookings free the room
    @Query("""
        select count(b) from Booking b
        where b.room.id = :roomId
          and b.status <> :ignored
          and b.checkInDate < :checkOut
          and b.checkOutDate > :checkIn
    """)
    long countOverlapIgnoring(@Param("roomId") Integer roomId,
                              @Param("checkIn") LocalDate checkIn,
                              @Param("checkOut") LocalDate checkOut,
                              @Param("ignored") BookingStatus ignored);

    default long countOverlap(Integer roomId, LocalDate checkIn, LocalDate checkOut) {
        return countOverlapIgnoring(roomId, checkIn, checkOut, BookingStatus.REJECTED);
    }

    @Query("""
        select b.room.id, count(b) from Booking b
        where b.status <> :ignored
          and b.checkInDate < :checkOut
          and b.checkOutDate > :checkIn
        group by b.room.id
    """)
    List<Object[]> countOverlapsPerRoomIgnoring(@Param("checkIn") LocalDate checkIn,
                                                @Param("checkOut") LocalDate checkOut,
                                                @Param("ignored") BookingStatus ignored);

    default Map<Integer, Long> countOverlapsPerRoom(LocalDate checkIn, LocalDate checkOut) {
        Map<Integer, Long> result = new HashMap<>();
        for (Object[] row : countOverlapsPerRoomIgnoring(checkIn, checkOut, BookingStatus.REJECTED)) {
            result.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        return result;
    }

    // Dates of "active" bookings: not rejected and not checked out yet. Row = [checkIn, checkOut]
    @Query("""
        select b.checkInDate, b.checkOutDate from Booking b
        where b.room.id = :roomId
          and b.status <> :ignored
          and b.checkOutDate >= :today
    """)
    List<Object[]> findActiveDatesIgnoring(@Param("roomId") Integer roomId,
                                           @Param("today") LocalDate today,
                                           @Param("ignored") BookingStatus ignored);

    default List<Object[]> findActiveDates(Integer roomId, LocalDate today) {
        return findActiveDatesIgnoring(roomId, today, BookingStatus.REJECTED);
    }

    @Query("""
        select new org.example.hotelmanagementbackend.dto.BookingDetailsInfo(
                b.id, b.customerName, b.roomName, b.checkInDate,
                b.checkOutDate, b.imageBase64, b.status
        )
        from Booking b
    """)
    List<BookingDetailsInfo> findAllBookingsDetailsInfo();

    @Query("""
        select new org.example.hotelmanagementbackend.dto.BookingDetailsInfo(
                b.id, b.customerName, b.roomName, b.checkInDate,
                b.checkOutDate, b.imageBase64, b.status
        )
        from Booking b
        where b.user.username = :username
    """)
    List<BookingDetailsInfo> findBookingsDetailsInfoByUsername(@Param("username") String username);
}
