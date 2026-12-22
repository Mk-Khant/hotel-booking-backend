package org.example.hotelmanagementbackend.dto;

import org.example.hotelmanagementbackend.entity.User;

// Staff အကောင့်ရဲ့ အချက်အလက် (password မပါဘူး)
// Staff account info for the admin screen (never includes the password)
public record StaffInfo(Integer id, String username, String email, String phoneNumber, boolean enabled) {

    public static StaffInfo from(User user) {
        return new StaffInfo(user.getId(), user.getUsername(), user.getEmail(),
                user.getPhoneNumber(), user.isEnabled());
    }
}
