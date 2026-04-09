import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, Router } from '@angular/router';
import { ApiService } from '../../services/api'; // ApiService eklendi

@Component({
  selector: 'app-create-semester',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './create-semester.html', 
  styleUrl: './create-semester.css'
})
export class CreateSemesterComponent {
  semesterName = ""; 
  startDate = ""; 
  endDate = ""; 
  deadline = ""; 
  selectedFile: File | null = null;

  constructor(
    private router: Router, 
    private apiService: ApiService // ApiService enjekte edildi
  ) {}

  onFileSelected(event: any) {
    this.selectedFile = event.target.files[0];
  }

  onSubmit() {
    const start = new Date(this.startDate);
    const end = new Date(this.endDate);
    const dl = new Date(this.deadline);

    if (!this.semesterName || !this.startDate || !this.endDate || !this.deadline) {
      alert("Lütfen tüm alanları doldurun!"); return;
    }
    if (end < start) {
      alert("Bitiş tarihi başlangıçtan önce olamaz!"); return;
    }
    if (dl < start) {
      alert("HATA (A.04): Deadline staj başlangıcından önce olamaz!"); return;
    }
    if (!this.selectedFile) {
      alert("HATA (A.05): Öğrenci listesini yükleyin!"); return;
    }

    // Backend'in beklediği JSON formatı (AcademicSemesterRequest DTO'suna uygun olmalı)
    // Not: Backend DTO'sunda term_name, start_date, end_date vb. isimler kullanılmış olabilir.
    // Eğer backend DTO'sunda öğrenci listesi excel'i eklenmemişse, şimdilik sadece text datayı gönderiyoruz.
    const requestData = {
      term_name: this.semesterName,
      // Tarih formatının YYYY-MM-DD olduğundan emin olun (HTML date input'u genelde bu formatı verir)
      start_date: this.startDate, 
      end_date: this.endDate,
      active: true // Yeni oluşturulan dönemi varsayılan olarak aktif yap
    };

    // Gerçek Backend Çağrısı
    this.apiService.createSemester(requestData).subscribe({
      next: (response) => {
        console.log("Semester created:", response);
        alert("Staj dönemi başarıyla oluşturuldu ve veritabanına kaydedildi!");
        this.router.navigate(['/coordinator-home']);
      },
      error: (error) => {
        console.error("Backend hatası:", error);
        // Hata mesajını alert ile göster
        alert("Hata oluştu: " + (error.error?.message || "Bağlantı kurulamadı."));
      }
    });
  }
}