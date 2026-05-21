import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { Router } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';
import { CreateSemesterComponent } from '../pages/create-semester/create-semester';
import { NotificationService } from '../services/notification_service';
import { FormsModule } from '@angular/forms';
@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule, CreateSemesterComponent, FormsModule],
  templateUrl: './coordinator-home.html',
  styleUrls: ['./coordinator-home.css']
})
export class CoordinatorHome implements OnInit {
  activeTab: string = 'dashboard';
  dashboardTableFilter: 'all' | 'pending' | 'approved' | 'rejected' = 'all';
  assessments: any[] = [];
  activeSemester: any = null;
  semesters: any[] = [];
  selectedSemesterId: number | null = null;
  isModalOpen: boolean = false;
  actionComment: string = '';
  isRejection: boolean = false;
  selectedAssessmentId: number | null = null;

  stats = {
    total: 0,
    approved: 0,
    rejected: 0,
    pending: 0,
    approvedPercent: 0,
    rejectedPercent: 0,
    pendingPercent: 0
  };

  constructor(
    public authService: AuthService,
    private router: Router,
    private apiService: ApiService,
    private semesterService: SemesterService,
    private notify: NotificationService
  ) { }

  ngOnInit() {
    this.loadAllSemesters();

    // --- YENİ EKLEME: Sayfa yüklendiğinde aktif dönemi backend'den çek ---
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) {
        this.activeSemester = this.normalizeSemester(data);
      }
    });
  }

  onSemesterCreated() {
    this.activeTab = 'semester';
    this.loadAllSemesters();
    this.loadActiveSemester();
  }

  loadAllSemesters() {
    this.apiService.getSemesters(0, 100).subscribe({
      next: (data: any) => {
        // Backend yapısına göre listeyi al
        let rawSemesters = data.semesters || data.content || data.semesterResponses || (Array.isArray(data) ? data : []);
        this.semesters = rawSemesters.map((s: any) => this.normalizeSemester(s));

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

        this.activeSemester = this.normalizeSemester(data);
        this.selectedSemesterId = this.activeSemester.semesterId;
        this.fetchAllData();
      },
      error: (err: any) => {
        console.error('Aktif dönem bilgisi alınamadı:', err);
        this.fetchAllData();
      }
    });
  }

  switchTab(tabName: string) {
    this.activeTab = tabName;
    this.fetchAllData();
  }

// TÜRKÇE YORUM: Verileri orijinal akışına döndüren, Dashboard ve sekmelerdeki veri karmaşasını çözen güncel fonksiyon
  fetchAllData() {
    if (!this.selectedSemesterId) {
      this.assessments = [];
      this.calculateStats([]);
      return;
    }

    const params = { semester_id: this.selectedSemesterId };

    this.apiService.getReports(params).subscribe(allReports => {
      const reportsList = Array.isArray(allReports) ? allReports : [];

      this.apiService.getPendingAssessments().subscribe(data => {
        const pendingList = data.assessments || data || [];

        // TÜRKÇE YORUM: Tüm veri havuzunu harmanlıyoruz. Rapor listesindeki her elemanın güncel statüsünü ve değerlendirme kaydını eşleştiriyoruz.
        this.assessments = reportsList.map((report: any) => {
          const applicationId = report.applicationId || report.application_id;
          const matchingAssess = pendingList.find((a: any) => (a.applicationId || a.application_id) === applicationId);
          const studentId = report.studentNo || report.student_no || report.studentId || report.student_id ||
            matchingAssess?.studentNo || matchingAssess?.student_no || matchingAssess?.studentId || matchingAssess?.student_id;
          const supervisorEvaluation = this.mapCompletedSupervisorEvaluation(matchingAssess);

          return {
            ...(matchingAssess || {}),
            assessmentId: matchingAssess ? (matchingAssess.assessmentId || matchingAssess.id) : null,
            applicationId,
            studentId,
            company_name: report.companyName || report.company_name,
            companyName: report.companyName || report.company_name,
            startDate: report.startDate || report.start_date,
            endDate: report.endDate || report.end_date,
            
            // TÜRKÇE YORUM: Statü doğrudan rapordan okunuyor. Eğer raporda durum atanmadıysa ve pendingList'te varsa 'PENDING' set edilir.
            status: report.status ? report.status.toLowerCase() : (matchingAssess ? 'pending' : 'unknown'),

            supervisorEvaluation
          };
        });
      });

      this.calculateStats(reportsList);
    });
  }

  private mapCompletedSupervisorEvaluation(assessment: any) {
    if (!assessment || assessment.documentStatus !== 'COMPLETED') {
      return null;
    }

    const engineerName = assessment.engineerName || assessment.engineer_name;
    const attendanceDays = assessment.absentDays ?? assessment.absent_days;
    const finalScore = assessment.grade;

    if (!engineerName || attendanceDays === undefined || attendanceDays === null || finalScore === undefined || finalScore === null) {
      return null;
    }

    return {
      isEngineerPresent: 'evet',
      attendanceDays,
      finalScore
    };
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
    } else {
      this.stats.approvedPercent = 0;
      this.stats.rejectedPercent = 0;
      this.stats.pendingPercent = 0;
    }
  }

  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];

    // Backend'den gelen otomatik kural ihlalleri
    if (assessment.validationErrors && Array.isArray(assessment.validationErrors)) {
      errors.push(...assessment.validationErrors);
    }

    if (!this.activeSemester) return errors;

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

  closeModal() {
    this.isModalOpen = false; 
  }

  prepareAction(assessment: any, isReject: boolean) {
    // Senin orijinal kodundaki gibi direkt assessmentId kullanıyoruz
    this.selectedAssessmentId = assessment.assessmentId || assessment.applicationId; 
    this.isRejection = isReject;
    this.actionComment = '';
    this.isModalOpen = true; 
  }

  submitAction() {
    console.log("Confirm button clicked. Processing ID:", this.selectedAssessmentId);

    // Guard to prevent silent failures
    if (!this.selectedAssessmentId) {
      alert("ERROR: Assessment ID is missing! Cannot proceed. Please check the F12 Console.");
      return;
    }

    // Call the correct API endpoint
    const action$ = this.isRejection
      ? this.apiService.rejectAssessment(this.selectedAssessmentId, this.actionComment)
      : this.apiService.approveAssessment(this.selectedAssessmentId, this.actionComment);

    action$.subscribe({
      next: (res) => {
        console.log("API Action successful:", res);
        const message = this.isRejection ? 'Assessment rejected successfully!' : 'Assessment approved successfully!';
        this.notify.show(message, 'success');
        this.closeModal();
        this.fetchAllData(); 
      },
      error: (err: any) => {
        console.error('API operation failed:', err);
        alert("API request failed. Check the F12 console for details.");
        this.closeModal();
      }
    });
  }

  downloadPDF(assessment: any) {
    const applicationId = assessment.applicationId || assessment.application_id;

    if (!applicationId) {
      this.notify.show('PDF download failed: Application ID not found.', 'danger');
      return;
    }

    const a = document.createElement('a');
    a.href = this.apiService.getReportPdfUrl(applicationId);
    a.download = `${assessment.companyName || assessment.company_name || 'Internship'}_Report.pdf`;
    a.click();
  }

  downloadSupervisorForm(assessment: any) {
    const assessmentId = assessment.assessmentId || assessment.assessment_id || assessment.id;

    if (!assessmentId) {
      this.notify.show('Supervisor report download failed: Assessment ID not found.', 'danger');
      return;
    }

    if (!assessment.supervisorEvaluation) {
      this.notify.show('Supervisor report is not ready yet.', 'info');
      return;
    }

    const a = document.createElement('a');
    a.href = this.apiService.getSupervisorEvaluationPdfUrl(assessmentId);
    a.download = `${assessment.companyName || assessment.company_name || 'Supervisor'}_Supervisor_Report.pdf`;
    a.click();
  }
  onLogout() {
    this.authService.logout().subscribe({
      next: () => {
        this.router.navigate(['/login']);
      }
    });
  }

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
}
