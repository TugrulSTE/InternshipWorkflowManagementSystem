package com.internship.management.internshipmanagementbackend.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "token_auths")
public class Token_Auth {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "token_id")
	private Long tokenId;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id", nullable = false, unique = true)
	private Internship_Application application;

	@Column(name = "token_hash", nullable = false, unique = true, length = 128)
	private String tokenHash;

	@Column(name = "issued_at", nullable = false)
	private Instant issuedAt;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "is_used", nullable = false)
	private boolean used;

	@Column(name = "otp_code", nullable = false, length = 8)
	private String otpCode;

	@Column(name = "otp_expires_at")
	private Instant otpExpiresAt;

	@Column(name = "verified_at")
	private Instant verifiedAt;

	@Column(name = "supervisor_access_token_hash", length = 128)
	private String supervisorAccessTokenHash;

	@Column(name = "supervisor_access_token_expires_at")
	private Instant supervisorAccessTokenExpiresAt;
}
