import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { Router, RouterLink } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';
import { CreateSemesterComponent } from '../pages/create-semester/create-semester';

@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule, RouterLink, CreateSemesterComponent],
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
    // --- DEĞİŞİKLİK: Tablonun dolması için bu fonksiyonu aktif hale getirdim ---
    this.loadAllSemesters(); 
    this.fetchAllData();
    
    // --- YENİ EKLEME: Sayfa yüklendiğinde aktif dönemi backend'den çek ---
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) this.activeSemester = this.normalizeSemester(data);
    });
  }

  // --- DEĞİŞİKLİK: Çocuk bileşenden gelen başarılı sinyali sonrası çalışacak fonksiyon ---
  onSemesterCreated() {
    this.activeTab = 'semester'; // View'ı otomatik olarak liste sekmesine çevirir
    this.loadAllSemesters();      // Tabloyu backend'den gelen yeni verilerle yeniler
    this.loadActiveSemester();   // Üstteki mavi banner bilgisini günceller
  }

  loadAllSemesters() {
    this.apiService.getSemesters(0, 100).subscribe({
      next: (data: any) => {
        // Backend yapısına göre listeyi al (data.content veya data.semesterResponses olabilir)
        const semesterList = data?.semesters || data?.content || data?.semesterResponses || data || [];
        this.semesters = Array.isArray(semesterList)
          ? semesterList.map((semester: any) => this.normalizeSemester(semester))
          : [];
        
        // İlk yüklemede en son dönemi varsayılan olarak seçili yapabiliriz
        if (this.semesters.length > 0 && !this.selectedSemesterId) {
          this.selectedSemesterId = this.semesters[0].semesterId;
        }
      },
      error: (err) => console.error('Semesters could not be loaded:', err)
    });
  }

// Dropdown değiştiğinde tetiklenir
onSemesterChange(event: any) {
  this.selectedSemesterId = +event.target.value;
  console.log("Selected Semester ID:", this.selectedSemesterId);
  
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
          this.activeSemester = this.normalizeSemester(data);

          // --- DEĞİŞİKLİK: Tüm tabloyu tek bir veriyle ezen satırı kaldırdım ---
          // this.semesters = [data]; // <-- Bu satır tablonun boş kalmasına neden oluyordu
          
          // 3. Dropdown'da varsayılan olarak bu seçilsin
          this.selectedSemesterId = this.activeSemester.semesterId; 

          console.log("Active semester loaded:", this.selectedSemesterId);

          // 4. Dönem belli olduğuna göre verileri (raporları) çekmeye başlayabiliriz
          this.fetchAllData(); 
        }
      },
      error: (err: any) => {
        console.error('Active semester information could not be retrieved:', err);
      }
    });
  }

  // Sekme değiştirme fonksiyonu
  private normalizeSemester(semester: any) {
    return {
      ...semester,
      semesterId: semester.semesterId || semester.semester_id || semester.id,
      name: semester.name || semester.termName || semester.term_name,
      termName: semester.termName || semester.term_name || semester.name,
      start: semester.start || semester.startDate || semester.start_date,
      end: semester.end || semester.endDate || semester.end_date,
      deadline: semester.deadline || semester.applicationDeadline || semester.application_deadline,
      active: semester.active === true
    };
  }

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
            company_name: matchingApp ? (matchingApp.company_name || matchingApp.companyName) : 'Unknown',
            student_name: matchingApp ? matchingApp.student_name : 'Unknown'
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
    } else {
      this.stats.approvedPercent = 0;
      this.stats.rejectedPercent = 0;
      this.stats.pendingPercent = 0;
    }
  }

  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];
    if (!this.activeSemester) return [];

    // Tarih kıyaslamalarını garantiye almak için getTime() kullanıyoruz
    const semesterStart = new Date(this.activeSemester.start).getTime();
    const internStart = new Date(assessment.application?.start_date).getTime();

    if (internStart < semesterStart) {
      errors.push(`Internship date (${assessment.application?.start_date}) is before semester start (${this.activeSemester.start})!`);
    }

    // Kural 2: Öğrenci ID Kontrolü (A.05 simülasyonu)
    if (assessment.application?.student?.userId === 'N/A' || !assessment.application?.student?.userId) {
      errors.push("Student not found in the authorized list!");
    }

    return errors;
  }

  approveAssessment(assessment: any) {
    const comment = prompt('Enter approval comment:');
    if (!comment) return;

    this.apiService.approveAssessment(assessment.assessmentId, comment).subscribe({
      next: () => {
        alert('Assessment approved successfully!');
        this.fetchAllData(); // Listeyi ve istatistikleri yenile
      }
    });
  }

  rejectAssessment(assessment: any) {
    const reason = prompt('Enter rejection reason:');
    if (!reason) return;

    this.apiService.rejectAssessment(assessment.assessmentId, reason).subscribe({
      next: () => {
        alert('Assessment rejected!');
        this.fetchAllData(); // Listeyi ve istatistikleri yenile
      }
    });
  }

  downloadPDF(assessment: any) {
  const applicationId = assessment.applicationId || assessment.application_id;

  if (!applicationId) {
    alert('PDF download failed: Application ID not found.');
    return;
  }

  const a = document.createElement('a');
  a.href = this.apiService.getReportPdfUrl(applicationId);
  a.download = `${assessment.companyName || assessment.company_name || 'Internship'}_Report.pdf`;
  a.click();
}

// Yardımcı Fonksiyon 2: İndirme İşlemi
private saveFile(blob: Blob, companyName: string) {
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${companyName || 'Internship'}_Report.pdf`;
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
