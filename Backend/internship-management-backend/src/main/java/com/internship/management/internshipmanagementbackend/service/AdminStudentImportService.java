package com.internship.management.internshipmanagementbackend.service;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.internship.management.internshipmanagementbackend.dto.StudentImportResponse;
import com.internship.management.internshipmanagementbackend.dto.StudentImportRowError;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.StudentRepository;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

@Service
public class AdminStudentImportService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminStudentImportService(StudentRepository studentRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public StudentImportResponse importStudents(MultipartFile file) {
        List<StudentImportRowError> errors = new ArrayList<>();
        int created = 0;
        int updated = 0;
        int totalRows = 0;

        try (InputStream in = file.getInputStream(); Workbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();
            if (!rows.hasNext()) {
                return new StudentImportResponse(0, 0, 0, 0, List.of(new StudentImportRowError(0, "Empty sheet")));
            }

            Row header = rows.next();
            List<String> headers = new ArrayList<>();
            header.forEach(cell -> headers.add(cellToString(cell).trim()));

            // expected Turkish headers -> english variable names mapping
            // "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not", "Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi"

            while (rows.hasNext()) {
                totalRows++;
                Row row = rows.next();
                try {
                    String studentNo = getCellByHeader(row, headers, "Öğrenci No");
                    String status = getCellByHeader(row, headers, "Durum");
                    String firstName = getCellByHeader(row, headers, "Adı");
                    String lastName = getCellByHeader(row, headers, "Soyadı");
                    String faculty = getCellByHeader(row, headers, "Fakülte");
                    String program = getCellByHeader(row, headers, "Program");
                    String classLevel = getCellByHeader(row, headers, "Sınıf");
                    String note = getCellByHeader(row, headers, "Not");
                    String advisor = getCellByHeader(row, headers, "Danışman");
                    String email = getCellByHeader(row, headers, "E-Posta");
                    String agno = getCellByHeader(row, headers, "AGNO");
                    String admissionType = getCellByHeader(row, headers, "A.Tipi");
                    String registrationDateStr = getCellByHeader(row, headers, "Kayıt Tarihi");

                    if (email == null || email.isBlank()) {
                        throw new IllegalArgumentException("email is required");
                    }

                    // try to find existing student by email or studentNo
                    Optional<Student> byEmail = userRepository.findByEmailIgnoreCase(email).flatMap(u -> {
                        if (u instanceof Student s) return Optional.of(s);
                        return Optional.empty();
                    });

                    Optional<Student> byStudentNo = studentNo != null && !studentNo.isBlank() ? studentRepository.findByStudentNo(studentNo) : Optional.empty();

                    Student student;
                    boolean isNew = false;
                    if (byEmail.isPresent()) {
                        student = byEmail.get();
                    } else if (byStudentNo.isPresent()) {
                        student = byStudentNo.get();
                    } else {
                        student = new Student();
                        // set a temporary password — admin should instruct students to change
                        student.setPassword(passwordEncoder.encode("changeme123"));
                        isNew = true;
                    }

                    student.setEmail(email.trim());
                    if (firstName != null) student.setFirstName(firstName.trim());
                    if (lastName != null) student.setLastName(lastName.trim());
                    if (studentNo != null && !studentNo.isBlank()) student.setStudentNo(studentNo.trim());
                    // department: prefer Program, then Faculty
                    if (program != null && !program.isBlank()) {
                        student.setDepartment(program.trim());
                    } else if (faculty != null && !faculty.isBlank()) {
                        student.setDepartment(faculty.trim());
                    }

                    // yearOfEnrollment: derive from registrationDate if present, otherwise current year
                    if (registrationDateStr != null && !registrationDateStr.isBlank()) {
                        try {
                            LocalDate regDate = tryParseDateCell(registrationDateStr);
                            student.setYearOfEnrollment(regDate.getYear());
                        } catch (Exception e) {
                            student.setYearOfEnrollment(LocalDate.now(ZoneId.systemDefault()).getYear());
                        }
                    } else {
                        student.setYearOfEnrollment(LocalDate.now(ZoneId.systemDefault()).getYear());
                    }

                    // eligibleForInternship: derive from status text (if contains pasif/inactive/0/false => false)
                    boolean eligible = true;
                    if (status != null) {
                        String s = status.trim().toLowerCase();
                        if (s.contains("pasif") || s.contains("inactive") || s.equals("0") || s.equals("false")) {
                            eligible = false;
                        }
                    }
                    student.setEligibleForInternship(eligible);

                    // other fields (not, advisor, agno, admissionType) are not mapped on Student entity now

                    studentRepository.save(student);
                    if (isNew) created++; else updated++;
                } catch (Exception e) {
                    errors.add(new StudentImportRowError(row.getRowNum() + 1, e.getMessage()));
                }
            }

        } catch (Exception e) {
            errors.add(new StudentImportRowError(0, "Failed to parse Excel file: " + e.getMessage()));
        }

        int failed = errors.size();
        return new StudentImportResponse(totalRows, created, updated, failed, errors);
    }

    private String getCellByHeader(Row row, List<String> headers, String turkishHeader) {
        int idx = headers.indexOf(turkishHeader);
        if (idx < 0) return null;
        Cell cell = row.getCell(idx);
        return cellToString(cell);
    }

    private String cellToString(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                // trim trailing .0 for integer-looking numbers
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val)) return String.valueOf((long) val);
                return String.valueOf(val);
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA: return cell.getCellFormula();
            default: return null;
        }
    }

    private LocalDate tryParseDateCell(String s) {
        return LocalDate.parse(s);
    }
}

