package org.example.hotelmanagementbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.entity.Booking;
import org.example.hotelmanagementbackend.entity.Room;
import org.example.hotelmanagementbackend.exception.RoomNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingDao bookingDao;
    private final RoomDao roomDao;

    @Transactional
    public String createBooking(
            String customerName,
            String roomName,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            MultipartFile imageBase64
    ) throws IOException {

        // ၁။ ရက်စွဲ မှန်လား စစ် (validate dates)
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-out date must be after check-in date");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-in date cannot be in the past");
        }

        // ၂။ အခန်းကို lock ချပြီး ယူ (fetch the room and lock it)
        Room room = roomDao.findByRoomNameForUpdate(roomName)
                .orElseThrow(() -> new RoomNotFoundException(roomName));

        // ၃။ ရက်ထပ်လား စစ် (overlap check)
        if (bookingDao.existsOverlap(room.getId(), checkInDate, checkOutDate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room is already booked for these dates");
        }

        // ၄။ ပုံ မပါရင်လည်း crash မဖြစ်စေနဲ့ (image is optional)
        byte[] receipt = (imageBase64 != null && !imageBase64.isEmpty())
                ? imageBase64.getBytes() : null;

        Booking booking = new Booking(
                customerName,
                roomName,
                checkInDate,
                checkOutDate,
                receipt,
                "Pending" // Default status
        );
        room.addBooking(booking);
        return "%s booking successfully created".formatted(customerName);
    }

    public List<BookingDetailsInfo> findAllBookingDetailsInfo() {
        return bookingDao.findAllBookingsDetailsInfo();
    }

    @Transactional
    public void updateBookingStatus(Integer id, String status) {
        Booking booking = bookingDao.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found with id: " + id));
        booking.setStatus(status);
        bookingDao.save(booking);
    }

    public void deleteBookingById(Integer id) {
        bookingDao.deleteById(id);
    }
}