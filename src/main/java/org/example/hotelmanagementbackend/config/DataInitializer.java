package org.example.hotelmanagementbackend.config;

import lombok.RequiredArgsConstructor;
import org.example.hotelmanagementbackend.dao.RoleDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.entity.Role;
import org.example.hotelmanagementbackend.entity.User;
import org.springframework.beans.factory.annotation.Value;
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
    public ApplicationRunner seedData(
            @Value("${app.seed.enabled}") boolean seedEnabled,
            @Value("${app.seed.guest-password}") String guestPassword,
            @Value("${app.seed.reception-password}") String receptionPassword,
            @Value("${app.seed.admin-password}") String adminPassword) {
        return args -> tx.executeWithoutResult(status -> {
            Role guestRole = findOrCreateRole("ROLE_GUEST");
            Role receptionistRole = findOrCreateRole("ROLE_RECEPTIONIST");
            Role adminRole = findOrCreateRole("ROLE_ADMIN");

            // Demo accounts. Passwords come from environment variables; the defaults are for local development only
            if (!seedEnabled) {
                return;
            }
            createUserIfMissing("mary", guestPassword, "mary@gmail.com", guestRole);
            createUserIfMissing("reception", receptionPassword, "reception@gmail.com", receptionistRole);
            createUserIfMissing("admin", adminPassword, "admin@gmail.com", adminRole);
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