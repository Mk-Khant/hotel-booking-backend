package org.example.hotelmanagementbackend.dao;

import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingDao extends JpaRepository<Booking, Integer> {

    // ရက်ထပ်နေတဲ့ booking ဘယ်နှစ်ခုရှိလဲ (how many bookings overlap these dates?)
    @Query("""
        select count(b) from Booking b
        where b.room.id = :roomId
          and b.checkInDate < :checkOut
          and b.checkOutDate > :checkIn
    """)
    long countOverlap(@Param("roomId") Integer roomId,
                      @Param("checkIn") LocalDate checkIn,
                      @Param("checkOut") LocalDate checkOut);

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
