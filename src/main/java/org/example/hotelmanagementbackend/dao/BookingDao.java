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

    // ရက်ထပ်နေတဲ့ booking ဘယ်နှစ်ခုရှိလဲ (how many bookings overlap these dates?)
    // REJECTED booking က အခန်းကို မသုံးတော့လို့ မရေတွက်ဘူး (rejected bookings free the room)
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

    // ရက်ထပ်တဲ့ booking အရေအတွက်ကို အခန်းအမျိုးအစားတစ်ခုချင်းစီအလိုက် (overlapping bookings per room type)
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

    // roomId -> booking အရေအတွက် (REJECTED မပါ)
    default Map<Integer, Long> countOverlapsPerRoom(LocalDate checkIn, LocalDate checkOut) {
        Map<Integer, Long> result = new HashMap<>();
        for (Object[] row : countOverlapsPerRoomIgnoring(checkIn, checkOut, BookingStatus.REJECTED)) {
            result.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        return result;
    }

    // အသက်ရှိနေတဲ့ booking (Pending/Approved ပြီး check-out ရက် မကျော်သေး) ရဲ့ ရက်စွဲတွေ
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

    // Admin: booking အားလုံး (all bookings)
    @Query("""
        select new org.example.hotelmanagementbackend.dto.BookingDetailsInfo(
                b.id, b.customerName, b.roomName, b.checkInDate,
                b.checkOutDate, b.imageBase64, b.status
        )
        from Booking b
    """)
    List<BookingDetailsInfo> findAllBookingsDetailsInfo();

    // Customer: ကိုယ့် booking ပဲ (own bookings only)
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
