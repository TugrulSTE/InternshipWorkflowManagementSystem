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
  // Tarihleri kıyaslamak için zaman damgasına (timestamp) çevirmek en garantisidir
  const start = new Date(this.startDate).getTime();
  const end = new Date(this.endDate).getTime();
  const dl = new Date(this.deadline).getTime();

  // 1. Boş Alan Kontrolü
  if (!this.semesterName || !this.startDate || !this.endDate || !this.deadline) {
    alert("Lütfen tüm alanları doldurun!");
    return;
  }

  // 2. Staj Kendi İçinde Tutarlı mı?
  if (end < start) {
    alert("Bitiş tarihi başlangıçtan önce olamaz!");
    return;
  }

  // 3. A.04 Kuralı: Deadline hem start'tan hem end'den sonra olmalı
  // Burada 'dl < end' kontrolü zaten 'dl < start'ı da kapsar (çünkü end > start)
  if (dl <= end) {
    alert("HATA (A.04): Rapor teslim tarihi (Deadline), stajın bitiş tarihinden sonra olmalıdır!");
    return;
  }

  // 4. Dosya Kontrolü
  if (!this.selectedFile) {
    alert("HATA (A.05): Öğrenci listesini yükleyin!");
    return;
  }

  // Backend'e gidecek data
  const requestData = {
    term_name: this.semesterName,
    start_date: this.startDate, 
    end_date: this.endDate,
    deadline: this.deadline,
    active: true 
  };

  this.apiService.createSemester(requestData).subscribe({
    next: (response) => {
      alert("Staj dönemi başarıyla oluşturuldu!");
      this.router.navigate(['/coordinator-home']);
    },
    error: (error) => {
      // Eğer hata hala devam ediyorsa backend'den gelen mesajı görelim
      console.error("Backend hatası:", error);
      alert("Backend Hatası: " + (error.error?.message || "Kayıt yapılamadı."));
    }
  });
  }
}