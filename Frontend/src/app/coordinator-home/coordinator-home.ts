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
  templateUrl: './coordinator-home.html',
  styleUrls: ['./coordinator-home.css']
})
export class CoordinatorHome implements OnInit {
  activeTab: string = 'dashboard'; // 'dashboard' veya 'pending'
  assessments: any[] = [];
  activeSemester: any = null;
  
  // İstatistik Verileri
  stats = {
    total: 0,
    approved: 0,
    rejected: 0,
    pending: 0,
    approvedPercent: 0,
    rejectedPercent: 0,
    pendingPercent: 0
  };

  constructor(private apiService: MockApiService, private semesterService: SemesterService) {}

  ngOnInit() {
    this.fetchAllData();
    this.semesterService.currentSemester.subscribe(data => {
      this.activeSemester = data;
    });
  }

  // Sekme değiştirme fonksiyonu
  switchTab(tabName: string) {
    this.activeTab = tabName;
    this.fetchAllData(); // Sekme değişince verileri yenile
  }

  fetchAllData() {
    // 1. Bekleyen Değerlendirmeleri Çek (Pending sekmesi için)
    this.apiService.getPendingAssessments().subscribe({
      next: (data) => {
        this.assessments = data.assessments || []; 
      },
      error: (err) => console.error('Değerlendirmeler alınamadı:', err)
    });

    // 2. Tüm Raporları Çek ve İstatistikleri Hesapla (Dashboard sekmesi için)
    this.apiService.getReports().subscribe({
      next: (allReports) => {
        this.calculateStats(allReports);
      }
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

    const semesterStart = new Date(this.activeSemester.start);
    const internStart = new Date(assessment.application?.start_date);

    if (internStart < semesterStart) {
      errors.push(`Staj tarihi (${assessment.application?.start_date}) dönem başlangıcından (${this.activeSemester.start}) önce!`);
    }

    if (assessment.application?.student?.userId === 'N/A') {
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

  downloadPDF(app: any) {
    alert("Bu başvuru için yüklenmiş bir PDF dosyası bulunamadı (Mock veri olabilir).");
  }
}