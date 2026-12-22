package org.example.hotelmanagementbackend.dao;

import org.example.hotelmanagementbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserDao extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    // role နာမည်နဲ့ user တွေ ရှာ (users that have the given role)
    List<User> findByRoles_RoleNameOrderByUsernameAsc(String roleName);
}
