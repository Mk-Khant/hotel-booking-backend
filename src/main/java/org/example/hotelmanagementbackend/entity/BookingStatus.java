package org.example.hotelmanagementbackend.entity;

// Booking ရဲ့ အခြေအနေ ၃ မျိုးပဲ ရှိနိုင်တယ် (a booking can only be in one of these 3 states)
public enum BookingStatus {
    PENDING,    // စောင့်ဆိုင်းနေ (waiting for staff)
    APPROVED,   // အတည်ပြုပြီး
    REJECTED    // ပယ်ချပြီး (အခန်းကို ပြန်လွှတ်ပေး)
}
