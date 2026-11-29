package com.election.authservice.config;

import com.election.authservice.entity.AccountStatus;
import com.election.authservice.entity.Role;
import com.election.authservice.entity.User;
import com.election.authservice.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        String adminUsername = "electionadmin";
        if (!userRepository.existsByUsername(adminUsername)) {
            String rawPassword = "Admin@12345";

            User admin = new User();
            admin.setUsername(adminUsername);
            admin.setEmail("admin@civicvote.gov");
            admin.setPassword(passwordEncoder.encode(rawPassword));
            admin.setRole(Role.ADMIN);
            admin.setAccountStatus(AccountStatus.VERIFIED);
            admin.setVoterIdNumber(null);
            admin.setVoterIdDocumentPath(null);
            admin.setGovtIdDocumentPath(null);

            userRepository.save(admin);

            System.out.println("=======================================================");
            System.out.println("   SEEDED INITIAL ADMIN ACCOUNT");
            System.out.println("   Username: " + adminUsername);
            System.out.println("   Password: " + rawPassword);
            System.out.println("=======================================================");
        }
    }

    private String generateSecurePassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder("AdminPass_");
        for (int i = 0; i < 12; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
