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
        // runner တစ်ခုလုံးကို transaction တစ်ခုထဲ ထည့်မယ်
        // Wrap the whole runner in one transaction
        return args -> tx.executeWithoutResult(status -> {
            Role customerRole = findOrCreateRole("ROLE_CUSTOMER");
            Role adminRole = findOrCreateRole("ROLE_ADMIN");

            createUserIfMissing("mary", "12345", "mary@gmail.com", customerRole);
            createUserIfMissing("admin", "admin@123", "admin@gmail.com", adminRole);
        });
    }

    // ရှိရင် ယူမယ်၊ မရှိမှ ဆောက်မယ် (get it, or create it)
    private Role findOrCreateRole(String name) {
        return roleDao.findByRoleName(name).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName(name);
            return roleDao.save(role);
        });
    }

    // user မရှိမှ ထည့်မယ် (only insert if missing)
    private void createUserIfMissing(String username, String rawPassword, String email, Role role) {
        if (userDao.existsByUsername(username)) {
            return;
        }
        User user = new User(username, passwordEncoder.encode(rawPassword), email, "22-11-44");
        user.addRole(role);
        userDao.save(user);
    }
}