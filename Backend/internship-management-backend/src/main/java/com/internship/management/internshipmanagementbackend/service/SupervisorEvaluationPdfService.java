package com.internship.management.internshipmanagementbackend.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.internship.management.internshipmanagementbackend.model.Assessment;
import com.internship.management.internshipmanagementbackend.model.Company_Evaluation;
import com.internship.management.internshipmanagementbackend.model.Internship_Application;
import com.internship.management.internshipmanagementbackend.model.Student;
import com.internship.management.internshipmanagementbackend.repository.AssessmentRepository;

@Service
public class SupervisorEvaluationPdfService {

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final Pattern NON_ASCII = Pattern.compile("[^\\p{ASCII}]");
	private static final float PAGE_WIDTH = 595.0f;
	private static final float PAGE_HEIGHT = 842.0f;
	private static final float MARGIN = 50.0f;

	private final AssessmentRepository assessmentRepository;

	public SupervisorEvaluationPdfService(AssessmentRepository assessmentRepository) {
		this.assessmentRepository = assessmentRepository;
	}

	@Transactional(readOnly = true)
	public SupervisorEvaluationPdf generateForAssessment(Long assessmentId) {
		Assessment assessment = assessmentRepository.findById(assessmentId)
			.orElseThrow(() -> new NoSuchElementException("Assessment not found."));

		Internship_Application application = assessment.getApplication();
		if (application == null) {
			throw new NoSuchElementException("Application not found for assessment.");
		}

		Company_Evaluation evaluation = application.getCompanyEvaluation();
		if (evaluation == null) {
			throw new NoSuchElementException("Supervisor evaluation not found for assessment.");
		}

		String fileName = fileName(application);
		byte[] content = render(application, evaluation);
		return new SupervisorEvaluationPdf(fileName, content);
	}

	private byte[] render(Internship_Application application, Company_Evaluation evaluation) {
		Student student = application.getStudent();
		PdfContent content = new PdfContent();

		content.heading("Supervisor Evaluation Report");
		content.text("Generated from the digital company evaluation form.", 10, false);
		content.gap(16);

		content.section("Internship");
		content.field("Student", fullName(student));
		content.field("Student ID", student == null ? null : student.getStudentNo());
		content.field("Department", student == null ? null : student.getDepartment());
		content.field("Company", application.getCompanyName());
		content.field("Supervisor Email", application.getSupervisorEmail());
		content.field("Internship Period", formatDate(application.getStartDate()) + " - " + formatDate(application.getEndDate()));
		content.field("Document Status", evaluation.getDocumentStatus());
		content.gap(12);

		content.section("Engineer Information");
		content.field("Engineer Name", evaluation.getEngineerName());
		content.field("Engineer Profession", evaluation.getEngineerProfession());
		content.field("Engineer Department", evaluation.getEngineerDepartment());
		content.field("Supervisor Department", evaluation.getSupervisorDepartment());
		content.gap(12);

		content.section("Evaluation");
		content.field("Grade", evaluation.getGrade() == null ? null : evaluation.getGrade() + " / 100");
		content.field("Absent Days", evaluation.getAbsentDays() == null ? null : evaluation.getAbsentDays().toString());
		content.wrappedField("Company Comment", evaluation.getCompanyComment());

		return buildPdf(content.pages());
	}

	private String fullName(Student student) {
		if (student == null) {
			return null;
		}
		return join(student.getFirstName(), student.getLastName());
	}

	private String join(String first, String second) {
		String left = first == null ? "" : first.trim();
		String right = second == null ? "" : second.trim();
		return (left + " " + right).trim();
	}

	private String formatDate(java.time.LocalDate date) {
		return date == null ? "-" : date.format(DATE_FORMAT);
	}

	private String fileName(Internship_Application application) {
		String company = ascii(application.getCompanyName());
		String slug = company.toLowerCase(Locale.ROOT)
			.replaceAll("[^a-z0-9]+", "-")
			.replaceAll("(^-|-$)", "");
		if (slug.isBlank()) {
			slug = "supervisor-report";
		}
		return slug + "-supervisor-report-" + application.getApplicationId() + ".pdf";
	}

	private byte[] buildPdf(List<String> pageStreams) {
		List<byte[]> objects = new ArrayList<>();
		int pageCount = pageStreams.size();
		int firstPageObject = 5;

		objects.add("<< /Type /Catalog /Pages 2 0 R >>\n".getBytes(StandardCharsets.ISO_8859_1));
		objects.add(pagesObject(pageCount, firstPageObject).getBytes(StandardCharsets.ISO_8859_1));
		objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\n".getBytes(StandardCharsets.ISO_8859_1));
		objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\n".getBytes(StandardCharsets.ISO_8859_1));

		for (int i = 0; i < pageCount; i++) {
			int pageObject = firstPageObject + (i * 2);
			int contentObject = pageObject + 1;
			objects.add(pageObject(contentObject).getBytes(StandardCharsets.ISO_8859_1));
			byte[] stream = pageStreams.get(i).getBytes(StandardCharsets.ISO_8859_1);
			objects.add(streamObject(stream));
		}

		return writePdf(objects);
	}

	private String pagesObject(int pageCount, int firstPageObject) {
		StringBuilder kids = new StringBuilder();
		for (int i = 0; i < pageCount; i++) {
			if (i > 0) {
				kids.append(' ');
			}
			kids.append(firstPageObject + (i * 2)).append(" 0 R");
		}
		return "<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>\n";
	}

	private String pageObject(int contentObject) {
		return "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
			+ "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> "
			+ "/Contents " + contentObject + " 0 R >>\n";
	}

	private byte[] streamObject(byte[] stream) {
		ByteArrayOutputStream object = new ByteArrayOutputStream();
		write(object, "<< /Length " + stream.length + " >>\nstream\n");
		object.writeBytes(stream);
		write(object, "endstream\n");
		return object.toByteArray();
	}

	private byte[] writePdf(List<byte[]> objects) {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		List<Integer> offsets = new ArrayList<>();
		offsets.add(0);

		write(output, "%PDF-1.4\n");
		for (int i = 0; i < objects.size(); i++) {
			offsets.add(output.size());
			write(output, (i + 1) + " 0 obj\n");
			output.writeBytes(objects.get(i));
			write(output, "endobj\n");
		}

		int xrefOffset = output.size();
		write(output, "xref\n0 " + (objects.size() + 1) + "\n");
		write(output, "0000000000 65535 f \n");
		for (int i = 1; i < offsets.size(); i++) {
			write(output, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
		}
		write(output, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n");
		write(output, "startxref\n" + xrefOffset + "\n%%EOF\n");
		return output.toByteArray();
	}

	private void write(ByteArrayOutputStream output, String value) {
		output.writeBytes(value.getBytes(StandardCharsets.ISO_8859_1));
	}

	private static String ascii(String value) {
		if (value == null || value.isBlank()) {
			return "-";
		}
		String replaced = value
			.replace('\u00e7', 'c').replace('\u00c7', 'C')
			.replace('\u011f', 'g').replace('\u011e', 'G')
			.replace('\u0131', 'i').replace('\u0130', 'I')
			.replace('\u00f6', 'o').replace('\u00d6', 'O')
			.replace('\u015f', 's').replace('\u015e', 'S')
			.replace('\u00fc', 'u').replace('\u00dc', 'U');
		String normalized = Normalizer.normalize(replaced, Normalizer.Form.NFKD);
		return NON_ASCII.matcher(normalized).replaceAll("");
	}

	private static String escapePdfText(String value) {
		return ascii(value)
			.replace("\\", "\\\\")
			.replace("(", "\\(")
			.replace(")", "\\)")
			.replace('\r', ' ')
			.replace('\n', ' ');
	}

	public record SupervisorEvaluationPdf(String fileName, byte[] content) {
	}

	private static class PdfContent {
		private final List<StringBuilder> pages = new ArrayList<>();
		private StringBuilder currentPage;
		private float y;

		PdfContent() {
			newPage();
		}

		List<String> pages() {
			return pages.stream().map(StringBuilder::toString).toList();
		}

		void heading(String text) {
			drawText(text, 20, true, MARGIN);
			gap(4);
			line();
		}

		void section(String text) {
			ensureSpace(34);
			drawText(text, 14, true, MARGIN);
			gap(2);
		}

		void field(String label, String value) {
			ensureSpace(18);
			drawText(label + ": " + display(value), 11, false, MARGIN);
		}

		void wrappedField(String label, String value) {
			ensureSpace(18);
			drawText(label + ":", 11, true, MARGIN);
			for (String line : wrap(display(value), 96)) {
				ensureSpace(16);
				drawText(line, 11, false, MARGIN + 14);
			}
		}

		void text(String text, int fontSize, boolean bold) {
			drawText(text, fontSize, bold, MARGIN);
		}

		void gap(float amount) {
			y -= amount;
			if (y < MARGIN) {
				newPage();
			}
		}

		private void newPage() {
			currentPage = new StringBuilder();
			pages.add(currentPage);
			y = PAGE_HEIGHT - MARGIN;
		}

		private void ensureSpace(float required) {
			if (y - required < MARGIN) {
				newPage();
			}
		}

		private void line() {
			ensureSpace(16);
			currentPage.append("0.6 w ")
				.append(format(MARGIN)).append(' ')
				.append(format(y)).append(" m ")
				.append(format(PAGE_WIDTH - MARGIN)).append(' ')
				.append(format(y)).append(" l S\n");
			gap(16);
		}

		private void drawText(String text, int fontSize, boolean bold, float x) {
			ensureSpace(fontSize + 6);
			currentPage.append("BT /")
				.append(bold ? "F2" : "F1")
				.append(' ')
				.append(fontSize)
				.append(" Tf ")
				.append(format(x))
				.append(' ')
				.append(format(y))
				.append(" Td (")
				.append(escapePdfText(text))
				.append(") Tj ET\n");
			y -= fontSize + 5;
		}

		private String display(String value) {
			return value == null || value.isBlank() ? "-" : value.trim();
		}

		private List<String> wrap(String value, int maxCharacters) {
			List<String> lines = new ArrayList<>();
			String[] words = value.split("\\s+");
			StringBuilder line = new StringBuilder();
			for (String word : words) {
				if (line.length() == 0) {
					line.append(word);
				} else if (line.length() + word.length() + 1 <= maxCharacters) {
					line.append(' ').append(word);
				} else {
					lines.add(line.toString());
					line = new StringBuilder(word);
				}

				while (line.length() > maxCharacters) {
					lines.add(line.substring(0, maxCharacters));
					line = new StringBuilder(line.substring(maxCharacters));
				}
			}
			if (line.length() > 0) {
				lines.add(line.toString());
			}
			if (lines.isEmpty()) {
				lines.add("-");
			}
			return lines;
		}

		private String format(float value) {
			return String.format(Locale.US, "%.2f", value);
		}
	}
}
