package com.election.authservice.config;

import com.election.authservice.entity.AccountStatus;
import com.election.authservice.entity.Role;
import com.election.authservice.entity.User;
import com.election.authservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminSeederTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminSeeder adminSeeder;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        adminSeeder = new AdminSeeder(userRepository, passwordEncoder);
        when(passwordEncoder.encode(any())).thenReturn("hashedPassword123");
    }

    @Test
    void testRun_WhenNoAdminExists_SeedsAdminAccount() throws Exception {
        when(userRepository.existsByUsername("electionadmin")).thenReturn(false);

        adminSeeder.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(1)).save(captor.capture());

        User seededUser = captor.getValue();
        assertEquals("electionadmin", seededUser.getUsername());
        assertEquals("admin@civicvote.gov", seededUser.getEmail());
        assertEquals(Role.ADMIN, seededUser.getRole());
        assertEquals(AccountStatus.VERIFIED, seededUser.getAccountStatus());
        assertNull(seededUser.getVoterIdNumber());
        assertEquals("hashedPassword123", seededUser.getPassword());
    }

    @Test
    void testRun_WhenAdminAlreadyExists_DoesNotCreateDuplicate() throws Exception {
        when(userRepository.existsByUsername("electionadmin")).thenReturn(true);

        adminSeeder.run();

        verify(userRepository, never()).save(any());
    }
}
