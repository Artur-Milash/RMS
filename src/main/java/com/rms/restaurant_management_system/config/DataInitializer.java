package com.rms.restaurant_management_system.config;

import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("admin", "Default Admin", "admin123", UserRole.MANAGER);
        createIfMissing("waiter", "Default Waiter", "waiter123", UserRole.WAITER);
        createIfMissing("chef", "Default Chef", "chef123", UserRole.CHEF);
    }

    private void createIfMissing(String login, String fullName, String password, UserRole role) {
        if (userRepository.existsByLogin(login)) {
            return;
        }
        userRepository.save(User.builder()
                .login(login)
                .fullName(fullName)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .active(true)
                .build());
    }
}
