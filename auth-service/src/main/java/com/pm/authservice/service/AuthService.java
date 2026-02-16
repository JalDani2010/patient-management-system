package com.pm.authservice.service;

import com.pm.authservice.dto.LoginRequestDTO;
import com.pm.authservice.dto.SignupRequestDTO;
import com.pm.authservice.dto.SignupResponseDTO;
import com.pm.authservice.model.User;
import com.pm.authservice.util.Jwtutil;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final Jwtutil jwtUtil;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder, Jwtutil jwtUtil) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public Optional<String> authenticate(LoginRequestDTO loginRequestDTO) {
        Optional<User> userOptional = userService.findByEmail(loginRequestDTO.getEmail());

        if (userOptional.isEmpty()) {
            return Optional.empty();
        }

        User user = userOptional.get();
        boolean passwordMatches = passwordEncoder.matches(loginRequestDTO.getPassword(), user.getPassword());

        if (!passwordMatches) {
            return Optional.empty();
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
        return Optional.of(token);
    }

    public Optional<SignupResponseDTO> signup(SignupRequestDTO signupRequestDTO) {

        Optional<User> existingUser = userService.findByEmail(signupRequestDTO.getEmail());
        if (existingUser.isPresent()) {
            return Optional.empty();
        }

        User newUser = new User();
        newUser.setEmail(signupRequestDTO.getEmail());

        String hashedPassword = passwordEncoder.encode(signupRequestDTO.getPassword());
        newUser.setPassword(hashedPassword);

        String role = signupRequestDTO.getRole();
        if (role == null || role.trim().isEmpty()) {
            role = "USER";
        }
        newUser.setRole(role);

        User savedUser = userService.save(newUser);
        return Optional.of(new SignupResponseDTO("User registered successfully", savedUser.getEmail()));
    }
    public boolean validateToken(String token) {
        try {
            jwtUtil.validateToken(token);
            return true;
        } catch (JwtException e){
            return false;
        }
    }
}
