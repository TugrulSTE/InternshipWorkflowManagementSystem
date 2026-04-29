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
    // this.loadAllSemesters();
    this.fetchAllData();
    
    // --- YENİ EKLEME: Sayfa yüklendiğinde aktif dönemi backend'den çek ---
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) this.activeSemester = data;
    });
  }

  loadAllSemesters() {
  this.apiService.getSemesters(0, 100).subscribe({
    next: (data: any) => {
      // Backend yapısına göre listeyi al (data.content veya data.semesterResponses olabilir)
      this.semesters = data.content || data.semesterResponses || data || [];
      
      // İlk yüklemede en son dönemi varsayılan olarak seçili yapabiliriz
      if (this.semesters.length > 0 && !this.selectedSemesterId) {
        this.selectedSemesterId = this.semesters[0].semesterId;
      }
    },
    error: (err) => console.error('Dönemler çekilemedi:', err)
  });
}

// Dropdown değiştiğinde tetiklenir
onSemesterChange(event: any) {
  this.selectedSemesterId = +event.target.value;
  console.log("Seçilen Dönem ID:", this.selectedSemesterId);
  
  // SADECE SEÇİLEN DÖNEMİN verilerini getirmek için API'yi yeni parametreyle çağır:
  this.apiService.getReports({ semester_id: this.selectedSemesterId }).subscribe({
    next: (reports) => {
      this.calculateStats(reports);
      // Not: Backend pending assessments ucunu da semester_id'ye göre filtreleyecek şekilde güncellemeli!
    }
  });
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

          // 2. KRİTİK DOKUNUŞ: Dropdown listesine sadece bu aktif dönemi koy!
          this.semesters = [data]; 
          
          // 3. Dropdown'da varsayılan olarak bu seçilsin
          this.selectedSemesterId = data.semesterId || data.semester_id; 

          console.log("Sadece Aktif Dönem Yüklendi ve Seçildi:", this.selectedSemesterId);

          // 4. Dönem belli olduğuna göre verileri (raporları) çekmeye başlayabiliriz
          this.fetchAllData(); 
        }
      },
      error: (err: any) => {
        console.error('Aktif dönem bilgisi alınamadı:', err);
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
            company_name: matchingApp ? matchingApp.company_name : 'Bilinmiyor',
            student_name: matchingApp ? matchingApp.student_name : 'Bilinmiyor'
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
    this.stats.pending = reports.filter(r => r.status === 'SUBMITTED' || r.status === 'PENDING_REVIEW').length;

    if (this.stats.total > 0) {
      this.stats.approvedPercent = (this.stats.approved / this.stats.total) * 100;
      this.stats.rejectedPercent = (this.stats.rejected / this.stats.total) * 100;
      this.stats.pendingPercent = (this.stats.pending / this.stats.total) * 100;
    }
  }

  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];
    if (!this.activeSemester) return [];

    // Tarih kıyaslamalarını garantiye almak için getTime() kullanıyoruz
    const semesterStart = new Date(this.activeSemester.start).getTime();
    const internStart = new Date(assessment.application?.start_date).getTime();

    if (internStart < semesterStart) {
      errors.push(`Staj tarihi (${assessment.application?.start_date}) dönem başlangıcından (${this.activeSemester.start}) önce!`);
    }

    // Kural 2: Öğrenci ID Kontrolü (A.05 simülasyonu)
    if (assessment.application?.student?.userId === 'N/A' || !assessment.application?.student?.userId) {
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
