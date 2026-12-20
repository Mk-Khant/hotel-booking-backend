package org.example.hotelmanagementbackend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String customerName;
    private String roomName;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private byte[] imageBase64;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "rooms_id", nullable = false)
    private Room room;

    // စာသားအတိုင်း (PENDING ...) DB ထဲသိမ်း (stored as text, not as a number)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    public Booking(){}

    public Booking(String customerName, String roomName, LocalDate checkInDate, LocalDate checkOutDate, byte[] imageBase64, BookingStatus status) {
        this.customerName = customerName;
        this.roomName = roomName;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.imageBase64 = imageBase64;
        this.status = status;
    }
}
