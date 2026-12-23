package org.example.hotelmanagementbackend.service;

import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dto.RoomDetailsInfo;
import org.example.hotelmanagementbackend.entity.Room;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomDao roomDao;
    @Mock
    private BookingDao bookingDao;

    @InjectMocks
    private RoomService roomService;

    private final LocalDate checkIn = LocalDate.now().plusDays(10);
    private final LocalDate checkOut = checkIn.plusDays(2);

    // ---------- helpers ----------

    private Room room(int id, String name, int totalRooms, int maxGuests) {
        Room room = new Room(name, "description", 100, totalRooms, maxGuests, null);
        ReflectionTestUtils.setField(room, "id", id);
        return room;
    }

    private void assertStatus(int expected, org.junit.jupiter.api.function.Executable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action);
        assertEquals(expected, ex.getStatusCode().value());
    }

    // ရက်ထပ်နေတဲ့ booking တစ်ခုချင်းစီရဲ့ [checkIn, checkOut] row (one row per active booking)
    private List<Object[]> activeBookings(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> new Object[]{checkIn, checkOut})
                .toList();
    }

    // ---------- findAvailableRooms ----------

    @Test
    @DisplayName("availableRooms = total rooms - overlapping bookings")
    void calculatesAvailableRooms() {
        Room single = room(1, "Single Room", 2, 1);
        Room family = room(2, "Family Room", 5, 4);
        when(roomDao.findAll()).thenReturn(List.of(single, family));
        when(bookingDao.countOverlapsPerRoom(checkIn, checkOut)).thenReturn(Map.of(1, 2L, 2, 1L));

        List<RoomDetailsInfo> result = roomService.findAvailableRooms(checkIn, checkOut, null, null);

        assertEquals(2, result.size());
        assertEquals(0, result.get(0).getAvailableRooms());   // Single: 2 - 2
        assertEquals(4, result.get(1).getAvailableRooms());   // Family: 5 - 1
    }

    @Test
    @DisplayName("availableRooms never goes below 0")
    void availableRoomsIsNeverNegative() {
        Room single = room(1, "Single Room", 2, 1);
        when(roomDao.findAll()).thenReturn(List.of(single));
        when(bookingDao.countOverlapsPerRoom(checkIn, checkOut)).thenReturn(Map.of(1, 5L));

        List<RoomDetailsInfo> result = roomService.findAvailableRooms(checkIn, checkOut, null, null);

        assertEquals(0, result.get(0).getAvailableRooms());
    }

    @Test
    @DisplayName("Rooms that cannot hold the requested guests are left out")
    void filtersByGuests() {
        Room single = room(1, "Single Room", 2, 1);
        Room family = room(2, "Family Room", 5, 4);
        when(roomDao.findAll()).thenReturn(List.of(single, family));
        when(bookingDao.countOverlapsPerRoom(checkIn, checkOut)).thenReturn(Map.of());

        List<RoomDetailsInfo> result = roomService.findAvailableRooms(checkIn, checkOut, null, 3);

        assertEquals(1, result.size());
        assertEquals("Family Room", result.get(0).getRoomName());
    }

    @Test
    @DisplayName("The room name filter is case-insensitive and matches part of the name")
    void filtersByRoomName() {
        Room single = room(1, "Single Room", 2, 1);
        Room family = room(2, "Family Room", 5, 4);
        when(roomDao.findAll()).thenReturn(List.of(single, family));
        when(bookingDao.countOverlapsPerRoom(checkIn, checkOut)).thenReturn(Map.of());

        List<RoomDetailsInfo> result = roomService.findAvailableRooms(checkIn, checkOut, "FAM", null);

        assertEquals(1, result.size());
        assertEquals("Family Room", result.get(0).getRoomName());
    }

    @Test
    @DisplayName("400 for missing, reversed or past dates")
    void validatesSearchDates() {
        assertStatus(400, () -> roomService.findAvailableRooms(null, checkOut, null, null));
        assertStatus(400, () -> roomService.findAvailableRooms(checkIn, null, null, null));
        assertStatus(400, () -> roomService.findAvailableRooms(checkIn, checkIn, null, null));
        assertStatus(400, () -> roomService.findAvailableRooms(checkOut, checkIn, null, null));
        assertStatus(400, () -> roomService.findAvailableRooms(
                LocalDate.now().minusDays(1), checkOut, null, null));
    }

    // ---------- deleteRoomById (guard) ----------

    @Test
    @DisplayName("409 when deleting a room type that still has active bookings")
    void cannotDeleteRoomWithActiveBookings() {
        when(roomDao.existsById(1)).thenReturn(true);
        when(bookingDao.findActiveDates(eq(1), any(LocalDate.class))).thenReturn(activeBookings(2));

        assertStatus(409, () -> roomService.deleteRoomById(1));
        verify(roomDao, never()).deleteById(anyInt());
    }

    @Test
    @DisplayName("A room type without active bookings can be deleted")
    void deletesRoomWithoutActiveBookings() {
        when(roomDao.existsById(1)).thenReturn(true);
        when(bookingDao.findActiveDates(eq(1), any(LocalDate.class))).thenReturn(List.of());

        roomService.deleteRoomById(1);

        verify(roomDao).deleteById(1);
    }

    @Test
    @DisplayName("404 when deleting a room that does not exist")
    void deleteUnknownRoom() {
        when(roomDao.existsById(1)).thenReturn(false);

        assertStatus(404, () -> roomService.deleteRoomById(1));
    }

    // ---------- updateRoom (room count guard) ----------

    @Test
    @DisplayName("409 when lowering the room count below the bookings that overlap")
    void cannotLowerRoomCountBelowOverlappingBookings() {
        Room room = room(1, "Single Room", 5, 2);
        when(roomDao.findById(1)).thenReturn(java.util.Optional.of(room));
        when(bookingDao.findActiveDates(eq(1), any(LocalDate.class))).thenReturn(activeBookings(3));

        assertStatus(409, () -> roomService.updateRoom(1, "Single Room", "d", 100, 2, 2, null));

        assertEquals(5, room.getTotalRooms());
        verify(roomDao, never()).save(any());
    }

    @Test
    @DisplayName("The room count can be lowered when enough rooms remain")
    void canLowerRoomCountWhenEnoughRoomsRemain() throws Exception {
        Room room = room(1, "Single Room", 5, 2);
        when(roomDao.findById(1)).thenReturn(java.util.Optional.of(room));
        when(bookingDao.findActiveDates(eq(1), any(LocalDate.class))).thenReturn(activeBookings(2));
        when(roomDao.save(room)).thenReturn(room);

        RoomDetailsInfo updated = roomService.updateRoom(1, "Single Room", "d", 120, 2, 3, null);

        assertEquals(2, updated.getTotalRooms());
        assertEquals(3, updated.getMaxGuests());
        assertTrue(updated.getFees() == 120);
    }

    @Test
    @DisplayName("Raising the room count needs no booking check")
    void canRaiseRoomCountFreely() throws Exception {
        Room room = room(1, "Single Room", 5, 2);
        when(roomDao.findById(1)).thenReturn(java.util.Optional.of(room));
        when(roomDao.save(room)).thenReturn(room);

        RoomDetailsInfo updated = roomService.updateRoom(1, "Single Room", "d", 100, 8, 2, null);

        assertEquals(8, updated.getTotalRooms());
        verify(bookingDao, never()).findActiveDates(anyInt(), any(LocalDate.class));
    }
}
