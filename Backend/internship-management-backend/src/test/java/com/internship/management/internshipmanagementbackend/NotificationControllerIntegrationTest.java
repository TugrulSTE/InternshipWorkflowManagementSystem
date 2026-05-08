package com.internship.management.internshipmanagementbackend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;
import com.internship.management.internshipmanagementbackend.repository.InternshipApplicationRepository;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

@SpringBootTest
class NotificationControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private InternshipApplicationRepository applicationRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        notificationRepository.deleteAll();
        assessmentRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void getUserNotifications_returnsList() throws Exception {
        Student student = new Student();
        student.setEmail("notify@example.com");
        student.setPassword("secret");
        student.setFirstName("Notify");
        student.setLastName("User");
        student.setStudentNo("99000001");
        student.setDepartment("Computer Engineering");
        student.setYearOfEnrollment(2023);
        student.setEligibleForInternship(true);
        student = userRepository.save(student);

        Notification n1 = new Notification();
        n1.setRecipient(student);
        n1.setTitle("Test Title 1");
        n1.setMessage("Message 1");
        n1.setNotificationType("APPROVED");
        n1.setIsRead(false);
        n1.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n1);

        Notification n2 = new Notification();
        n2.setRecipient(student);
        n2.setTitle("Test Title 2");
        n2.setMessage("Message 2");
        n2.setNotificationType("PENDING");
        n2.setIsRead(true);
        n2.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n2);

        mockMvc.perform(get("/api/notifications/user/{userId}", student.getUserId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").exists())
            .andExpect(jsonPath("$[0].notificationType").exists());
    }

    @Test
    void getUnreadNotifications_returnsOnlyUnread() throws Exception {
        Student student = new Student();
        student.setEmail("notify2@example.com");
        student.setPassword("secret");
        student.setFirstName("Notify");
        student.setLastName("User");
        student.setStudentNo("99000002");
        student.setDepartment("Computer Engineering");
        student.setYearOfEnrollment(2023);
        student.setEligibleForInternship(true);
        student = userRepository.save(student);

        Notification unread = new Notification();
        unread.setRecipient(student);
        unread.setTitle("Unread");
        unread.setMessage("Unread message");
        unread.setNotificationType("PENDING");
        unread.setIsRead(false);
        unread.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(unread);

        Notification read = new Notification();
        read.setRecipient(student);
        read.setTitle("Read");
        read.setMessage("Read message");
        read.setNotificationType("APPROVED");
        read.setIsRead(true);
        read.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(read);

        mockMvc.perform(get("/api/notifications/user/{userId}/unread", student.getUserId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].title").value("Unread"));
    }

    @Test
    void readNotification_marksAsRead_and_returnsPayload() throws Exception {
        Student student = new Student();
        student.setEmail("notify3@example.com");
        student.setPassword("secret");
        student.setFirstName("Notify");
        student.setLastName("User");
        student.setStudentNo("99000003");
        student.setDepartment("Computer Engineering");
        student.setYearOfEnrollment(2023);
        student.setEligibleForInternship(true);
        student = userRepository.save(student);

        Notification n = new Notification();
        n.setRecipient(student);
        n.setTitle("ToRead");
        n.setMessage("Please read me");
        n.setNotificationType("PENDING");
        n.setIsRead(false);
        n.setCreatedAt(LocalDateTime.now());
        Notification saved = notificationRepository.save(n);

        mockMvc.perform(put("/api/notifications/{notificationId}/read", saved.getNotificationId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Bildirim okundu"))
            .andExpect(jsonPath("$.notification.notificationId").value(saved.getNotificationId()));

        Notification updated = notificationRepository.findById(saved.getNotificationId()).orElseThrow();
        assert(updated.getIsRead());
    }
}


