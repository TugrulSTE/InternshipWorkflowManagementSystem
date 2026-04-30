import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { Router, RouterLink } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './coordinator-home.html',
  styleUrls: ['./coordinator-home.css']
})
export class CoordinatorHome implements OnInit {
  activeTab: string = 'dashboard'; 
  assessments: any[] = [];
  activeSemester: any = null;
  semesters: any[] = [];
  selectedSemesterId: number | null = null;
  
  stats = {
    total: 0,
    approved: 0,
    rejected: 0,
    pending: 0,
    approvedPercent: 0,
    rejectedPercent: 0,
    pendingPercent: 0
  };

  constructor(public authService: AuthService, private router: Router, private apiService: ApiService, private semesterService: SemesterService) {}

  ngOnInit() {
    this.loadAllSemesters();
    
    // --- YENİ EKLEME: Sayfa yüklendiğinde aktif dönemi backend'den çek ---
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) this.activeSemester = data;
    });
  }

  loadAllSemesters() {
  this.apiService.getSemesters(0, 100).subscribe({
    next: (data: any) => {
      // Backend yapısına göre listeyi al
      this.semesters = data.semesters || data.content || data.semesterResponses || (Array.isArray(data) ? data : []);
      
      // İlk yüklemede en son dönemi varsayılan olarak seçili yapabiliriz
      if (this.semesters.length > 0 && !this.selectedSemesterId) {
        this.selectedSemesterId = this.semesters[0].semesterId || this.semesters[0].semester_id;
      }
    },
    error: (err) => console.error('Dönemler çekilemedi:', err)
  });
}

// Dropdown değiştiğinde tetiklenir
onSemesterChange(event: any) {
  this.selectedSemesterId = Number(event.target.value);
  console.log("Seçilen Dönem ID:", this.selectedSemesterId, "Ham Değer:", event.target.value);
  
  // Tüm verileri (raporlar ve pending listesi) yeni döneme göre çek
  this.fetchAllData();
}
  loadActiveSemester() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data: any) => {
        if (data) {
          // 1. Üstteki mavi bilgi banner'ı için veriyi hazırla
          this.activeSemester = {
            name: data.termName || data.term_name,
            start: data.startDate || data.start_date,
            end: data.endDate || data.end_date,
            deadline: data.deadline
          };

          // 2. KRİTİK DOKUNUŞ: Dropdown listesine sadece bu aktif dönemi koymayı kaldırıyoruz, tüm dönemler gözükecek
          // this.semesters = [data]; 
          
          // 3. Dropdown'da varsayılan olarak bu seçilsin
          this.selectedSemesterId = data.semesterId || data.semester_id; 

          console.log("Sadece Aktif Dönem Yüklendi ve Seçildi:", this.selectedSemesterId);

          // 4. Dönem belli olduğuna göre verileri (raporları) çekmeye başlayabiliriz
          this.fetchAllData(); 
        }
      },
      error: (err: any) => {
        console.error('Aktif dönem bilgisi alınamadı:', err);
        this.fetchAllData();
      }
    });
  }

  // Sekme değiştirme fonksiyonu
  switchTab(tabName: string) {
    this.activeTab = tabName;
    this.fetchAllData(); // Sekme değişince verileri yenile
  }

  fetchAllData() {
    // Eğer bir dönem seçiliyse onu gönder, yoksa boş gönder (Backend fallback yapsın)
    const params = this.selectedSemesterId ? { semester_id: this.selectedSemesterId } : {};

    this.apiService.getReports(params).subscribe(allReports => {
      // Bekleyen assessment'ları çek
      this.apiService.getPendingAssessments().subscribe(data => {
        const pendingList = data.assessments || data || [];
        
        // İki listeyi eşleştir
        this.assessments = pendingList.map((assess: any) => {
          const matchingApp = allReports.find((r: any) => (r.applicationId || r.application_id) === assess.applicationId);
          return {
            ...assess,
            company_name: matchingApp ? (matchingApp.companyName || matchingApp.company_name) : 'Bilinmiyor',
            student_name: matchingApp ? (matchingApp.studentName || matchingApp.student_name) : 'Bilinmiyor',
            startDate: matchingApp ? matchingApp.startDate : null,
            endDate: matchingApp ? matchingApp.endDate : null
          };
        });
      });
      
      // Dashboard İstatistikleri
      this.calculateStats(allReports);
    });
  }

  calculateStats(reports: any[]) {
    this.stats.total = reports.length;
    this.stats.approved = reports.filter(r => r.status === 'APPROVED').length;
    this.stats.rejected = reports.filter(r => r.status === 'REJECTED').length;
    this.stats.pending = reports.filter(r => 
      r.status === 'SUBMITTED' || 
      r.status === 'PENDING_REVIEW' ||
      r.status === 'AUTOMATICALLY_VALIDATED' ||
      r.status === 'VALIDATION_FAILED'
    ).length;

    if (this.stats.total > 0) {
      this.stats.approvedPercent = (this.stats.approved / this.stats.total) * 100;
      this.stats.rejectedPercent = (this.stats.rejected / this.stats.total) * 100;
      this.stats.pendingPercent = (this.stats.pending / this.stats.total) * 100;
    }
  }

  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];
    
    // Backend'den gelen otomatik kural ihlalleri
    if (assessment.validationErrors && Array.isArray(assessment.validationErrors)) {
        errors.push(...assessment.validationErrors);
    }

    if (!this.activeSemester) return errors;

    // Tarih kıyaslamalarını garantiye almak için getTime() kullanıyoruz
    const semesterStart = new Date(this.activeSemester.start).getTime();
    
    if (assessment.startDate) {
      const internStart = new Date(assessment.startDate).getTime();
      if (internStart < semesterStart) {
        errors.push(`Staj tarihi (${assessment.startDate}) dönem başlangıcından (${this.activeSemester.start}) önce!`);
      }
    }

    // Kural 2: Öğrenci ID Kontrolü (A.05 simülasyonu)
    if (assessment.studentId === 'N/A' || !assessment.studentId) {
      errors.push("Öğrenci yetkili listede bulunamadı!");
    }

    return errors;
  }

  approveAssessment(assessment: any) {
    const comment = prompt('Onay açıklaması giriniz:');
    if (!comment) return;

    this.apiService.approveAssessment(assessment.assessmentId, comment).subscribe({
      next: () => {
        alert('Değerlendirme başarıyla onaylandı!');
        this.fetchAllData(); // Listeyi ve istatistikleri yenile
      }
    });
  }

  rejectAssessment(assessment: any) {
    const reason = prompt('Red nedeni giriniz:');
    if (!reason) return;

    this.apiService.rejectAssessment(assessment.assessmentId, reason).subscribe({
      next: () => {
        alert('Değerlendirme reddedildi!');
        this.fetchAllData(); // Listeyi ve istatistikleri yenile
      }
    });
  }

  downloadPDF(assessment: any) {
  const applicationId = assessment.applicationId || assessment.application_id;

  if (!applicationId) {
    alert('PDF indirilemedi: basvuru ID bulunamadi.');
    return;
  }

  const a = document.createElement('a');
  a.href = this.apiService.getReportPdfUrl(applicationId);
  a.download = `${assessment.companyName || assessment.company_name || 'Staj'}_Raporu.pdf`;
  a.click();
}

// Yardımcı Fonksiyon 2: İndirme İşlemi
private saveFile(blob: Blob, companyName: string) {
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${companyName || 'Staj'}_Raporu.pdf`;
  a.click();
  window.URL.revokeObjectURL(url);
}
  onLogout() {
  this.authService.logout().subscribe({
    next: () => {
      this.router.navigate(['/login']); // Çıkış başarılıysa login'e fırlat
    }
  });
}

}
