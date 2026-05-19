package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Notification;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

	@Mock
	private NotificationRepository notificationRepository;

	@InjectMocks
	private NotificationService notificationService;

	private Student testStudent;
	private Assessment testAssessment;

	@BeforeEach
	void setUp() {
		testStudent = new Student();
		testStudent.setUserId(1L);
		testStudent.setEmail("student@cs.hacettepe.edu.tr");

		Internship_Application application = new Internship_Application();
		application.setApplicationId(1L);
		application.setStudent(testStudent);
		application.setCompanyName("Test Company");

		testAssessment = new Assessment();
		testAssessment.setAssessmentId(1L);
		testAssessment.setApplication(application);
		testAssessment.setStatus("APPROVED");
	}

	@Test
	void sendApprovalNotificationSuccessfully() {
		when(notificationRepository.save(any(Notification.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		Notification result = notificationService.sendApprovalNotification(testStudent, testAssessment);

		assertNotNull(result);
		assertEquals("APPROVED", result.getNotificationType());
		assertTrue(result.getTitle().contains("Onaylandı"));
		assertTrue(result.getMessage().contains("Test Company"));
		assertFalse(result.getIsRead());

		verify(notificationRepository).save(any(Notification.class));
	}

	@Test
	void sendRejectionNotificationSuccessfully() {
		testAssessment.setCoordinatorComment("Does not meet requirements");
		when(notificationRepository.save(any(Notification.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		Notification result = notificationService.sendRejectionNotification(testStudent, testAssessment);

		assertNotNull(result);
		assertEquals("REJECTED", result.getNotificationType());
		assertTrue(result.getTitle().contains("Reddedildi"));
		assertFalse(result.getIsRead());

		verify(notificationRepository).save(any(Notification.class));
	}

	@Test
	void sendValidationFailureNotificationSuccessfully() {
		testAssessment.setValidationErrors(Arrays.asList("Attendance too low", "Duration too short"));
		when(notificationRepository.save(any(Notification.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		Notification result = notificationService.sendValidationFailureNotification(testStudent, testAssessment);

		assertNotNull(result);
		assertEquals("PENDING", result.getNotificationType());
		assertTrue(result.getMessage().contains("Attendance too low"));
		assertFalse(result.getIsRead());
	}

	@Test
	void readNotificationSuccessfully() {
		Notification notification = new Notification();
		notification.setNotificationId(1L);
		notification.setIsRead(false);

		when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
		when(notificationRepository.save(any(Notification.class)))
			.thenAnswer(invocation -> invocation.getArgument(0));

		Notification result = notificationService.readNotification(1L);

		assertTrue(result.getIsRead());
	}

	@Test
	void getUserNotificationsReturnsCorrect() {
		Notification notification1 = new Notification();
		Notification notification2 = new Notification();

		when(notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(1L))
			.thenReturn(Arrays.asList(notification1, notification2));

		List<Notification> result = notificationService.getUserNotifications(1L);

		assertEquals(2, result.size());
	}

	@Test
	void getUnreadNotificationsReturnsCorrect() {
		Notification notification = new Notification();
		notification.setIsRead(false);

		when(notificationRepository.findByRecipientUserIdAndIsReadFalseOrderByCreatedAtDesc(1L))
			.thenReturn(Arrays.asList(notification));

		List<Notification> result = notificationService.getUnreadNotifications(1L);

		assertEquals(1, result.size());
		assertFalse(result.get(0).getIsRead());
	}
}

