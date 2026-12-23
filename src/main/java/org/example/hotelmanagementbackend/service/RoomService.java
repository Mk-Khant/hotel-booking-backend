package org.example.hotelmanagementbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.BookingDao;
import org.example.hotelmanagementbackend.dao.RoomDao;
import org.example.hotelmanagementbackend.dto.RoomDetailsInfo;
import org.example.hotelmanagementbackend.entity.Room;
import org.example.hotelmanagementbackend.exception.RoomNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomDao roomDao;
    private final BookingDao bookingDao;

    @Transactional
    public String createRoom(String roomName, String roomDescription, double fees, int totalRooms, int maxGuests,
                             MultipartFile image) throws IOException {
        Room room = new Room(roomName, roomDescription, fees, totalRooms, maxGuests, toBytes(image));
        Room saved = roomDao.save(room);
        return "%s room successfully created! ".formatted(saved.getRoomName());
    }

    public List<RoomDetailsInfo> findAllRoomDetailsInfo() {
        return roomDao.findAllRoomsDetailsInfo();
    }

    public Room findRoomById(Integer id) {
        return roomDao.findById(id).orElseThrow(() -> new RoomNotFoundException(id));
    }

    public RoomDetailsInfo getRoomDetails(Integer id) {
        return RoomDetailsInfo.from(findRoomById(id));
    }

    @Transactional
    public RoomDetailsInfo updateRoom(Integer roomId, String roomName, String roomDescription,
                                      double fees, int totalRooms, int maxGuests, MultipartFile image) throws IOException {
        Room room = findRoomById(roomId);
        // အခန်းအရေအတွက် လျှော့မယ်ဆိုရင် ရှိပြီးသား booking တွေထက် မနည်းစေရ
        // Do not allow fewer rooms than the bookings that already overlap on the same dates
        if (totalRooms < room.getTotalRooms()) {
            int needed = maxConcurrentBookings(bookingDao.findActiveDates(roomId, LocalDate.now()));
            if (totalRooms < needed) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Cannot set the number of rooms to %d: up to %d bookings overlap on the same dates. Reject some bookings first or keep at least %d rooms."
                                .formatted(totalRooms, needed, needed));
            }
        }
        room.setRoomName(roomName);
        room.setRoomDescription(roomDescription);
        room.setFees(fees);
        room.setTotalRooms(totalRooms);
        room.setMaxGuests(maxGuests);
        if (image != null && !image.isEmpty()) {
            room.setImageBase64(image.getBytes());
        }
        return RoomDetailsInfo.from(roomDao.save(room));
    }

    @Transactional
    public void deleteRoomById(Integer id) {
        if (!roomDao.existsById(id)) {
            throw new RoomNotFoundException(id);
        }
        // အသက်ရှိနေတဲ့ booking ရှိရင် မဖျက်ခွင့်ပေးဘူး (guard: block deleting a room with active bookings)
        int active = bookingDao.findActiveDates(id, LocalDate.now()).size();
        if (active > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This room type has %d active booking(s) and cannot be deleted. Reject those bookings first or wait until the guests have checked out."
                            .formatted(active));
        }
        roomDao.deleteById(id);
    }

    public List<RoomDetailsInfo> searchRoomsByName(String roomName) {
        String keyword = roomName.toLowerCase();
        return roomDao.findAll().stream()
                .filter(room -> room.getRoomName() != null
                        && room.getRoomName().toLowerCase().contains(keyword))
                .map(RoomDetailsInfo::from)
                .collect(Collectors.toList());
    }

    // ရက်အလိုက် အခန်းကျန် ရှာ: အမျိုးအစားတစ်ခုချင်းစီမှာ availableRooms = စုစုပေါင်း - ရက်ထပ်တဲ့ booking
    // Availability search: availableRooms = total rooms - overlapping bookings (never below 0)
    @Transactional(readOnly = true)
    public List<RoomDetailsInfo> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, String roomName, Integer guests) {
        if (checkIn == null || checkOut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Please choose both a check-in and a check-out date");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-out date must be after check-in date");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Check-in date cannot be in the past");
        }

        Map<Integer, Long> booked = bookingDao.countOverlapsPerRoom(checkIn, checkOut);
        String keyword = roomName == null ? "" : roomName.trim().toLowerCase();

        return roomDao.findAll().stream()
                .filter(room -> keyword.isEmpty()
                        || (room.getRoomName() != null && room.getRoomName().toLowerCase().contains(keyword)))
                // ဧည့်သည်အရေအတွက်ကို မဆန့်တဲ့ အခန်းကို ဖယ် (skip rooms that cannot hold this many guests)
                .filter(room -> guests == null || room.getMaxGuests() >= guests)
                .map(room -> {
                    RoomDetailsInfo info = RoomDetailsInfo.from(room);
                    long left = room.getTotalRooms() - booked.getOrDefault(room.getId(), 0L);
                    info.setAvailableRooms((int) Math.max(0, left));
                    return info;
                })
                .collect(Collectors.toList());
    }

    public List<Room> getRoomsByCriteria(String roomType, String checkInDate, String checkOutDate) {
        LocalDate checkIn = parseDate(checkInDate);
        LocalDate checkOut = parseDate(checkOutDate);

        List<Room> rooms = roomDao.findAll();

        if (roomType != null && !roomType.isEmpty() && !roomType.equals("Room Type")) {
            rooms = rooms.stream()
                    .filter(room -> room.getRoomName().equalsIgnoreCase(roomType))
                    .collect(Collectors.toList());
        }

        if (checkIn != null && checkOut != null && !checkIn.isAfter(checkOut)) {
            rooms = rooms.stream()
                    .filter(room -> isRoomAvailable(room, checkIn, checkOut))
                    .collect(Collectors.toList());
        }
        return rooms;
    }

    // တစ်ရက်တည်းမှာ ထပ်နေတဲ့ booking အများဆုံး အရေအတွက် (the most bookings that overlap on one day)
    private int maxConcurrentBookings(List<Object[]> rows) {
        LocalDate today = LocalDate.now();
        int max = 0;
        for (Object[] a : rows) {
            LocalDate start = (LocalDate) a[0];
            LocalDate day = start.isBefore(today) ? today : start;
            int count = 0;
            for (Object[] b : rows) {
                LocalDate in = (LocalDate) b[0];
                LocalDate out = (LocalDate) b[1];
                // in <= day < out
                if (!in.isAfter(day) && out.isAfter(day)) {
                    count++;
                }
            }
            max = Math.max(max, count);
        }
        return max;
    }

    // image is optional: null when no file was uploaded
    private byte[] toBytes(MultipartFile file) throws IOException {
        return (file != null && !file.isEmpty()) ? file.getBytes() : null;
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isRoomAvailable(Room room, LocalDate checkIn, LocalDate checkOut) {
        return bookingDao.countOverlap(room.getId(), checkIn, checkOut) < room.getTotalRooms();
    }
}
