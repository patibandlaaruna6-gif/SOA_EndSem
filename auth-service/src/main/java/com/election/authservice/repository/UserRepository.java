package com.election.authservice.repository;

import com.election.authservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByVoterIdNumber(String voterIdNumber);
    boolean existsByRole(com.election.authservice.entity.Role role);
    Optional<User> findByVoterIdNumber(String voterIdNumber);
    java.util.List<User> findByAccountStatus(com.election.authservice.entity.AccountStatus accountStatus);
}
