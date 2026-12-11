package com.sahil.fooddelivery.config;

import com.sahil.fooddelivery.entity.Role;
import com.sahil.fooddelivery.entity.User;
import com.sahil.fooddelivery.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates an initial administrator account on startup, but only when both the
 * ADMIN_EMAIL and ADMIN_PASSWORD environment variables are provided. No
 * credentials are hard-coded, so nothing sensitive ships in the repository.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String email = System.getenv("ADMIN_EMAIL");
        String password = System.getenv("ADMIN_PASSWORD");

        if (email == null || password == null) {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not set; skipping admin seeding.");
            return;
        }
        if (userRepository.existsByEmail(email)) {
            log.info("Admin user {} already exists; skipping.", email);
            return;
        }
        User admin = new User("Administrator", email, passwordEncoder.encode(password), Role.ADMIN);
        userRepository.save(admin);
        log.info("Seeded admin user {}", email);
    }
}
