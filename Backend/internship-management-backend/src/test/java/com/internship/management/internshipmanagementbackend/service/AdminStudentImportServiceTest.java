package com.internship.management.internshipmanagementbackend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Optional;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.internship.management.internshipmanagementbackend.dto.StudentImportResponse;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminStudentImportServiceTest {

	@Mock
	private StudentRepository studentRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@InjectMocks
	private AdminStudentImportService adminStudentImportService;

	@BeforeEach
	void setUp() {
		lenient().when(passwordEncoder.encode(anyString())).thenReturn("encoded_password");
	}

	// ==================== SUCCESSFUL IMPORT TESTS ====================

	@Test
	void importStudentsSuccessfullyCreatesNewStudent() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("22000001");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("John");
		row.createCell(3).setCellValue("Doe");
		row.createCell(4).setCellValue("Engineering");
		row.createCell(5).setCellValue("Computer Science");
		row.createCell(9).setCellValue("john@cs.hacettepe.edu.tr");
		row.createCell(12).setCellValue(LocalDate.of(2023, 9, 1).toString());

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		when(userRepository.findByEmailIgnoreCase("john@cs.hacettepe.edu.tr")).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo("22000001")).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(1, response.getCreatedCount());
		assertEquals(0, response.getUpdatedCount());
		assertEquals(1, response.getTotalRows());
		assertEquals(0, response.getFailedCount());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository, times(1)).save(saveCaptor.capture());
		Student saved = saveCaptor.getValue();
		assertEquals("john@cs.hacettepe.edu.tr", saved.getEmail());
		assertEquals("John", saved.getFirstName());
		assertEquals("Doe", saved.getLastName());
		assertEquals("22000001", saved.getStudentNo());
		assertEquals("Computer Science", saved.getDepartment());
		assertEquals(2023, saved.getYearOfEnrollment());
		assertTrue(saved.isEligibleForInternship());
	}

	@Test
	void importStudentsSuccessfullyUpdatesExistingStudent() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("22000001");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("John");
		row.createCell(3).setCellValue("Doe");
		row.createCell(9).setCellValue("john@cs.hacettepe.edu.tr");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		Student existingStudent = new Student();
		existingStudent.setUserId(1L);
		existingStudent.setEmail("old@cs.hacettepe.edu.tr");
		existingStudent.setFirstName("OldName");

		when(userRepository.findByEmailIgnoreCase("john@cs.hacettepe.edu.tr")).thenReturn(Optional.of(existingStudent));
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(0, response.getCreatedCount());
		assertEquals(1, response.getUpdatedCount());
		assertEquals(1, response.getTotalRows());
		assertEquals(0, response.getFailedCount());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository, times(1)).save(saveCaptor.capture());
		Student updated = saveCaptor.getValue();
		assertEquals("john@cs.hacettepe.edu.tr", updated.getEmail());
		assertEquals("John", updated.getFirstName());
	}

	@Test
	void importStudentsHandlesInactiveStatus() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("22000002");
		row.createCell(1).setCellValue("pasif");
		row.createCell(2).setCellValue("Jane");
		row.createCell(3).setCellValue("Smith");
		row.createCell(9).setCellValue("jane@cs.hacettepe.edu.tr");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		when(userRepository.findByEmailIgnoreCase("jane@cs.hacettepe.edu.tr")).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo("22000002")).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(1, response.getCreatedCount());
		assertEquals(0, response.getFailedCount());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository).save(saveCaptor.capture());
		assertFalse(saveCaptor.getValue().isEligibleForInternship());
	}

	@Test
	void importStudentsParsesExampleLikeRowWithTrimmedStudentNoAndDottedDate() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue(" 22300001 ");
		row.createCell(1).setCellValue("Aktif");
		row.createCell(2).setCellValue("Emre");
		row.createCell(3).setCellValue("Yılmaz");
		row.createCell(4).setCellValue("Mühendislik Fakültesi");
		row.createCell(5).setCellValue("Bilgisayar Mühendisliği");
		row.createCell(6).setCellValue("1");
		row.createCell(7).setCellValue("AA");
		row.createCell(8).setCellValue("Dr. Ayşe Demir");
		row.createCell(9).setCellValue("emre.yilmaz@cs.hacettepe.edu.tr");
		row.createCell(10).setCellValue("3,72");
		row.createCell(11).setCellValue("Normal");
		row.createCell(12).setCellValue("25.09.2023.");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		when(userRepository.findByEmailIgnoreCase("emre.yilmaz@cs.hacettepe.edu.tr")).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo("22300001")).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(1, response.getCreatedCount());
		assertEquals(0, response.getFailedCount());
		assertEquals(1, response.getTotalRows());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository, times(1)).save(saveCaptor.capture());
		Student saved = saveCaptor.getValue();
		assertEquals("22300001", saved.getStudentNo());
		assertEquals("Emre", saved.getFirstName());
		assertEquals("Yılmaz", saved.getLastName());
		assertEquals("Bilgisayar Mühendisliği", saved.getDepartment());
		assertEquals(2023, saved.getYearOfEnrollment());
		assertTrue(saved.isEligibleForInternship());
	}

	@Test
	void importStudentiMultipleRows() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		for (int i = 1; i <= 5; i++) {
			var row = sheet.createRow(i);
			row.createCell(0).setCellValue("2200000" + i);
			row.createCell(1).setCellValue("active");
			row.createCell(2).setCellValue("Student" + i);
			row.createCell(3).setCellValue("Surname" + i);
			row.createCell(5).setCellValue("Program" + i);
			row.createCell(9).setCellValue("student" + i + "@cs.hacettepe.edu.tr");
		}

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		when(userRepository.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo(any())).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(5, response.getCreatedCount());
		assertEquals(0, response.getFailedCount());
		assertEquals(5, response.getTotalRows());
	}

	// ==================== VALIDATION ERROR TESTS ====================

	@Test
	void importStudentsFailsWhenEmailIsMissing() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("22000001");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("John");
		// No email
		row.createCell(9).setCellValue(""); // empty email

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(0, response.getCreatedCount());
		assertEquals(1, response.getFailedCount());
		assertEquals(1, response.getTotalRows());
		assertFalse(response.getErrors().isEmpty());
		assertTrue(response.getErrors().get(0).getMessage().contains("email"));
	}

	@Test
	void importStudentsFailsWhenStudentNoIsMissing() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("John");
		row.createCell(9).setCellValue("john@cs.hacettepe.edu.tr");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(0, response.getCreatedCount());
		assertEquals(1, response.getFailedCount());
		assertEquals(1, response.getTotalRows());
		assertFalse(response.getErrors().isEmpty());
		assertTrue(response.getErrors().get(0).getMessage().contains("Öğrenci No"));
	}

	@Test
	void importStudentsHandlesEmptySheet() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		workbook.createSheet("Sheet1");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(0, response.getCreatedCount());
		assertEquals(0, response.getFailedCount());
		assertEquals(0, response.getTotalRows());
		assertFalse(response.getErrors().isEmpty());
	}

	@Test
	void importStudentsSetsTemporaryPassword() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("22000001");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("John");
		row.createCell(3).setCellValue("Doe");
		row.createCell(9).setCellValue("john@cs.hacettepe.edu.tr");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		when(userRepository.findByEmailIgnoreCase("john@cs.hacettepe.edu.tr")).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo("22000001")).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(1, response.getCreatedCount());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository).save(saveCaptor.capture());
		Student saved = saveCaptor.getValue();
		assertEquals("encoded_password", saved.getPassword());
	}

	@Test
	void importStudentsTrimsWhitespace() throws Exception {
		// Arrange
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("Sheet1");

		var header = sheet.createRow(0);
		String[] headers = { "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not",
				"Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi" };
		for (int i = 0; i < headers.length; i++) {
			header.createCell(i).setCellValue(headers[i]);
		}

		var row = sheet.createRow(1);
		row.createCell(0).setCellValue("  22000001  ");
		row.createCell(1).setCellValue("active");
		row.createCell(2).setCellValue("  John  ");
		row.createCell(3).setCellValue("  Doe  ");
		row.createCell(5).setCellValue("  Computer Science  ");
		row.createCell(9).setCellValue("  john@cs.hacettepe.edu.tr  ");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		workbook.write(out);
		workbook.close();

		MockMultipartFile file = new MockMultipartFile("file", "students.xlsx",
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());

		// Mock with anyString since the email will be trimmed
		when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
		when(studentRepository.findByStudentNo(anyString())).thenReturn(Optional.empty());
		when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		StudentImportResponse response = adminStudentImportService.importStudents(file);

		// Assert
		assertEquals(1, response.getCreatedCount());

		ArgumentCaptor<Student> saveCaptor = ArgumentCaptor.forClass(Student.class);
		verify(studentRepository).save(saveCaptor.capture());
		Student saved = saveCaptor.getValue();
		assertEquals("John", saved.getFirstName());
		assertEquals("Doe", saved.getLastName());
		assertEquals("22000001", saved.getStudentNo());
		assertEquals("Computer Science", saved.getDepartment());
	}
}












