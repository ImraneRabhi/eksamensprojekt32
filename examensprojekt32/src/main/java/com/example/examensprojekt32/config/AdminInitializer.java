package com.example.examensprojekt32.config;

import com.example.examensprojekt32.model.Admin;
import com.example.examensprojekt32.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AdminRepository adminRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminInitializer(AdminRepository adminRepository,
                            BCryptPasswordEncoder passwordEncoder,
                            @Value("${admin.username}") String adminUsername,
                            @Value("${admin.password}") String adminPassword) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (adminUsername.isBlank() || adminPassword.isBlank()) {
            log.warn("ADMIN_USERNAME eller ADMIN_PASSWORD er ikke sat. Der oprettes ingen admin.");
            return;
        }

        if (adminRepository.findByUsername(adminUsername).isEmpty()) {
            adminRepository.save(new Admin(adminUsername, passwordEncoder.encode(adminPassword)));
            log.info("Admin '{}' er oprettet.", adminUsername);
        }
    }
}