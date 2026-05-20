import { CommonModule } from '@angular/common';
// Parent bileşene haber verebilmek için Output ve EventEmitter eklendi
import { Component, Output, EventEmitter } from '@angular/core'; 
import { FormsModule } from '@angular/forms';
import { RouterLink, Router } from '@angular/router';
import { ApiService } from '../../services/api'; // ApiService added
import { NotificationService } from '../../services/notification_service';

@Component({
  selector: 'app-create-semester',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './create-semester.html', 
  styleUrl: './create-semester.css'
})
export class CreateSemesterComponent {
  // Başarılı işlem sinyalini parent bileşene taşıyacak event
  @Output() creationSuccess = new EventEmitter<void>();

  semesterName = ""; 
  startDate = ""; 
  endDate = ""; 
  deadline = ""; 
  selectedFile: File | null = null;

  constructor(
    private router: Router, 
    private apiService: ApiService,
    private notify: NotificationService // ApiService injected
  ) {}

  onFileSelected(event: any) {
    this.selectedFile = event.target.files[0];
  }

  onSubmit() {
    // Tarihleri kıyaslamak için timestamp değerine çeviriyoruz
    const start = new Date(this.startDate).getTime();
    const end = new Date(this.endDate).getTime();
    const dl = new Date(this.deadline).getTime();

    // 1. Boş Alan Kontrolü
    if (!this.semesterName || !this.startDate || !this.endDate || !this.deadline) {
      this.notify.show("Please fill in all required fields!", "danger");
      return;
    }

    // 2. Tarih Tutarlılık Kontrolü
    if (end < start) {
      this.notify.show("End date cannot be earlier than start date!", "danger");
      return;
    }

    // 3. A.04 Kuralı: Deadline hem başlangıç hem bitişten sonra olmalı
    if (dl <= end) {
      this.notify.show("ERROR (A.04): Report submission deadline must be after the internship end date!", "danger");
      return;
    }

    // 4. Dosya Yükleme Kontrolü
    if (!this.selectedFile) {
      this.notify.show("ERROR (A.05): Please upload the student list!", "danger");
      return;
    }

    // Backend'e gönderilecek veri objesi
    const requestData = {
      term_name: this.semesterName,
      start_date: this.startDate, 
      end_date: this.endDate,
      deadline: this.deadline,
      active: true 
    };

    this.apiService.createSemester(requestData).subscribe({
      next: (response) => {
        this.notify.show("Internship semester created successfully!", "success");
        
        // Dashboard yapısını bozmamak için router yönlendirmesi yerine sinyal gönderiyoruz
        // this.router.navigate(['/coordinator-home']); 
        
        this.creationSuccess.emit(); // Parent bileşeni tetikle
      },
      error: (error) => {
        // Hata durumunda backend'den gelen mesajı logla ve göster
        console.error("Backend error:", error);
        this.notify.show("Backend Error: " + (error.error?.message || "Registration failed."),"danger");
      }
    });
  }
}