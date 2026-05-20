package com.internship.management.internshipmanagementbackend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.internship.management.internshipmanagementbackend.dto.NotificationResponse;
import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;
import com.internship.management.internshipmanagementbackend.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    private NotificationController controller;
    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        controller = new NotificationController(notificationService, userRepository, notificationRepository);
    }

    @Test
    void getUserNotificationsReturnsList() {
        when(notificationService.getUserNotifications(8L))
                .thenReturn(List.of(notification(1L, false), notification(2L, true)));

        ResponseEntity<?> response = controller.getUserNotifications(8L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = assertInstanceOf(List.class, response.getBody());
        assertEquals(2, body.size());
        assertEquals("Title 1", ((NotificationResponse) body.get(0)).getTitle());
        verify(notificationService, times(1)).getUserNotifications(8L);
    }

    @Test
    void getUnreadNotificationsReturnsUnreadOnly() {
        when(notificationService.getUnreadNotifications(8L)).thenReturn(List.of(notification(3L, false)));

        ResponseEntity<?> response = controller.getUnreadNotifications(8L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<?> body = assertInstanceOf(List.class, response.getBody());
        assertEquals(1, body.size());
        assertEquals("PENDING", ((NotificationResponse) body.get(0)).getNotificationType());
    }

    @Test
    void readNotificationReturnsReadPayload() {
        when(notificationService.readNotification(10L)).thenReturn(notification(10L, true));

        ResponseEntity<?> response = controller.readNotification(10L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Bildirim okundu", body.get("message"));
        NotificationResponse dto = (NotificationResponse) body.get("notification");
        assertTrue(dto.getIsRead());
        assertEquals(10L, dto.getNotificationId());
    }

    @Test
    void readNotificationReturnsBadRequestWhenServiceThrows() {
        when(notificationService.readNotification(404L)).thenThrow(new RuntimeException("Bildirim bulunamadı"));

        ResponseEntity<?> response = controller.readNotification(404L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("Bildirim bulunamadı", body.get("message"));
    }

    private Notification notification(Long id, boolean isRead) {
        Student student = new Student();
        student.setUserId(1L);
        student.setEmail("student@example.com");

        Assessment assessment = new Assessment();
        assessment.setAssessmentId(1L);
        Internship_Application application = new Internship_Application();
        application.setApplicationId(1L);
        assessment.setApplication(application);

        Notification notification = new Notification();
        notification.setNotificationId(id);
        notification.setRecipient(student);
        notification.setTitle("Title " + id);
        notification.setMessage("Message " + id);
        notification.setNotificationType(isRead ? "APPROVED" : "PENDING");
        notification.setIsRead(isRead);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setAssessment(assessment);
        return notification;
    }
}
