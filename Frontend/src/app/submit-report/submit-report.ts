import { Component, OnInit } from '@angular/core';
import { FormGroup, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../services/api';
import { CommonModule } from '@angular/common';
import { MockApiService } from '../services/mock-data-service';
import { AuthService } from '../services/auth';
import { NotificationService } from '../services/notification_service';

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
  activeSemesterDetails: any = null;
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
    private authService: AuthService,
    private route: ActivatedRoute,
    private router: Router,
    private notify: NotificationService
  ) { }

  ngOnInit() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data: any) => {
        // BACKEND NE YOLLUYORSA KONSOLA YAZDIRALIM Kİ GÖRELİM
        console.log('BACKEND DEN GELEN HAM VERİ:', data);

        // Backend semesterId, semester_id veya id dönüyor olabilir, hepsini deniyoruz:
        const foundId = data?.semesterId || data?.semester_id || data?.id;

        if (foundId) {
          this.activeSemesterId = foundId.toString();
          this.activeSemesterDetails = data; // Taaam buraya tüm veriyi de alıyoruz ki tarihleri bilelim!
          console.log('✅ Başvuru için aktif dönem ID bulundu:', this.activeSemesterId);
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
          this.notify.show('Kayıt bulunamadı, ana sayfaya yönlendiriliyorsunuz.', "info");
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
      this.notify.show('HATA: ' + error.message,"danger");
      event.target.value = ''; // Input'u temizle
      this.selectedFile = null;
    }
  }

  onSubmit() {
    // 1. Önce kuralları çekiyoruz
    this.apiService.getSystemRules().subscribe(rules => {
      const startDate = this.reportForm.get('start_date')?.value;
      const endDate = this.reportForm.get('end_date')?.value;

      // --- KURAL KONTROLÜ BAŞLAR ---
      if (startDate && endDate) {
        const start = new Date(startDate);
        const end = new Date(endDate);
        const diffTime = Math.abs(end.getTime() - start.getTime());
        const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));

        if (diffDays < rules.minDays) {
          this.notify.show(`HATA: Sistem kurallarına göre staj süresi en az ${rules.minDays} gün olmalıdır. Sizin stajınız ${diffDays} gün sürüyor.`, "danger");
          return; // Burada return yapınca artık alttaki kodlar (gönderme işlemi) çalışmaz!
        }
        if (this.activeSemesterDetails) {
          const semStart = new Date(this.activeSemesterDetails.start_date || this.activeSemesterDetails.startDate);
          const semEnd = new Date(this.activeSemesterDetails.end_date || this.activeSemesterDetails.endDate);

          if (start < semStart || end > semEnd) {
            this.notify.show(`HATA: Seçtiğiniz staj tarihleri aktif staj döneminin dışında kalamaz! Lütfen belirtilen aralıkta bir tarih seçin.`, "danger");
            return;
          }
        }
      }

      // --- FORM GEÇERLİLİK KONTROLÜ ---
      if (this.reportForm.invalid || (!this.selectedFile && !this.editModeId)) {
        this.notify.show('Lütfen tüm zorunlu alanları doldurun ve bir PDF dosyası seçin!',"danger");
        return;
      }

      // 2. EĞER BURAYA KADAR GELDİYSEK; KONTROLLERDEN GEÇTİK DEMEKTİR. 
      // ŞİMDİ PAKETİ HAZIRLAYIP GÖNDEREBİLİRİZ.

      const currentUserId = this.authService.currentUser?.userId;
      if (!currentUserId) {
        this.notify.show('Hata: Oturum bilgisi bulunamadi. Lutfen tekrar giris yapin.',"danger");
        return;
      }

      if (!this.activeSemesterId) {
        this.notify.show('Hata: Aktif akademik donem bulunamadi. Lutfen yonetici tarafindan aktif donem tanimlandigini kontrol edin.',"info");
        return;
      }

      const formData = new FormData();
      formData.append('user_id', currentUserId.toString());

      // KRİTİK DÜZELTME: Hardcoded '2' yerine bulduğumuz aktif dönem ID'sini basıyoruz
      formData.append('semester_id', this.activeSemesterId);

      formData.append('company_name', this.reportForm.get('company_name')?.value || '');
      formData.append('company_tax_id', this.reportForm.get('company_tax_id')?.value || '');
      formData.append('supervisor_email', this.reportForm.get('supervisor_email')?.value || '');
      formData.append('start_date', this.reportForm.get('start_date')?.value || '');
      formData.append('end_date', this.reportForm.get('end_date')?.value || '');
      formData.append('attendance_percentage', this.reportForm.get('attendance_percentage')?.value?.toString() || '100');

      if (this.selectedFile) {
        formData.append('report_pdf', this.selectedFile, this.selectedFile.name);
      }

      // API ÇAĞRISI (İçeride güvenli bir şekilde yapıyoruz)
      if (this.editModeId) {
        this.apiService.updateReport(this.editModeId, formData).subscribe({
          next: () => {
            this.notify.show('Staj raporu başarıyla güncellendi!', "success");
            this.router.navigate(['/home']);
          },
          error: (err) => alert(`Hata: ${this.getErrorMessage(err, 'Guncelleme yapilamadi!')}`)
        });
      } else {
        this.apiService.postReport(formData).subscribe({
          next: () => {
            this.notify.show('Staj raporu başarıyla kaydedildi!',"success");
            this.router.navigate(['/home']);
          },
          error: (err) => alert(`Hata: ${this.getErrorMessage(err, 'Rapor gonderilemedi!')}`)
        });
      }

    }); // getSystemRules subscribe sonu
  }

  private getErrorMessage(error: any, fallback: string): string {
    return error?.error?.message || error?.message || fallback;
  }

  onClear(fileInput: HTMLInputElement) {
    this.reportForm.reset();
    this.selectedFile = null;
    fileInput.value = '';
  }
}
