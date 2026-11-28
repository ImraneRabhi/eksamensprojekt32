package com.example.examensprojekt32.service;

import com.example.examensprojekt32.model.Admin;
import com.example.examensprojekt32.repository.AdminRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminServiceTest {

    private AdminRepository adminRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private AdminService adminService;

    @BeforeEach
    void setUp() {
        adminRepository = mock(AdminRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        adminService = new AdminService(adminRepository, passwordEncoder);
    }

    @Test
    void login_medKorrektKode_returnererAdmin() {
        Admin admin = new Admin("admin", passwordEncoder.encode("hemmelig"));
        when(adminRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        Admin result = adminService.login("admin", "hemmelig");

        assertEquals("admin", result.getUsername());
    }

    @Test
    void login_medForkertKode_kasterFejl() {
        Admin admin = new Admin("admin", passwordEncoder.encode("hemmelig"));
        when(adminRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        IllegalArgumentException fejl = assertThrows(IllegalArgumentException.class,
                () -> adminService.login("admin", "forkert"));

        assertEquals("Forkert brugernavn eller adgangskode.", fejl.getMessage());
    }

    @Test
    void login_medUkendtBrugernavn_kasterFejl() {
        when(adminRepository.findByUsername("findesikke")).thenReturn(Optional.empty());

        IllegalArgumentException fejl = assertThrows(IllegalArgumentException.class,
                () -> adminService.login("findesikke", "hemmelig"));

        assertEquals("Forkert brugernavn eller adgangskode.", fejl.getMessage());
    }
}