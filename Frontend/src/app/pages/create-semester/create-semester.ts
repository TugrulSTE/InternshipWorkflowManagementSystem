import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, Router } from '@angular/router';
import { SemesterService } from '../../services/semester'; 


@Component({
  selector: 'app-create-semester',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './create-semester.html', 
  styleUrl: './create-semester.css'
})
export class CreateSemesterComponent {
  semesterName = ""; startDate = ""; endDate = ""; deadline = ""; selectedFile: File | null = null;

  constructor(private router: Router, private semesterService: SemesterService) {}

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

    this.semesterService.setSemester({
      name: this.semesterName, start: this.startDate, end: this.endDate
    });

    alert("Staj dönemi başarıyla oluşturuldu!");
    this.router.navigate(['/coordinator-home']);
  }
}