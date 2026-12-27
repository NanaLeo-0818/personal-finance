package com.example.personalfinance.service;

import com.example.personalfinance.entity.User;
import com.example.personalfinance.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    @Test
    void registrationStoresOnlyPasswordHash() {
        UserMapper mapper = mock(UserMapper.class);
        UserService service = new UserService(mapper);
        when(mapper.insert(any(User.class))).thenAnswer(call -> {
            User saved = call.getArgument(0);
            assertEquals("student01", saved.getUsername());
            assertNotEquals("password123", saved.getPasswordHash());
            assertTrue(new BCryptPasswordEncoder().matches("password123", saved.getPasswordHash()));
            return 1;
        });

        service.register(" student01 ", "password123", "password123");
        verify(mapper).insert(any(User.class));
    }

    @Test
    void loginRejectsWrongPassword() {
        UserMapper mapper = mock(UserMapper.class);
        UserService service = new UserService(mapper);
        User saved = new User();
        saved.setId(1L);
        saved.setUsername("student01");
        saved.setPasswordHash(new BCryptPasswordEncoder().encode("password123"));
        when(mapper.findByUsername("student01")).thenReturn(saved);

        assertEquals(saved, service.login("student01", "password123"));
        assertThrows(IllegalArgumentException.class,
                () -> service.login("student01", "wrong-password"));
    }
}
