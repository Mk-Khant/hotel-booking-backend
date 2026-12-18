package org.example.hotelmanagementbackend.config;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.RoleDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.entity.Role;
import org.example.hotelmanagementbackend.entity.User;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final UserDao userDao;
    private final RoleDao roleDao;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate tx;

    @Bean
    public ApplicationRunner seedData() {
        return args -> tx.executeWithoutResult(status -> {
            Role guestRole = findOrCreateRole("ROLE_GUEST");
            Role receptionistRole = findOrCreateRole("ROLE_RECEPTIONIST");
            Role adminRole = findOrCreateRole("ROLE_ADMIN");

            // Development စမ်းသပ် user တွေ (Phase 6 deploy မှာ ဖယ်ရမယ်)
            // Development-only users; we remove these before deploying in Phase 6
            createUserIfMissing("mary", "12345", "mary@gmail.com", guestRole);
            createUserIfMissing("reception", "reception@123", "reception@gmail.com", receptionistRole);
            createUserIfMissing("admin", "admin@123", "admin@gmail.com", adminRole);
        });
    }

    private Role findOrCreateRole(String name) {
        return roleDao.findByRoleName(name).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName(name);
            return roleDao.save(role);
        });
    }

    private void createUserIfMissing(String username, String rawPassword, String email, Role role) {
        if (userDao.existsByUsername(username)) {
            return;
        }
        User user = new User(username, passwordEncoder.encode(rawPassword), email, "22-11-44");
        user.addRole(role);
        userDao.save(user);
    }
}