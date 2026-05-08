package com.internship.management.internshipmanagementbackend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.internship.management.internshipmanagementbackend.model.Faq;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.FaqRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.RefreshTokenRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

@SpringBootTest
class FaqControllerIntegrationTest {

	/*
	 * Integration tests for the FAQ API.
	 * These tests start the Spring context, use MockMvc, check JWT security rules,
	 * and verify that admin-only create/update/delete behavior works.
	 */
	private static final String PASSWORD = "secret123";

	private MockMvc mockMvc;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RefreshTokenRepository refreshTokenRepository;

	@Autowired
	private FaqRepository faqRepository;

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
		cleanUp();
	}

	@AfterEach
	void cleanUp() {
		refreshTokenRepository.deleteAll();
		assessmentRepository.deleteAll();
		applicationRepository.deleteAll();
		faqRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void anonymousUserCannotListFaqs() throws Exception {
		mockMvc.perform(get("/api/faqs"))
			.andExpect(status().isForbidden());
	}

	@Test
	void loggedInStudentCanListFaqs() throws Exception {
		createFaq("Question?", "A long answer.");
		String token = login(createStudent("student@cs.hacettepe.edu.tr"), "STUDENT");

		mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].question").value("Question?"));
	}

	@Test
	void loggedInStudentCanListMultipleFaqs() throws Exception {
		createFaq("First question?", "First answer.");
		createFaq("Second question?", "Second answer.");
		createFaq("Third question?", "Third answer.");
		String token = login(createStudent("student@cs.hacettepe.edu.tr"), "STUDENT");

		mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(3))
			.andExpect(jsonPath("$[0].question").value("First question?"))
			.andExpect(jsonPath("$[1].question").value("Second question?"))
			.andExpect(jsonPath("$[2].question").value("Third question?"));
	}

	@Test
	void loggedInStudentCanListEmptyFaqsList() throws Exception {
		String token = login(createStudent("student@cs.hacettepe.edu.tr"), "STUDENT");

		mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void loggedInAdminCanListFaqs() throws Exception {
		createFaq("Question?", "A long answer.");
		String token = login(createAdmin("admin@cs.hacettepe.edu.tr"), "ADMIN");

		mockMvc.perform(get("/api/faqs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].question").value("Question?"))
			.andExpect(jsonPath("$[0].answer").value("A long answer."));
	}

	@Test
	void studentCannotCreateUpdateOrDeleteFaqs() throws Exception {
		Faq faq = createFaq("Question?", "A long answer.");
		String token = login(createStudent("student@cs.hacettepe.edu.tr"), "STUDENT");

		mockMvc.perform(post("/api/faqs")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(faqBody("New question?", "A different long answer.")))
			.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/faqs/" + faq.getId())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(faqBody("Updated question?", "An updated long answer.")))
			.andExpect(status().isForbidden());

		mockMvc.perform(delete("/api/faqs/" + faq.getId())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isForbidden());
	}

	@Test
	void adminCanCreateUpdateAndDeleteFaqs() throws Exception {
		String token = login(createAdmin("admin@cs.hacettepe.edu.tr"), "ADMIN");

		MvcResult createResult = mockMvc.perform(post("/api/faqs")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(faqBody("New question?", "A different long answer.")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.question").value("New question?"))
			.andReturn();

		Long faqId = Long.valueOf(jsonValue(createResult, "id"));
		mockMvc.perform(put("/api/faqs/" + faqId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(faqBody("Updated question?", "An updated long answer.")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.answer").value("An updated long answer."));

		mockMvc.perform(delete("/api/faqs/" + faqId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.message").value("FAQ deleted successfully."));

		assertThat(faqRepository.findById(faqId)).isEmpty();
	}

	private Faq createFaq(String question, String answer) {
		Faq faq = new Faq();
		faq.setQuestion(question);
		faq.setAnswer(answer);
		return faqRepository.save(faq);
	}

	private Student createStudent(String email) {
		Student student = new Student();
		fillUserFields(student, email);
		student.setStudentNo(email.substring(0, email.indexOf('@')));
		student.setDepartment("Computer Engineering");
		student.setYearOfEnrollment(2023);
		student.setEligibleForInternship(true);
		return userRepository.save(student);
	}

	private Admin createAdmin(String email) {
		Admin admin = new Admin();
		fillUserFields(admin, email);
		return userRepository.save(admin);
	}

	private void fillUserFields(User user, String email) {
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(PASSWORD));
		user.setFirstName("Test");
		user.setLastName("User");
		user.setActive(true);
	}

	private String login(User user, String selectedRole) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginBody(user.getEmail(), selectedRole)))
			.andExpect(status().isOk())
			.andReturn();

		return jsonValue(result, "accessToken");
	}

	private String loginBody(String email, String selectedRole) {
		return """
			{
			  "email": "%s",
			  "password": "%s",
			  "selectedRole": "%s",
			  "rememberMe": false
			}
			""".formatted(email, PASSWORD, selectedRole);
	}

	private String faqBody(String question, String answer) {
		return """
			{
			  "question": "%s",
			  "answer": "%s"
			}
			""".formatted(question, answer);
	}

	private String jsonValue(MvcResult result, String fieldName) throws Exception {
		String body = result.getResponse().getContentAsString();
		java.util.regex.Matcher matcher = java.util.regex.Pattern
			.compile("\"" + fieldName + "\"\\s*:\\s*\"?([^\",}]*)\"?")
			.matcher(body);
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}
}
