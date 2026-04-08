import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';

@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './coordinator-home.html'
})
export class CoordinatorHome implements OnInit {
  assessments: any[] = [];

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.fetchPendingAssessments();
  }

  fetchPendingAssessments() {
    this.apiService.getPendingAssessments().subscribe({
      next: (data) => {
        this.assessments = data.assessments || [];
        console.log('Bekleyen değerlendirmeler:', this.assessments);
      },
      error: (err) => {
        console.error('Değerlendirmeler alınamadı:', err);
        alert('Backend bağlantısı kurulamadı!');
      }
    });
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
  downloadPDF(assessment: any) {
    alert('PDF indirme özelliği yakında eklenecek!');
  }
}
