package com.voting.config;

import com.voting.model.AppUser;
import com.voting.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Configuration
public class DataInitializer {

    @Bean
    public ApplicationRunner seedDefaultAdmin(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin.username:}") String adminUsername,
            @Value("${app.security.admin.password:}") String adminPassword
    ) {
        return args -> {
            if (!StringUtils.hasText(adminUsername) || !StringUtils.hasText(adminPassword)) {
                return;
            }
            String normalizedUsername = adminUsername.trim().toLowerCase(Locale.ROOT);
            if (!appUserRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
                AppUser admin = new AppUser(
                        normalizedUsername,
                        passwordEncoder.encode(adminPassword),
                        "ADMIN",
                        OffsetDateTime.now(ZoneOffset.UTC)
                );
                appUserRepository.save(admin);
            }
        };
    }
}
