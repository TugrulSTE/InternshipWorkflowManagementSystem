import { Component } from '@angular/core';
import { FormGroup, FormControl, ReactiveFormsModule } from '@angular/forms';
import { ApiService } from '../services/api';


@Component({
  selector: 'app-submit-report',
  templateUrl: './submit-report.html',
  styleUrls: ['./submit-report.css'],
  standalone: true,
  imports: [ReactiveFormsModule]
})
export class SubmitReport {
  reportForm = new FormGroup({
    studentName: new FormControl(''),
    studentClass: new FormControl(''),
    studentNumber: new FormControl(''),
    companyName: new FormControl(''),
    companyAddress: new FormControl(''),
    reportDetails: new FormControl('') // Bu senin önceki detay alanın
  });

  constructor(private apiService: ApiService) {}

  onSubmit() {
    // Sadece form boş değilse gönderelim
    if (this.reportForm.valid) {
      console.log("Backend'e gönderilen veriler:', this.reportForm.value");

      // 2. Servis üzerinden POST isteğini başlatıyoruz
      this.apiService.postReport(this.reportForm.value).subscribe({
        next: (response) => {
          // Başarılı olursa burası çalışır
          console.log('Sunucudan gelen yanıt:', response);
          alert('Staj raporu başarıyla kaydedildi!');
          // İstersen formu temizleyebilirsin:
          // this.reportForm.reset();
        },
        error: (err) => {
          // Hata (CORS, 404, 500 vb.) olursa burası çalışır
          console.error('Gönderim sırasında hata oluştu:', err);
          alert('Hata: Backend (localhost:8080) bağlantısı kurulamadı!');
        }
      });
    }
  }
}