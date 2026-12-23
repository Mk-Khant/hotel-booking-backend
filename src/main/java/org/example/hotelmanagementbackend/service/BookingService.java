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
            String username,
            String customerName,
            String roomName,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            MultipartFile imageBase64
    ) throws IOException {
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        if (!checkOutDate.isAfter(checkInDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-out date must be after check-in date");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-in date cannot be in the past");
        }

        if (imageBase64 == null || imageBase64.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "E-Receipt is required. Please attach your payment receipt");
        }
        String contentType = imageBase64.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "E-Receipt must be an image file (jpg, png, ...)");
        }

        // lock the room row so two guests cannot book the last room at the same time
        Room room = roomDao.findByRoomNameForUpdate(roomName)
                .orElseThrow(() -> new RoomNotFoundException(roomName));

        // as many overlapping bookings as rooms means this room type is full
        long overlapping = bookingDao.countOverlap(room.getId(), checkInDate, checkOutDate);
        if (overlapping >= room.getTotalRooms()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sorry, no %s is available for the selected dates".formatted(room.getRoomName()));
        }

        byte[] receipt = imageBase64.getBytes();

        Booking booking = new Booking(
                customerName,
                roomName,
                checkInDate,
                checkOutDate,
                receipt,
                BookingStatus.PENDING
        );
        booking.setUser(user);
        room.addBooking(booking);
        return "%s booking successfully created".formatted(customerName);
    }

    public List<BookingDetailsInfo> findBookingDetailsFor(String username, boolean isAdmin) {
        return isAdmin
                ? bookingDao.findAllBookingsDetailsInfo()
                : bookingDao.findBookingsDetailsInfoByUsername(username);
    }

    @Transactional
    public void updateBookingStatus(Integer id, String status) {
        BookingStatus newStatus = parseStatus(status);
        if (newStatus == BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Status must be APPROVED or REJECTED");
        }
        Booking booking = bookingDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Booking not found with id: " + id));
        // decided bookings are final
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
