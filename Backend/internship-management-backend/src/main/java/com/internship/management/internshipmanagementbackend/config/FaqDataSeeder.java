package com.internship.management.internshipmanagementbackend.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.internship.management.internshipmanagementbackend.model.Faq;
import com.internship.management.internshipmanagementbackend.repository.FaqRepository;

@Component
public class FaqDataSeeder implements CommandLineRunner {

	/*
	 * Runs once when the Spring Boot application starts.
	 * Its job is to put example FAQ records into MySQL for first-time setup.
	 * If the `faqs` table already has data, it does nothing so admin changes are preserved.
	 */
	private final FaqRepository faqRepository;

	public FaqDataSeeder(FaqRepository faqRepository) {
		this.faqRepository = faqRepository;
	}

	@Override
	public void run(String... args) {
		// Prevent duplicate default questions after every backend restart.
		if (faqRepository.count() > 0) {
			return;
		}

		faqRepository.saveAll(List.of(
			faq(
				"Staj raporumu ne zamana kadar teslim etmeliyim?",
				"Staj bitiminden itibaren sistemde veya bölüm tarafından ilan edilen deadline (son teslim) tarihine kadar PDF formatında yüklemeniz gerekmektedir."
			),
			faq(
				"Staj yaptığım şirkette mühendis yoksa ne olur?",
				"Bölüm kuralları gereği staj yapılan kurumda en az bir Bilgisayar veya Elektrik-Elektronik Mühendisi bulunması zorunludur. Aksi halde başvurunuz onaylanmaz."
			),
			faq(
				"Aynı şirkette ikinci kez staj yapabilir miyim?",
				"Hayır, bölüm staj yönergelerine göre öğrencilerin farklı deneyimler kazanması amacıyla iki stajın farklı kurumlarda yapılması zorunludur."
			),
			faq(
				"Sistemde onaylanan raporumu tekrar güncelleyebilir miyim?",
				"Raporunuz koordinatör tarafından 'Approved' (Onaylandı) durumuna geçtikten sonra sistem kilitlenir ve tekrar güncelleme yapamazsınız. Sadece 'Revision Required' durumunda düzenleme yapabilirsiniz."
			)
		));
	}

	private Faq faq(String question, String answer) {
		// Helper method keeps the seed list readable above.
		Faq faq = new Faq();
		faq.setQuestion(question);
		faq.setAnswer(answer);
		return faq;
	}
}
