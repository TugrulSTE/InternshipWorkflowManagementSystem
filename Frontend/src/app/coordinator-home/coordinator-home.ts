import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { RouterLink } from '@angular/router';
import { SemesterService } from '../services/semester';


@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './coordinator-home.html'
})
export class CoordinatorHome implements OnInit {
  assessments: any[] = [];
  activeSemester: any = null;

  constructor(private apiService: ApiService, private semesterService: SemesterService) {}

  ngOnInit() {
    this.fetchPendingAssessments();
    
    // --- YENİ EKLEME: Sayfa yüklendiğinde aktif dönemi backend'den çek ---
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) this.activeSemester = data;
    });
  }

  // --- YENİ EKLEME: Backend'deki aktif dönem verisini alıp eşleştirir ---
  loadActiveSemester() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data) => {
        if (data) {
          this.activeSemester = {
            name: data.term_name,
            start: data.start_date,
            end: data.end_date,
            deadline: data.deadline
          };
          console.log("Backend'den aktif dönem yüklendi:', this.activeSemester");
        }
      },
      error: (err) => {
        console.error('Aktif dönem bilgisi alınamadı:', err);
      }
    });
  }

  fetchPendingAssessments() {
  this.apiService.getPendingAssessments().subscribe({
    next: (data) => {
      // Backend'den { assessments: [...] } formatında veri geldiğini varsayıyoruz
      this.assessments = data.assessments || []; 
      console.log('Bekleyen değerlendirmeler:', this.assessments);
    },
    error: (err) => {
      console.error('Değerlendirmeler alınamadı:', err);
      alert('Backend bağlantısı kurulamadı!');
    }
  });
}

// Bu fonksiyon HTML tarafında her satır için çalışacak
  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];

    // Eğer henüz bir dönem oluşturulmadıysa kontrolü geç
    if (!this.activeSemester) return [];

    // Tarih kıyaslamalarını garantiye almak için getTime() kullanıyoruz
    const semesterStart = new Date(this.activeSemester.start).getTime();
    const internStart = new Date(assessment.application?.start_date).getTime();

    // Kural 1: Staj başlangıç tarihi, dönem başlangıcından önce olamaz
    if (internStart < semesterStart) {
      errors.push(`Staj tarihi (${assessment.application?.start_date}) dönem başlangıcından (${this.activeSemester.start}) önce!`);
    }

    // Kural 2: Öğrenci ID Kontrolü (A.05 simülasyonu)
    // Eğer öğrenci ID 'N/A' ise veya listede değilse hata ver
    if (assessment.application?.student?.userId === 'N/A' || !assessment.application?.student?.userId) {
      errors.push("Öğrenci yetkili listede bulunamadı!");
    }

    return errors;
  }

  // Değerlendirme onayla
  approveAssessment(assessment: any) {
    const comment = prompt('Onay açıklaması giriniz:');
    if (!comment) return;

    this.apiService.approveAssessment(assessment.assessmentId, comment).subscribe({
      next: (response) => {
        alert('Değerlendirme başarıyla onaylandı!');
        this.fetchPendingAssessments(); // Listeyi yenile
      },
      error: (err) => {
        console.error('Onay hatası:', err);
        alert('Onay işlemi başarısız!');
      }
    });
  }

  // Değerlendirme reddet
  rejectAssessment(assessment: any) {
    const reason = prompt('Red nedeni giriniz:');
    if (!reason) return;

    this.apiService.rejectAssessment(assessment.assessmentId, reason).subscribe({
      next: (response) => {
        alert('Değerlendirme reddedildi!');
        this.fetchPendingAssessments(); // Listeyi yenile
      },
      error: (err) => {
        console.error('Red hatası:', err);
        alert('Red işlemi başarısız!');
      }
    });
  }

  // PDF indir (şimdilik placeholder)
  downloadPDF(app: any) {
    if (app.report_pdf && app.report_pdf instanceof File) {
        const url = window.URL.createObjectURL(app.report_pdf);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${app.company_name}_Staj_Raporu.pdf`;
        a.click();
        window.URL.revokeObjectURL(url);
    } else {
        alert("Bu başvuru için yüklenmiş bir PDF dosyası bulunamadı (Mock veri olabilir).");
    }
};
}