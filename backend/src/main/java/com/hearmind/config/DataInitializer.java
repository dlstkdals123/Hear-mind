package com.hearmind.config;

import com.hearmind.entity.User;
import com.hearmind.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("test@hearmind.com")) {
            User user = new User();
            user.setEmail("test@hearmind.com");
            user.setPasswordHash(passwordEncoder.encode("password123"));
            user.setName("테스트 상담사");
            user.setGender("남성");
            userRepository.save(user);
        }
    }
}
