import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import {
  ApiService,
  SupervisorCodeRequestResult,
  SupervisorCodeVerificationResult,
  SupervisorDocumentDraft,
  SupervisorTokenVerification
} from '../services/api';

@Component({
  selector: 'app-supervisor-verify-token',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './supervisor-verify-token.html',
  styleUrls: ['./supervisor-verify-token.css']
})
export class SupervisorVerifyToken implements OnInit {
  // RAM / Hafıza Adresleme Anahtarları (SessionStorage için pointer tanımları)
  private readonly accessTokenStorageKey = 'supervisor_access_token';
  private readonly accessTokenExpiryStorageKey = 'supervisor_access_token_expires_at';
  private readonly rawTokenStorageKey = 'supervisor_raw_token';

  // State Machine Flagleri (Durum Makinesi Durum Bitleri)
  isLoading = true;               // Durum 0: İlk link kontrolü aktif mi?
  isCodeSending = false;           // Durum 1: OTP kodu talep ediliyor mu?
  isCodeVerifying = false;         // Durum 2: OTP kodu doğrulanıyor mu?
  isDocumentLoading = false;       // Durum 3: DB'den taslak verisi çekiliyor mu?
  isDraftSaving = false;           // Durum 4: DB'ye taslak yazılıyor mu?
  isSupervisorVerified = false;    // Genel Flag: Kullanıcı doğrulandı ve form kilidi açıldı mı?

  // UI İletişim Bufferları (Ekranda gösterilecek metinler)
  errorMessage = '';
  codeErrorMessage = '';
  draftMessage = '';
  draftErrorMessage = '';
  
  // Sinyal Registerları (Hafızada tutulan anlık veriler)
  token = '';                     // URL'den okunan ham geçici token
  verificationCode = '';          // Yetkilinin ekrana girdiği 6 haneli OTP kodu
  verifiedAccessExpiresAt = '';   // Oturumun ne zaman sonlanacağını tutan timestamp

  // Veri Nesneleri (Data Structures)
  tokenDetails: SupervisorTokenVerification | null = null;
  codeRequest: SupervisorCodeRequestResult | null = null;
  verifiedResult: SupervisorCodeVerificationResult | null = null;
  documentDraft: SupervisorDocumentDraft | null = null;

  // CONTROL REGISTER MAP: HTML'deki form inputlarının TS'deki register karşılıkları
  documentForm = new FormGroup({
    engineer_name: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    engineer_profession: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    engineer_department: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    supervisor_department: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    grade: new FormControl(0, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(0), Validators.max(100)]
    }),
    absent_days: new FormControl(0, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(0)]
    }),
    company_comment: new FormControl('', { nonNullable: true }),
    
    // YENİ EKLEDİĞİMİZ ALANLAR (HTML'deki yeni inputların sinyal hatları)
    discipline_score: new FormControl('1', { nonNullable: true }), // Performans tablosundaki radyo butonları
    is_successful: new FormControl('true', { nonNullable: true })  // Staj başarılı mı? (Yes/No)
  });

  constructor(
    private route: ActivatedRoute,
    private apiService: ApiService
  ) {}

  // INTERRUPT VÖKTÖRÜ: Sayfa ilk yüklendiğinde otomatik tetiklenen başlangıç kodu
  ngOnInit() {
    // 1. URL parametrelerinden '?token=...' değerini oku (Sniffing)
    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) {
      this.isLoading = false;
      this.errorMessage = 'Supervisor token is missing.';
      return;
    }
    this.token = token;

    // 2. Ham token'ı backend'e gönderip "Bu link geçerli mi?" testi yap (GET Request)
    this.apiService.verifySupervisorToken(token).subscribe({
      next: (details) => {
        this.tokenDetails = details;
        this.isLoading = false;
        // Eğer yetkili daha önce giriş yaptıysa, oturumu hafızadan geri yüklemeyi dene
        this.restoreVerifiedAccess();
      },
      error: (error) => {
        this.errorMessage = error?.error?.message || 'Supervisor token could not be verified.';
        this.isLoading = false;
      }
    });
  }

  // TX-RX: "Send Code" butonuna basıldığında çalışan fonksiyon (OTP Sinyali)
  requestCode() {
    if (!this.token || this.isCodeSending) return; // Koruma kilidi (Aynı anda iki kez basılmasın)

    this.codeErrorMessage = '';
    this.isCodeSending = true;

    // Backend'e "Mail adresine 6 haneli kod üret ve at" emrini veriyoruz
    this.apiService.requestSupervisorCode(this.token).subscribe({
      next: (result) => {
        this.codeRequest = result;
        this.verificationCode = ''; // Kod giriş kutusunu temizle
        this.isCodeSending = false;
      },
      error: (error) => {
        this.codeErrorMessage = error?.error?.message || 'Verification code could not be sent.';
        this.isCodeSending = false;
      }
    });
  }

  // HANDSHAKE: Yetkili 6 haneli kodu yazıp "Verify" dediğinde çalışan doğrulama fonksiyonu
  verifyCode() {
    if (!this.token || this.isCodeVerifying) return;

    this.codeErrorMessage = '';
    this.isCodeVerifying = true;

    // Ham token ve girilen kodu kontrol etmesi için backend'e pushla
    this.apiService.verifySupervisorCode(this.token, this.verificationCode).subscribe({
      next: (result) => {
        this.verifiedResult = result;
        this.tokenDetails = result.internship;
        this.isSupervisorVerified = true; // KİLİT AÇILDI: Form artık görünür
        this.verifiedAccessExpiresAt = result.access_token_expires_at;

        // BEYAN: Backend'den gelen asıl "Giriş Anahtarını" tarayıcının geçici RAM'ine kaydet
        sessionStorage.setItem(this.accessTokenStorageKey, result.supervisor_access_token);
        sessionStorage.setItem(this.accessTokenExpiryStorageKey, result.access_token_expires_at);
        sessionStorage.setItem(this.rawTokenStorageKey, this.token);

        // Kilit açıldığına göre veritabanında önceden kalan taslak kayıt varsa ekrana yükle
        this.loadDocumentDraft(result.supervisor_access_token);
        this.isCodeVerifying = false;
      },
      error: (error) => {
        this.codeErrorMessage = error?.error?.message || 'Verification code could not be verified.';
        this.isCodeVerifying = false;
      }
    });
  }

  // DATA WRITE: "Save Draft" butonuna basıldığında DB'ye veri yazan lojik
  saveDocumentDraft() {
    this.submitDocument('draft');
  }

  completeDocument() {
    this.submitDocument('complete');
  }

  private submitDocument(mode: 'draft' | 'complete') {
    // 1. Yazılımsal Validasyon Denetimi (Örn: Not 100'den büyük mü, boş alan var mı?)
    if (this.documentForm.invalid) {
      this.documentForm.markAllAsTouched(); // Hatalı inputları kırmızıya boya
      this.draftErrorMessage = 'Please fill the required document fields.';
      this.draftMessage = '';
      return;
    }

    // 2. RAM Kontrolü: Tarayıcı hafızasındaki giriş anahtarını oku
    const supervisorAccessToken = sessionStorage.getItem(this.accessTokenStorageKey);
    if (!supervisorAccessToken) {
      this.draftErrorMessage = 'Supervisor access token is missing. Please verify the code again.';
      this.draftMessage = '';
      this.isSupervisorVerified = false; // Oturumu kapat, kilidi tekrar devreye sok
      return;
    }

    // 3. Register Değerlerini Çek
    const values = this.documentForm.getRawValue();
    this.isDraftSaving = true;
    this.draftErrorMessage = '';
    this.draftMessage = '';

    // 4. JSON Paketini Hazırla ve POST İsteğiyle DB'ye Yaz (Write to Table)
    const payload = {
      supervisor_access_token: supervisorAccessToken,
      engineer_name: values.engineer_name,
      engineer_profession: values.engineer_profession,
      engineer_department: values.engineer_department,
      supervisor_department: values.supervisor_department,
      grade: Number(values.grade),
      absent_days: Number(values.absent_days),
      company_comment: values.company_comment
      // NOT: Eğer backend yeni alanları (discipline, is_successful) destekleyecek şekilde 
      // güncellenirse buraya ekleme yapabilirsin.
    };

    const request$ = mode === 'complete'
      ? this.apiService.completeSupervisorDocument(payload)
      : this.apiService.saveSupervisorDocumentDraft(payload);

    request$.subscribe({
      next: (draft) => {
        this.documentDraft = draft;
        this.patchDocumentForm(draft); // Gelen güncel veriyi ekrana sabitle
        this.draftMessage = mode === 'complete' ? 'Evaluation Completed' : 'Documents Draft Saved';
        this.isDraftSaving = false;
      },
      error: (error) => {
        this.draftErrorMessage = error?.error?.message || 'Document could not be saved.';
        this.isDraftSaving = false;
      }
    });
  }

  // MEMORY RESTORE: Sayfa yenilendiğinde (F5) yetkilinin oturumunu hafızadan geri getiren kod
  private restoreVerifiedAccess() {
    const storedRawToken = sessionStorage.getItem(this.rawTokenStorageKey);
    const supervisorAccessToken = sessionStorage.getItem(this.accessTokenStorageKey);
    const accessTokenExpiresAt = sessionStorage.getItem(this.accessTokenExpiryStorageKey);

    // Hafızada anahtar yoksa veya yetkili başka bir öğrencinin linkine tıklayıp geldiyse iptal et
    if (!supervisorAccessToken || !accessTokenExpiresAt || storedRawToken !== this.token) {
      return;
    }
    // Watchdog Timer / Zaman Aşımı Kontrolü: 30 dakikalık oturum süresi dolduysa hafızayı temizle
    if (new Date(accessTokenExpiresAt).getTime() <= Date.now()) {
      this.clearStoredSupervisorAccess();
      return;
    }

    // Her şey sağlamsa şifre ekranını bypass et ve direkt formu aç
    this.isSupervisorVerified = true;
    this.verifiedAccessExpiresAt = accessTokenExpiresAt;
    this.loadDocumentDraft(supervisorAccessToken);
  }

  // DATA READ: Veritabanından mevcut taslağı okuyan fonksiyon (Fetch from DB)
  private loadDocumentDraft(supervisorAccessToken: string) {
    this.isDocumentLoading = true;
    this.draftErrorMessage = '';

    this.apiService.getSupervisorDocumentDraft(supervisorAccessToken).subscribe({
      next: (draft) => {
        this.documentDraft = draft;
        this.patchDocumentForm(draft); // Gelen verileri HTML inputlarına yaz
        this.isDocumentLoading = false;
      },
      error: (error) => {
        this.draftErrorMessage = error?.error?.message || 'Document draft could not be loaded.';
        this.isDocumentLoading = false;
        this.isSupervisorVerified = false;
        this.clearStoredSupervisorAccess(); // Hatalı/geçersiz anahtar durumunda hafızayı sil
      }
    });
  }

  // MEMORY TO REGISTER: DB'den gelen ham veriyi alıp ekrandaki form alanlarına (registerlara) atayan lojik
  private patchDocumentForm(draft: SupervisorDocumentDraft) {
    this.documentForm.patchValue({
      engineer_name: draft.engineer_name || '',
      engineer_profession: draft.engineer_profession || '',
      engineer_department: draft.engineer_department || '',
      supervisor_department: draft.supervisor_department || '',
      grade: draft.grade ?? 0,
      absent_days: draft.absent_days ?? 0,
      company_comment: draft.company_comment || ''
    });
  }

  // GARBAGE COLLECTION: Oturum kapandığında veya süresi bittiğinde RAM'i temizleyen fonksiyon
  private clearStoredSupervisorAccess() {
    sessionStorage.removeItem(this.accessTokenStorageKey);
    sessionStorage.removeItem(this.accessTokenExpiryStorageKey);
    sessionStorage.removeItem(this.rawTokenStorageKey);
  }
}
