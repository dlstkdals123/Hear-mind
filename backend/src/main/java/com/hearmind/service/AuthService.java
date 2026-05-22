package com.hearmind.service;

import com.hearmind.dto.auth.CheckEmailResponse;
import com.hearmind.dto.auth.LoginResponse;
import com.hearmind.dto.auth.RegisterResponse;
import com.hearmind.dto.auth.UserSummaryDto;
import com.hearmind.entity.User;
import com.hearmind.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        String token = UUID.randomUUID().toString();
        user.setAccessToken(token);
        userRepository.save(user);

        return buildAuthResponse(user, token);
    }

    public RegisterResponse register(String email, String password, String name, String gender) {
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setName(name);
        user.setGender(normalizeGender(gender));
        userRepository.save(user);

        return new RegisterResponse("Registration successful");
    }

    public CheckEmailResponse checkEmail(String email) {
        if (userRepository.existsByEmail(email)) {
            return new CheckEmailResponse(false, "이미 사용 중인 이메일입니다.");
        }
        return new CheckEmailResponse(true, null);
    }

    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }

    public User getUserByToken(String token) {
        return userRepository.findByAccessToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token"));
    }

    private LoginResponse buildAuthResponse(User user, String token) {
        UserSummaryDto userDto = new UserSummaryDto(user.getId(), user.getName(), user.getEmail());
        return new LoginResponse("Login successful", userDto, token, "bearer");
    }

    private String normalizeGender(String gender) {
        if (gender == null) return "";
        return switch (gender.toUpperCase()) {
            case "M", "MALE", "남", "남성" -> "남성";
            case "F", "FEMALE", "여", "여성" -> "여성";
            default -> gender;
        };
    }
}
