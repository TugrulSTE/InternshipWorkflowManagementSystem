package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Admin;
import com.internship.management.internshipmanagementbackend.model.Coordinator;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.RefreshTokenRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

import jakarta.servlet.http.Cookie;

@SpringBootTest
class AuthControllerIntegrationTest {

	private static final String PASSWORD = "secret123";

	private MockMvc mockMvc;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Autowired
	private AssessmentRepository assessmentRepository;

	@Autowired
	private InternshipApplicationRepository applicationRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
			.apply(springSecurity())
			.build();
	}

	@AfterEach
	void cleanUp() {
		refreshTokenRepository.deleteAll();
		assessmentRepository.deleteAll();
		applicationRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void loginStudentWithRememberMeReturnsAccessTokenAndPersistentRefreshCookie() throws Exception {
		createStudent("student@cs.hacettepe.edu.tr", true, true);

		MvcResult result = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@cs.hacettepe.edu.tr", PASSWORD, "STUDENT", true)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").isString())
			.andExpect(jsonPath("$.user.email").value("student@cs.hacettepe.edu.tr"))
			.andExpect(jsonPath("$.user.studentNo").value("22000001"))
			.andExpect(jsonPath("$.user.role").value("STUDENT"))
			.andExpect(jsonPath("$.user.eligibleForInternship").value(true))
			.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=")))
			.andReturn();

		String accessToken = accessTokenFrom(result);
		mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("STUDENT"))
			.andExpect(jsonPath("$.studentNo").value("22000001"));
	}

	@Test
	void loginWithoutRememberMeUsesSessionRefreshCookie() throws Exception {
		createCoordinator();

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("coordinator@cs.hacettepe.edu.tr", PASSWORD, "COORDINATOR", false)))
			.andExpect(status().isOk())
			.andExpect(cookie().exists("refresh_token"))
			.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Max-Age="))))
			.andExpect(jsonPath("$.user.role").value("COORDINATOR"));
	}

	@Test
	void wrongPasswordReturnsUnauthorized() throws Exception {
		createStudent("student@cs.hacettepe.edu.tr", true, true);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@cs.hacettepe.edu.tr", "wrongpass", "STUDENT", false)))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Invalid email or password."));
	}

	@Test
	void wrongSelectedRoleReturnsForbiddenWithClearMessage() throws Exception {
		createStudent("student@cs.hacettepe.edu.tr", true, true);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@cs.hacettepe.edu.tr", PASSWORD, "ADMIN", false)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message").value("Selected role does not match this account."));
	}

	@Test
	void invalidEmailDomainReturnsUnauthorized() throws Exception {
		createStudent("student@example.com", true, true);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@example.com", PASSWORD, "STUDENT", false)))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Invalid email or password."));
	}

	@Test
	void inactiveAccountReturnsForbidden() throws Exception {
		createStudent("student@cs.hacettepe.edu.tr", false, true);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@cs.hacettepe.edu.tr", PASSWORD, "STUDENT", false)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message").value("Account is inactive."));
	}

	@Test
	void ineligibleStudentReturnsForbidden() throws Exception {
		createStudent("student@cs.hacettepe.edu.tr", true, false);

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("student@cs.hacettepe.edu.tr", PASSWORD, "STUDENT", false)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.message").value("Student is not eligible for internship login."));
	}

	@Test
	void refreshRotatesCookieAndLogoutRevokesIt() throws Exception {
		createAdmin();

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody("admin@cs.hacettepe.edu.tr", PASSWORD, "ADMIN", true)))
			.andExpect(status().isOk())
			.andReturn();

		String refreshToken = refreshTokenFrom(loginResult);
		MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
				.cookie(new Cookie("refresh_token", refreshToken)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.user.role").value("ADMIN"))
			.andReturn();

		assertThat(refreshTokenRepository.count()).isEqualTo(2);

		String rotatedRefreshToken = refreshTokenFrom(refreshResult);
		mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("refresh_token", rotatedRefreshToken)))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));

		mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", rotatedRefreshToken)))
			.andExpect(status().isUnauthorized());
	}

	private void createStudent(String email, boolean active, boolean eligible) {
		Student student = new Student();
		fillUserFields(student, email, active);
		student.setStudentNo("22000001");
		student.setDepartment("Computer Engineering");
		student.setYearOfEnrollment(2023);
		student.setEligibleForInternship(eligible);
		userRepository.save(student);
	}

	private void createCoordinator() {
		Coordinator coordinator = new Coordinator();
		fillUserFields(coordinator, "coordinator@cs.hacettepe.edu.tr", true);
		coordinator.setAcademicTitle("Dr.");
		userRepository.save(coordinator);
	}

	private void createAdmin() {
		Admin admin = new Admin();
		fillUserFields(admin, "admin@cs.hacettepe.edu.tr", true);
		userRepository.save(admin);
	}

	private void fillUserFields(User user, String email, boolean active) {
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(PASSWORD));
		user.setFirstName("Test");
		user.setLastName("User");
		user.setActive(active);
	}

	private String loginBody(String email, String password, String selectedRole, boolean rememberMe) {
		return """
			{
			  "email": "%s",
			  "password": "%s",
			  "selectedRole": "%s",
			  "rememberMe": %s
			}
			""".formatted(email, password, selectedRole, rememberMe);
	}

	private String refreshTokenFrom(MvcResult result) {
		String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
		assertThat(setCookie).contains("refresh_token=");
		String withoutName = setCookie.substring(setCookie.indexOf("refresh_token=") + "refresh_token=".length());
		int separator = withoutName.indexOf(';');
		return separator >= 0 ? withoutName.substring(0, separator) : withoutName;
	}

	private String accessTokenFrom(MvcResult result) throws Exception {
		String body = result.getResponse().getContentAsString();
		java.util.regex.Matcher matcher = java.util.regex.Pattern
			.compile("\"accessToken\"\\s*:\\s*\"([^\"]*)\"")
			.matcher(body);
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}
}
