package org.example.hotelmanagementbackend.service;

import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.entity.Booking;
import org.example.hotelmanagementbackend.entity.BookingStatus;
import org.example.hotelmanagementbackend.entity.Room;
import org.example.hotelmanagementbackend.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// DAO တွေကို Mockito နဲ့ အတု (mock) လုပ်ပြီး service ရဲ့ စည်းမျဉ်းတွေကိုပဲ စစ်တယ်
// The DAOs are mocked, so these tests check only the business rules of BookingService
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingDao bookingDao;
    @Mock
    private RoomDao roomDao;
    @Mock
    private UserDao userDao;

    @InjectMocks
    private BookingService bookingService;

    private final LocalDate checkIn = LocalDate.now().plusDays(10);
    private final LocalDate checkOut = checkIn.plusDays(2);

    // ---------- helpers ----------

    private Room roomWithTotal(int totalRooms) {
        Room room = new Room("Single Room", "A quiet room", 100, totalRooms, 2, null);
        ReflectionTestUtils.setField(room, "id", 1);
        return room;
    }

    private User mary() {
        User user = new User();
        user.setUsername("mary");
        return user;
    }

    private MockMultipartFile receipt() {
        return new MockMultipartFile("image", "receipt.png", "image/png", new byte[]{1, 2, 3});
    }

    private Booking bookingWithStatus(BookingStatus status) {
        return new Booking("Mary", "Single Room", checkIn, checkOut, null, status);
    }

    private ResponseStatusException assertStatus(int expected, org.junit.jupiter.api.function.Executable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action);
        assertEquals(expected, ex.getStatusCode().value());
        return ex;
    }

    // ---------- createBooking ----------

    @Test
    @DisplayName("A booking is created as PENDING when a room is still free")
    void createsPendingBookingWhenRoomIsFree() throws Exception {
        Room room = roomWithTotal(2);
        User user = mary();
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(user));
        when(roomDao.findByRoomNameForUpdate("Single Room")).thenReturn(Optional.of(room));
        when(bookingDao.countOverlap(1, checkIn, checkOut)).thenReturn(1L); // 2 rooms, 1 used

        String result = bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkOut, receipt());

        assertTrue(result.contains("Mary"));
        assertEquals(1, room.getBookings().size());
        Booking saved = room.getBookings().get(0);
        assertEquals(BookingStatus.PENDING, saved.getStatus());
        assertSame(user, saved.getUser());
        assertSame(room, saved.getRoom());
    }

    @Test
    @DisplayName("409 when every room of this type is already booked for the dates")
    void rejectsWhenAllRoomsAreBooked() {
        Room room = roomWithTotal(2);
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));
        when(roomDao.findByRoomNameForUpdate("Single Room")).thenReturn(Optional.of(room));
        when(bookingDao.countOverlap(1, checkIn, checkOut)).thenReturn(2L); // 2 rooms, 2 used

        ResponseStatusException ex = assertStatus(409, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkOut, receipt()));

        assertTrue(ex.getReason().contains("no Single Room"));
        assertTrue(room.getBookings().isEmpty());
    }

    @Test
    @DisplayName("400 when check-out is not after check-in")
    void rejectsCheckOutNotAfterCheckIn() {
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));

        assertStatus(400, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkIn, receipt()));
    }

    @Test
    @DisplayName("400 when check-in is in the past")
    void rejectsCheckInInThePast() {
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));
        LocalDate yesterday = LocalDate.now().minusDays(1);

        assertStatus(400, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", yesterday, checkOut, receipt()));
    }

    @Test
    @DisplayName("400 when the E-Receipt is missing or empty")
    void rejectsMissingReceipt() {
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));
        MockMultipartFile empty = new MockMultipartFile("image", "receipt.png", "image/png", new byte[0]);

        assertStatus(400, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkOut, null));
        assertStatus(400, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkOut, empty));
    }

    @Test
    @DisplayName("400 when the E-Receipt is not an image")
    void rejectsNonImageReceipt() {
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));
        MockMultipartFile pdf = new MockMultipartFile("image", "receipt.pdf", "application/pdf", new byte[]{1});

        assertStatus(400, () ->
                bookingService.createBooking("mary", "Mary", "Single Room", checkIn, checkOut, pdf));
    }

    @Test
    @DisplayName("404 when the room type does not exist")
    void rejectsUnknownRoom() {
        when(userDao.findByUsername("mary")).thenReturn(Optional.of(mary()));
        when(roomDao.findByRoomNameForUpdate("Ghost Room")).thenReturn(Optional.empty());

        assertStatus(404, () ->
                bookingService.createBooking("mary", "Mary", "Ghost Room", checkIn, checkOut, receipt()));
    }

    @Test
    @DisplayName("401 when the logged-in user is not in the database")
    void rejectsUnknownUser() {
        when(userDao.findByUsername("ghost")).thenReturn(Optional.empty());

        assertStatus(401, () ->
                bookingService.createBooking("ghost", "Ghost", "Single Room", checkIn, checkOut, receipt()));
    }

    // ---------- updateBookingStatus ----------

    @Test
    @DisplayName("A PENDING booking can be approved (any letter case)")
    void approvesPendingBooking() {
        Booking booking = bookingWithStatus(BookingStatus.PENDING);
        when(bookingDao.findById(5)).thenReturn(Optional.of(booking));

        bookingService.updateBookingStatus(5, "approved");

        assertEquals(BookingStatus.APPROVED, booking.getStatus());
        verify(bookingDao).save(booking);
    }

    @Test
    @DisplayName("A PENDING booking can be rejected")
    void rejectsPendingBooking() {
        Booking booking = bookingWithStatus(BookingStatus.PENDING);
        when(bookingDao.findById(5)).thenReturn(Optional.of(booking));

        bookingService.updateBookingStatus(5, "REJECTED");

        assertEquals(BookingStatus.REJECTED, booking.getStatus());
        verify(bookingDao).save(booking);
    }

    @Test
    @DisplayName("409 when the booking was already decided")
    void cannotChangeADecidedBooking() {
        Booking booking = bookingWithStatus(BookingStatus.APPROVED);
        when(bookingDao.findById(5)).thenReturn(Optional.of(booking));

        ResponseStatusException ex = assertStatus(409, () -> bookingService.updateBookingStatus(5, "REJECTED"));

        assertTrue(ex.getReason().contains("already APPROVED"));
        assertEquals(BookingStatus.APPROVED, booking.getStatus());
        verify(bookingDao, never()).save(any());
    }

    @Test
    @DisplayName("400 for PENDING, unknown or missing status values")
    void rejectsInvalidStatusValues() {
        assertStatus(400, () -> bookingService.updateBookingStatus(5, "PENDING"));
        assertStatus(400, () -> bookingService.updateBookingStatus(5, "banana"));
        assertStatus(400, () -> bookingService.updateBookingStatus(5, null));
    }

    @Test
    @DisplayName("404 when the booking does not exist")
    void statusUpdateOfUnknownBooking() {
        when(bookingDao.findById(99)).thenReturn(Optional.empty());

        assertStatus(404, () -> bookingService.updateBookingStatus(99, "APPROVED"));
    }

    // ---------- deleteBookingById ----------

    @Test
    @DisplayName("Deleting an existing booking calls the DAO")
    void deletesExistingBooking() {
        when(bookingDao.existsById(7)).thenReturn(true);

        bookingService.deleteBookingById(7);

        verify(bookingDao).deleteById(7);
    }

    @Test
    @DisplayName("404 when deleting a booking that does not exist")
    void deleteUnknownBooking() {
        when(bookingDao.existsById(7)).thenReturn(false);

        assertStatus(404, () -> bookingService.deleteBookingById(7));
        verify(bookingDao, never()).deleteById(any());
    }
}
