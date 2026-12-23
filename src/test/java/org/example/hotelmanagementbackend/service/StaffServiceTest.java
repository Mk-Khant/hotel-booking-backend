package org.example.hotelmanagementbackend.service;

import org.example.hotelmanagementbackend.dao.RoleDao;
import org.example.hotelmanagementbackend.dao.UserDao;
import org.example.hotelmanagementbackend.dto.StaffInfo;
import org.example.hotelmanagementbackend.entity.Role;
import org.example.hotelmanagementbackend.entity.User;
import org.example.hotelmanagementbackend.exception.UserNameAlreadyExistException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {

    @Mock
    private UserDao userDao;
    @Mock
    private RoleDao roleDao;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private StaffService staffService;

    private Role role(String name) {
        Role role = new Role();
        role.setRoleName(name);
        return role;
    }

    private User userWithRole(int id, String username, String roleName) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setUsername(username);
        user.addRole(role(roleName));
        return user;
    }

    @Test
    @DisplayName("A receptionist is created with ROLE_RECEPTIONIST and a hashed password")
    void createsReceptionist() {
        when(userDao.existsByUsername("reception2")).thenReturn(false);
        when(roleDao.findByRoleName("ROLE_RECEPTIONIST")).thenReturn(Optional.of(role("ROLE_RECEPTIONIST")));
        when(passwordEncoder.encode("Abcd123$")).thenReturn("HASHED");
        when(userDao.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StaffInfo info = staffService.createReceptionist("reception2", "Abcd123$", "r2@hotel.com", "090");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userDao).save(saved.capture());
        assertEquals("HASHED", saved.getValue().getPassword());   // plain password is never stored
        assertEquals(1, saved.getValue().getRoles().size());
        assertEquals("ROLE_RECEPTIONIST", saved.getValue().getRoles().iterator().next().getRoleName());
        assertEquals("reception2", info.username());
        assertTrue(info.enabled());
    }

    @Test
    @DisplayName("Creating a receptionist with an existing username fails")
    void rejectsDuplicateUsername() {
        when(userDao.existsByUsername("reception")).thenReturn(true);

        assertThrows(UserNameAlreadyExistException.class,
                () -> staffService.createReceptionist("reception", "Abcd123$", "a@b.com", "1"));
        verify(userDao, never()).save(any());
    }

    @Test
    @DisplayName("A receptionist can be disabled and enabled again")
    void disablesAndEnablesReceptionist() {
        User receptionist = userWithRole(3, "reception", "ROLE_RECEPTIONIST");
        when(userDao.findById(3)).thenReturn(Optional.of(receptionist));

        StaffInfo disabled = staffService.setEnabled(3, false);
        assertFalse(disabled.enabled());
        assertFalse(receptionist.isEnabled());

        StaffInfo enabled = staffService.setEnabled(3, true);
        assertTrue(enabled.enabled());
    }

    @Test
    @DisplayName("404 when the account is not a receptionist (a guest or the admin is untouchable)")
    void cannotDisableNonReceptionist() {
        User guest = userWithRole(4, "mary", "ROLE_GUEST");
        when(userDao.findById(4)).thenReturn(Optional.of(guest));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> staffService.setEnabled(4, false));

        assertEquals(404, ex.getStatusCode().value());
        assertTrue(guest.isEnabled());
    }

    @Test
    @DisplayName("404 when the account does not exist")
    void unknownAccount() {
        when(userDao.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> staffService.setEnabled(99, false));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("The list contains one entry per receptionist, without passwords")
    void listsReceptionists() {
        User a = userWithRole(3, "reception", "ROLE_RECEPTIONIST");
        User b = userWithRole(9, "reception2", "ROLE_RECEPTIONIST");
        when(userDao.findByRoles_RoleNameOrderByUsernameAsc("ROLE_RECEPTIONIST")).thenReturn(List.of(a, b));

        List<StaffInfo> result = staffService.listReceptionists();

        assertEquals(2, result.size());
        assertEquals("reception", result.get(0).username());
        assertEquals("reception2", result.get(1).username());
    }
}
