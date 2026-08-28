package com.booking.config;

import com.booking.entity.Resource;
import com.booking.entity.User;
import com.booking.enums.Role;
import com.booking.repository.ResourceRepository;
import com.booking.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner initData(UserRepository userRepository,
                                      ResourceRepository resourceRepository,
                                      PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() == 0) {
                User admin = new User("admin", "admin@booking.com",
                        passwordEncoder.encode("admin123"), Role.ADMIN, "System Administrator");
                User user = new User("user", "user@booking.com",
                        passwordEncoder.encode("password123"), Role.USER, "Regular User");
                userRepository.saveAll(List.of(admin, user));
                log.info("Seeded default users: admin/admin123 (ADMIN), user/password123 (USER)");
            }

            if (resourceRepository.count() == 0) {
                List<Resource> resources = List.of(
                        new Resource("Conference Room A", "Large conference room with projector", "ROOM",
                                new BigDecimal("50.00"), true, 20),
                        new Resource("Toyota Camry 2023", "Comfortable sedan for business trips", "VEHICLE",
                                new BigDecimal("80.00"), true, 5),
                        new Resource("MacBook Pro 16", "High performance laptop", "EQUIPMENT",
                                new BigDecimal("15.00"), true, null),
                        new Resource("Meeting Room B", "Small meeting room for up to 8 people", "ROOM",
                                new BigDecimal("30.00"), true, 8)
                );
                resourceRepository.saveAll(resources);
                log.info("Seeded {} sample resources", resources.size());
            }
        };
    }
}
