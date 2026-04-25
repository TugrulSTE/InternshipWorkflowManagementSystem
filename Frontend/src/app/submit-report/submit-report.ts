import { Component, OnInit } from '@angular/core';
import { FormGroup, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../services/api';
import { CommonModule } from '@angular/common';
import { MockApiService } from '../services/mock-data-service';

@Component({
  selector: 'app-submit-report',
  templateUrl: './submit-report.html',
  styleUrls: ['./submit-report.css'],
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule]
})
export class SubmitReport implements OnInit {
  selectedFile: File | null = null;
  editModeId: string | null = null;
  isEdit: boolean = false;
  activeSemesterId: string = '';
  // Tabloya uygun yeni alanlar
  reportForm = new FormGroup({
    company_name: new FormControl('', [Validators.required]),
    company_tax_id: new FormControl('', [Validators.required]),
    supervisor_email: new FormControl('', [Validators.required, Validators.email]),
    start_date: new FormControl('', [Validators.required]),
    end_date: new FormControl('', [Validators.required]),
    attendance_percentage: new FormControl(100, [Validators.required, Validators.min(0), Validators.max(100)])
  });

  // 1. Constructor'ı sınıfın en üstüne aldık (Angular standartı)
  constructor(
    private apiService: ApiService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data: any) => {
        // BACKEND NE YOLLUYORSA KONSOLA YAZDIRALIM Kİ GÖRELİM
        console.log('BACKEND DEN GELEN HAM VERİ:', data);

        // Backend semesterId, semester_id veya id dönüyor olabilir, hepsini deniyoruz:
        const foundId = data?.semesterId || data?.semester_id || data?.id;
        
        if (foundId) {
          this.activeSemesterId = foundId.toString();
          console.log('✅ Başvuru için aktif dönem ID bulundu ve ayarlandı:', this.activeSemesterId);
        } else {
          console.error('❌ Backend veri döndü ama içinde ID bulunamadı! Lütfen DTO isimlerini kontrol et.');
        }
      },
      error: (err) => console.error('Aktif dönem çekilemedi, başvuru yapılamayabilir!', err)
    });
    // Sayfa açıldığında URL'de ID var mı kontrol et (Update/Edit modunda mıyız?)
    this.editModeId = this.route.snapshot.paramMap.get('id');

    if (this.editModeId) {
      this.isEdit = true;
      // Mock Data'dan (veya Api'den) verileri çek ve formu doldur
      this.apiService.getReportById(this.editModeId).subscribe({
        next: (data) => {
          this.reportForm.patchValue({
            company_name: data.company_name,
            company_tax_id: data.company_tax_id,
            supervisor_email: data.supervisor_email,
            start_date: data.start_date,
            end_date: data.end_date
          });
          console.log('Düzenleme modu: Veriler başarıyla çekildi.', data);
        },
        error: (err) => {
          console.error('Kayıt bulunamadı:', err);
          alert('Kayıt bulunamadı, ana sayfaya yönlendiriliyorsunuz.');
          this.router.navigate(['/home']);
        }
      });
    }
  }

  onFileSelected(event: any) {
    try {
      const file: File = event.target.files[0];
      if (!file) return;

      // Hata Yönetimi 1: Sadece PDF
      if (file.type !== 'application/pdf') {
        throw new Error('Sadece PDF formatında dosya yükleyebilirsiniz.');
      }

      // Hata Yönetimi 2: Maksimum 5MB Sınırı
      const maxSize = 5 * 1024 * 1024;
      if (file.size > maxSize) {
        throw new Error('Dosya boyutu 5MB sınırını aşamaz.');
      }

      this.selectedFile = file;
      console.log('Dosya başarıyla seçildi:', this.selectedFile.name);
    } catch (error: any) {
      // Exception Handling (Hata yakalama) gösterimi
      alert('HATA: ' + error.message);
      event.target.value = ''; // Input'u temizle
      this.selectedFile = null;
    }
  }

  onSubmit() {
    // Yeni kayıt modundayken PDF zorunlu, düzenleme modunda eski PDF kalabileceği için esnetiyoruz
    if (this.reportForm.invalid || (!this.selectedFile && !this.editModeId)) {
      alert('Lütfen tüm zorunlu alanları doldurun ve bir PDF dosyası seçin!');
      return;
    }

    const formData = new FormData();

    // Tablodaki FK'leri (Demo 1 için) mockluyoruz
    formData.append('user_id', (1).toString());
    formData.append('semester_id', '2');

    formData.append('company_name', this.reportForm.get('company_name')?.value || '');
    formData.append('company_tax_id', this.reportForm.get('company_tax_id')?.value || '');
    formData.append('supervisor_email', this.reportForm.get('supervisor_email')?.value || '');
    formData.append('start_date', this.reportForm.get('start_date')?.value || '');
    formData.append('end_date', this.reportForm.get('end_date')?.value || '');
    formData.append('attendance_percentage', this.reportForm.get('attendance_percentage')?.value?.toString() || '100');

    if (this.selectedFile) {
      formData.append('report_pdf', this.selectedFile, this.selectedFile.name);
    }

    console.log('Hazırlanan FormData Paketi:');
    formData.forEach((value, key) => {
      console.log(key + ':', value);
    });

    if (this.editModeId) {
      // UPDATE İŞLEMİ (Düzenle Tıklandıysa)
      this.apiService.updateReport(this.editModeId, formData).subscribe({
        next: (response) => {
          console.log('Sunucudan gelen yanıt (Güncelleme):', response);
          alert('Staj raporu başarıyla güncellendi!');
          this.router.navigate(['/home']);
        },
        error: (err) => {
          console.error('Güncelleme sırasında hata oluştu:', err);
          alert('Hata: Backend bağlantısı kurulamadı!');
        }
      });
    } else {
      // CREATE İŞLEMİ (Yeni Başvuru Tıklandıysa)
      this.apiService.postReport(formData).subscribe({
        next: (response) => {
          console.log('Sunucudan gelen yanıt:', response);
          alert('Staj raporu başarıyla kaydedildi!');
          this.router.navigate(['/home']);
        },
        error: (err) => {
          console.error('Gönderim sırasında hata oluştu:', err);
          alert('Hata: Backend bağlantısı kurulamadı!');
        }
      });
    }
  }

  onClear(fileInput: HTMLInputElement){
    this.reportForm.reset();
    this.selectedFile = null;
    fileInput.value = '';
  }
}
