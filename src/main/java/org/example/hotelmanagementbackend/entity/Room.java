package org.example.hotelmanagementbackend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String roomName;
    @Column(columnDefinition = "text")
    private String roomDescription;
    private double fees;
    private byte[] imageBase64;

    // how many rooms of this type the hotel has
    @Column(name = "total_rooms", nullable = false)
    private int totalRooms = 10;

    @Column(name = "max_guests", nullable = false)
    private int maxGuests = 2;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = true)
    private User user;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Booking> bookings = new ArrayList<>();

    public Room() {}

    public Room(String roomName, String roomDescription, double fees, int totalRooms, int maxGuests, byte[] imageBase64) {
        this.roomName = roomName;
        this.roomDescription = roomDescription;
        this.fees = fees;
        this.totalRooms = totalRooms;
        this.maxGuests = maxGuests;
        this.imageBase64 = imageBase64;
    }

    public void addBooking(Booking booking) {
        bookings.add(booking);
        booking.setRoom(this);
    }
}
