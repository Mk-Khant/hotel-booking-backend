package org.example.hotelmanagementbackend.service;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.RoleDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.dto.StaffInfo;
import org.example.hotelmanagementbackend.entity.User;
import org.example.hotelmanagementbackend.exception.UserNameAlreadyExistException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Admin က Receptionist အကောင့်တွေ စီမံခန့်ခွဲဖို့ (admin manages receptionist accounts)
@Service
@RequiredArgsConstructor
public class StaffService {

    private static final String RECEPTIONIST = "ROLE_RECEPTIONIST";

    private final UserDao userDao;
    private final RoleDao roleDao;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public StaffInfo createReceptionist(String username, String password, String email, String phoneNumber) {
        if (userDao.existsByUsername(username)) {
            throw new UserNameAlreadyExistException(username);
        }
        var role = roleDao.findByRoleName(RECEPTIONIST)
                .orElseThrow(() -> new IllegalStateException("ROLE_RECEPTIONIST is missing; run the Flyway migrations"));

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);
        user.addRole(role);
        return StaffInfo.from(userDao.save(user));
    }

    @Transactional(readOnly = true)
    public List<StaffInfo> listReceptionists() {
        return userDao.findByRoles_RoleNameOrderByUsernameAsc(RECEPTIONIST).stream()
                .map(StaffInfo::from)
                .toList();
    }

    @Transactional
    public StaffInfo setEnabled(Integer id, boolean enabled) {
        User user = userDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Staff account not found with id: " + id));
        // Receptionist ကိုပဲ ပြောင်းခွင့်ရှိ (admin ကိုယ်တိုင်၊ guest တွေကို မထိ)
        boolean isReceptionist = user.getRoles().stream()
                .anyMatch(r -> RECEPTIONIST.equals(r.getRoleName()));
        if (!isReceptionist) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Staff account not found with id: " + id);
        }
        user.setEnabled(enabled);
        return StaffInfo.from(user);
    }
}
