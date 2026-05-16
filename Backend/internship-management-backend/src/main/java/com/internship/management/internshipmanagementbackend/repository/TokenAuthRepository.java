package com.internship.management.internshipmanagementbackend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.internship.management.internshipmanagementbackend.model.Token_Auth;

public interface TokenAuthRepository extends JpaRepository<Token_Auth, Long> {

	Optional<Token_Auth> findByTokenHash(String tokenHash);

	Optional<Token_Auth> findBySupervisorAccessTokenHash(String supervisorAccessTokenHash);

	Optional<Token_Auth> findByApplicationApplicationId(Long applicationId);
}
