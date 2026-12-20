package org.example.hotelmanagementbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.dto.BookingDetailsInfo;
import org.example.hotelmanagementbackend.entity.Booking;
import org.example.hotelmanagementbackend.entity.BookingStatus;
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

        // E-Receipt မပါရင် booking မလုပ်ခွင့်ပေး (E-Receipt is required, and must be an image)
        if (imageBase64 == null || imageBase64.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "E-Receipt is required. Please attach your payment receipt");
        }
        String contentType = imageBase64.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "E-Receipt must be an image file (jpg, png, ...)");
        }

        // ၃။ အခန်းကို lock ချပြီး ယူ (fetch the room and lock it)
        Room room = roomDao.findByRoomNameForUpdate(roomName)
                .orElseThrow(() -> new RoomNotFoundException(roomName));

        // ၄။ အခန်းကျန်သေးလား စစ် (is there still a free room of this type?)
        // ရက်ထပ်နေတဲ့ booking အရေအတွက် >= အခန်းစုစုပေါင်း ဆိုရင် မကျန်တော့ဘူး
        long overlapping = bookingDao.countOverlap(room.getId(), checkInDate, checkOutDate);
        if (overlapping >= room.getTotalRooms()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sorry, no %s is available for the selected dates".formatted(room.getRoomName()));
        }

        // ၅။ E-Receipt ကို သိမ်း (validated above)
        byte[] receipt = imageBase64.getBytes();

        Booking booking = new Booking(
                customerName,
                roomName,
                checkInDate,
                checkOutDate,
                receipt,
                BookingStatus.PENDING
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
        BookingStatus newStatus = parseStatus(status);
        // Staff က APPROVED ဒါမှမဟုတ် REJECTED ပဲ ပေးလို့ရ (staff can only approve or reject)
        if (newStatus == BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status must be APPROVED or REJECTED");
        }
        Booking booking = bookingDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Booking not found with id: " + id));
        // PENDING ကိုပဲ ဆုံးဖြတ်လို့ရ၊ ဆုံးဖြတ်ပြီးသားကို ထပ်မပြောင်းနိုင် (decided bookings are final)
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is already %s".formatted(booking.getStatus()));
        }
        booking.setStatus(newStatus);
        bookingDao.save(booking);
    }

    private BookingStatus parseStatus(String status) {
        try {
            return BookingStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status must be APPROVED or REJECTED");
        }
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
