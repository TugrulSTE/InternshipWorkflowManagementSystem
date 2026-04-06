import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MockApiService } from '../services/mock-data-service';

@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './coordinator-home.html'
})
export class CoordinatorHome implements OnInit {
  applications: any[] = [];

  constructor(private apiService: MockApiService) {}

  ngOnInit() {
    this.fetchApplications();
  }

  fetchApplications() {
    this.apiService.getReports().subscribe({
      next: (data) => {
        // Gelen veriye frontend tarafında Rule Engine analizi ekliyoruz
        this.applications = data.map(app => {
          const days = this.calculateWorkingDays(app.start_date, app.end_date);
          return {
            ...app,
            calculatedDays: days,
            ruleViolation: days < 20 // 20 günden azsa kural ihlali var!
          };
        });
      }
    });
  }

  // Basit tarih farkı hesaplama (Rule Engine Core)
  calculateWorkingDays(start: string, end: string): number {
    if (!start || !end) return 0;
    const s = new Date(start);
    const e = new Date(end);
    const diffTime = Math.abs(e.getTime() - s.getTime());
    return Math.ceil(diffTime / (1000 * 60 * 60 * 24));
  }

  // Statü değiştirme butonlarına tıklandığında çalışır
  changeStatus(id: string, newStatus: string) {
    this.apiService.updateStatus(id, newStatus).subscribe(() => {
      alert(`Öğrencinin başvurusu "${newStatus}" olarak güncellendi.`);
      this.fetchApplications(); // Tabloyu yenile
    });
  }

  // CoordinatorHome class içine ekle:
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
}
}