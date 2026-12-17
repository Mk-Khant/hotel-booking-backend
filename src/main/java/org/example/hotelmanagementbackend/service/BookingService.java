package org.example.hotelmanagementbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.entity.Booking;
import org.example.hotelmanagementbackend.entity.Room;
import org.example.hotelmanagementbackend.entity.User;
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
    private final UserDao userDao;

    @Transactional
    public String createBooking(
            String username,            // login ဝင်ထားသူ (from Authentication)
            String customerName,
            String roomName,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            MultipartFile imageBase64
    ) throws IOException {

        // ၁။ Login ဝင်ထားတဲ့ user ကို ယူ (who is booking?)
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        // ၂။ ရက်စွဲ မှန်လား စစ် (validate dates)
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-out date must be after check-in date");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-in date cannot be in the past");
        }

        // ၃။ အခန်းကို lock ချပြီး ယူ (fetch the room and lock it)
        Room room = roomDao.findByRoomNameForUpdate(roomName)
                .orElseThrow(() -> new RoomNotFoundException(roomName));

        // ၄။ ရက်ထပ်လား စစ် (overlap check)
        if (bookingDao.existsOverlap(room.getId(), checkInDate, checkOutDate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room is already booked for these dates");
        }

        // ၅။ ပုံ optional
        byte[] receipt = (imageBase64 != null && !imageBase64.isEmpty())
                ? imageBase64.getBytes() : null;

        Booking booking = new Booking(
                customerName,
                roomName,
                checkInDate,
                checkOutDate,
                receipt,
                "Pending"
        );
        booking.setUser(user);      // <-- ဒီစာကြောင်းက အသစ် (new)
        room.addBooking(booking);
        return "%s booking successfully created".formatted(customerName);
    }

    // Admin ဆို အကုန်၊ Customer ဆို ကိုယ့်ဟာပဲ
    public List<BookingDetailsInfo> findBookingDetailsFor(String username, boolean isAdmin) {
        return isAdmin
                ? bookingDao.findAllBookingsDetailsInfo()
                : bookingDao.findBookingsDetailsInfoByUsername(username);
    }

    @Transactional
    public void updateBookingStatus(Integer id, String status) {
        Booking booking = bookingDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Booking not found with id: " + id));
        booking.setStatus(status);
        bookingDao.save(booking);
    }

    @Transactional
    public void deleteBookingById(Integer id) {
        if (!bookingDao.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Booking not found with id: " + id);
        }
        bookingDao.deleteById(id);
    }
}