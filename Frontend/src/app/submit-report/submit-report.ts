import { Component } from '@angular/core';
import { FormGroup, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';

@Component({
  selector: 'app-submit-report',
  templateUrl: './submit-report.html',
  standalone: true,
  imports: [ReactiveFormsModule]
})
export class SubmitReport {
  selectedFile: File | null = null;

  // Form alanları ER diyagramındaki Internship_Application tablosuna göre güncellendi
  reportForm = new FormGroup({
    company_name: new FormControl('', [Validators.required]),
    company_tax_id: new FormControl('', [Validators.required]), // Tabloda char(10)
    supervisor_email: new FormControl('', [Validators.required, Validators.email]),
    start_date: new FormControl('', [Validators.required]), // Rule engine için eklendi
    end_date: new FormControl('', [Validators.required])     // Rule engine için eklendi
  });

  onFileSelected(event: any) {
    const file: File = event.target.files[0];
    if (file && file.type === 'application/pdf') {
      this.selectedFile = file;
    } else {
      alert('Lütfen geçerli bir PDF dosyası seçin.');
    }
  }

  onSubmit() {
    if (this.reportForm.invalid || !this.selectedFile) {
      alert('Lütfen tüm alanları doldurun ve PDF yükleyin.');
      return;
    }

    const formData = new FormData();
    
    // Tablodaki FK'leri (Demo 1 için) mockluyoruz
    formData.append('user_id', '1'); // Öğrencinin ID'si
    formData.append('semester_id', '1'); // Aktif dönemin ID'si

    Object.keys(this.reportForm.controls).forEach(key => {
      formData.append(key, this.reportForm.get(key)?.value || '');
    });

    formData.append('report_pdf', this.selectedFile, this.selectedFile.name);

    console.log('Backend\'e Giden Veri Hazır!', formData);
    alert('Rapor Gönderildi!');
  }
}