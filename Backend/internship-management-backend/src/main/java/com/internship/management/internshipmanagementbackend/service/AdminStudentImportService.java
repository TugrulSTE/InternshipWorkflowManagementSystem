package com.internship.management.internshipmanagementbackend.service;

import java.io.InputStream;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Locale;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
    private static final Logger logger = LoggerFactory.getLogger(AdminStudentImportService.class);
    private static final SecureRandom secureRandom = new SecureRandom();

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
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();
            if (!rows.hasNext()) {
                return new StudentImportResponse(0, 0, 0, 0, List.of(new StudentImportRowError(0, "Empty sheet")));
            }

            Row header = rows.next();
            Map<String, Integer> headerMap = buildHeaderMap(header, formatter, evaluator);

            // expected Turkish headers -> english variable names mapping
            // "Öğrenci No", "Durum", "Adı", "Soyadı", "Fakülte", "Program", "Sınıf", "Not", "Danışman", "E-Posta", "AGNO", "A.Tipi", "Kayıt Tarihi"

            while (rows.hasNext()) {
                totalRows++;
                Row row = rows.next();
                try {
                    String studentNo = getCellByHeader(row, headerMap, "Öğrenci No", formatter, evaluator);
                    String status = getCellByHeader(row, headerMap, "Durum", formatter, evaluator);
                    String firstName = getCellByHeader(row, headerMap, "Adı", formatter, evaluator);
                    String lastName = getCellByHeader(row, headerMap, "Soyadı", formatter, evaluator);
                    String faculty = getCellByHeader(row, headerMap, "Fakülte", formatter, evaluator);
                    String program = getCellByHeader(row, headerMap, "Program", formatter, evaluator);
                    String classLevel = getCellByHeader(row, headerMap, "Sınıf", formatter, evaluator);
                    String note = getCellByHeader(row, headerMap, "Not", formatter, evaluator);
                    String advisor = getCellByHeader(row, headerMap, "Danışman", formatter, evaluator);
                    String email = getCellByHeader(row, headerMap, "E-Posta", formatter, evaluator);
                    String agno = getCellByHeader(row, headerMap, "AGNO", formatter, evaluator);
                    String admissionType = getCellByHeader(row, headerMap, "A.Tipi", formatter, evaluator);
                    String registrationDateStr = getCellByHeader(row, headerMap, "Kayıt Tarihi", formatter, evaluator);

                    if (email == null || email.isBlank()) {
                        throw new IllegalArgumentException("email is required");
                    }
                    email = email.trim();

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
                        // set a temporary random password — admin should instruct students to change
                        student.setPassword(passwordEncoder.encode(generateTempPassword()));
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
                            logger.warn("Failed to parse registration date '{}' on row {}: {}", registrationDateStr, row.getRowNum() + 1, e.getMessage());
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
                    String msg = e.getMessage() != null ? e.getMessage() : "Import error";
                    logger.warn("Import row {} failed: {}", row.getRowNum() + 1, msg, e);
                    errors.add(new StudentImportRowError(row.getRowNum() + 1, msg));
                }
            }

        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "Failed to parse Excel file";
            logger.error("Failed to parse Excel file", e);
            errors.add(new StudentImportRowError(0, "Failed to parse Excel file: " + msg));
        }

        int failed = errors.size();
        return new StudentImportResponse(totalRows, created, updated, failed, errors);
    }

    private String getCellByHeader(Row row, Map<String, Integer> headerMap, String turkishHeader, DataFormatter formatter, FormulaEvaluator evaluator) {
        Integer idx = headerMap.get(normalizeHeader(turkishHeader));
        if (idx == null) return null;
        Cell cell = row.getCell(idx);
        return cellToString(cell, formatter, evaluator);
    }

    private Map<String, Integer> buildHeaderMap(Row header, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<String, Integer> map = new HashMap<>();
        if (header == null) return map;
        for (Cell cell : header) {
            String raw = cellToString(cell, formatter, evaluator);
            String norm = normalizeHeader(raw);
            map.put(norm, cell.getColumnIndex());
        }
        return map;
    }

    private String normalizeHeader(String s) {
        if (s == null) return "";
        // Normalize headers by removing punctuation and whitespace, and lower-casing using a stable locale.
        // This makes header matching robust against variations like "E-Posta", "E Posta", "E.Posta" or non-breaking spaces.
        String cleaned = s.replace('\u00A0', ' ')
                .trim()
                // replace any non-letter/digit characters (spaces, punctuation) with empty string
                .replaceAll("[^\\p{L}\\p{N}]+", "")
                .toLowerCase(Locale.ROOT);
        return cleaned;
    }

    private String cellToString(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (cell == null) return null;
        try {
            String formatted = formatter.formatCellValue(cell, evaluator);
            return formatted != null && !formatted.isBlank() ? formatted : null;
        } catch (Exception e) {
            logger.debug("Failed to format cell at row {} col {}: {}", cell.getRowIndex(), cell.getColumnIndex(), e.getMessage());
            try {
                // fallback to simple reads
                switch (cell.getCellType()) {
                    case STRING: return cell.getStringCellValue();
                    case NUMERIC:
                        if (DateUtil.isCellDateFormatted(cell)) {
                            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                        }
                        double val = cell.getNumericCellValue();
                        if (val == Math.floor(val)) return String.valueOf((long) val);
                        return String.valueOf(val);
                    case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
                    case FORMULA: return cell.getCellFormula();
                    default: return null;
                }
            } catch (Exception ex) {
                return null;
            }
        }
    }

    private LocalDate tryParseDateCell(String s) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException("empty date");
        // try ISO first
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException ignored) {
        }
        // try common formats
        DateTimeFormatter[] fmts = new DateTimeFormatter[] {
                DateTimeFormatter.ofPattern("dd.MM.yyyy"),
                DateTimeFormatter.ofPattern("d.M.yyyy"),
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy"),
                DateTimeFormatter.ofPattern("M/d/yyyy"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd")
        };
        for (DateTimeFormatter f : fmts) {
            try {
                return LocalDate.parse(s, f);
            } catch (DateTimeParseException ignored) {
            }
        }
        // try as Excel numeric serial date
        try {
            double d = Double.parseDouble(s);
            java.util.Date date = DateUtil.getJavaDate(d);
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        } catch (Exception ignored) {
        }
        throw new IllegalArgumentException("Unparseable date: " + s);
    }

    private String generateTempPassword() {
        // 12-character alphanumeric password
        final String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(chars.charAt(secureRandom.nextInt(chars.length())));
        }
        return sb.toString();
    }
}

