import { Injectable } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { delay } from 'rxjs/operators';
import { FAQ_DATA } from '../constants/faq-constants';

@Injectable({
  providedIn: 'root'
})
export class MockApiService {
  // Uygulama genelindeki başvurular (Merkezi Veri Kaynağı)
  private mockDatabase: any[] = [
    { 
      application_id: 123, 
      company_name: 'Aselsan', 
      company_tax_id: '1234567890',
      status: 'SUBMITTED', 
      supervisor_email: 'info@aselsan.com',
      start_date: '2026-06-01', 
      end_date: '2026-07-01',
      attendance_percentage: 100
    }
  ];
private faqs: any[] = [];
  private mockNotifications: any[] = [
    { notificationId: 1, userId: 1, title: 'Hoş Geldiniz', message: 'Sisteme başarıyla giriş yaptınız.', isRead: false, createdAt: new Date() }
  ];
  constructor() {
  if (typeof window !== 'undefined' && window.localStorage) {
      // Staj raporlarını çek
      const savedData = localStorage.getItem('internship_db');
      if (savedData) {
        this.mockDatabase = JSON.parse(savedData);
      } else {
        // İlk yükleme için boş kalmasın diye varsayılan ekleyebilirsin
        this.mockDatabase = [
          { application_id: 123, company_name: 'Aselsan', status: 'SUBMITTED' }
        ];
      }

      // FAQ verilerini çek
      const savedFaqs = localStorage.getItem('faq_db');
      if (savedFaqs) {
        this.faqs = JSON.parse(savedFaqs);
      } else {
        this.faqs = FAQ_DATA; // İlk defa açılıyorsa sabit verileri al
      }
    } else {
      // Sunucu (Node.js) tarafındayken boş veya sabit veri dön
      this.faqs = FAQ_DATA; 
    }
}
  // --- ÖĞRENCİ METODLARI ---

  getReports(): Observable<any[]> {
    return of(this.mockDatabase).pipe(delay(500));
  }

  // SubmitReport.ts'nin "Düzenleme" modu için bu metot şart!
  getReportById(id: string): Observable<any> {
    const report = this.mockDatabase.find(r => r.application_id.toString() === id);
    return report ? of(report).pipe(delay(200)) : throwError(() => new Error('Kayıt bulunamadı'));
  }

  postReport(formData: FormData): Observable<any> {
  const newEntry: any = { 
    application_id: Date.now(), 
    status: 'SUBMITTED',
    // Koordinatörün beklediği nesne yapısını simüle ediyoruz
    student: {
      userId: formData.get('user_id') || '1'
    }
    
  };

  formData.forEach((value, key) => { 
    // user_id zaten yukarıda student nesnesine eklendiği için tekrar eklemiyoruz
    if(key !== 'user_id') {
      newEntry[key] = value; 
    }

  });

  this.mockDatabase.push(newEntry);
  localStorage.setItem('internship_db', JSON.stringify(this.mockDatabase));
  return of({ success: true }).pipe(delay(500));
}

  // SubmitReport.ts'nin "Güncelleme" işlemi için bu metot şart!
  updateReport(id: string, formData: FormData): Observable<any> {
    const index = this.mockDatabase.findIndex(r => r.application_id.toString() === id);
    if (index === -1) return throwError(() => new Error('Kayıt bulunamadı'));
    
    // Mevcut kaydı koru, yeni gelenleri üzerine yaz
    const updatedEntry: any = { ...this.mockDatabase[index] };
    formData.forEach((value, key) => { updatedEntry[key] = value; });
    
    this.mockDatabase[index] = updatedEntry;
    localStorage.setItem('internship_db', JSON.stringify(this.mockDatabase));
    return of({ success: true }).pipe(delay(500));
  }

  // --- KOORDİNATÖR METODLARI (Sarmalanmış Yapı) ---

  getPendingAssessments(): Observable<any> {
    const pending = this.mockDatabase
      .filter(app => app.status === 'SUBMITTED')
      .map(app => ({
        assessmentId: app.application_id,
        status: 'PENDING_REVIEW',
        validationErrors: [], 
        application: app 
      }));

    return of({ assessments: pending }).pipe(delay(400));
  }

  approveAssessment(id: number, comment: string): Observable<any> {
  // application_id'yi sayıya zorlayarak (Number) karşılaştırıyoruz
  const app = this.mockDatabase.find(a => Number(a.application_id) === Number(id));
  if (app) {
    app.status = 'APPROVED'; // Öğrencinin 'home' sayfasında baktığı alan budur
    console.log('Başvuru Onaylandı:', app);
  }
  localStorage.setItem('internship_db', JSON.stringify(this.mockDatabase));
  return of({ success: true }).pipe(delay(300));
}

// rejectAssessment metodunu güncelle
rejectAssessment(id: number, reason: string): Observable<any> {
  const app = this.mockDatabase.find(a => Number(a.application_id) === Number(id));
  if (app) {
    app.status = 'REJECTED'; 
    console.log('Başvuru Reddedildi:', app);
  }
  localStorage.setItem('internship_db', JSON.stringify(this.mockDatabase));
  return of({ success: true }).pipe(delay(300));
}

  // --- BİLDİRİM METODLARI ---

  getNotifications(userId: number): Observable<any[]> {
    return of(this.mockNotifications).pipe(delay(300));
  }

  getUnreadNotifications(userId: number): Observable<any[]> {
    return of(this.mockNotifications.filter(n => !n.isRead)).pipe(delay(300));
  }

  markNotificationAsRead(id: number): Observable<any> {
    const n = this.mockNotifications.find(x => x.notificationId === id);
    if (n) n.isRead = true;
    return of({ success: true });
  }
  getFaqs(): Observable<any[]> {
    return of(FAQ_DATA);
  }
  deleteFaq(id: number): Observable<any> {
    // Listeden çıkar
    this.faqs = this.faqs.filter(faq => faq.id !== id);
    
    // Değişikliği LocalStorage'a kaydet (Kalıcı yap)
    if (typeof window !== 'undefined' && window.localStorage) {
      localStorage.setItem('faq_db', JSON.stringify(this.faqs));
    }
    
    return of({ success: true }).pipe(delay(300));
  }
  // --- DÖNEM (SEMESTER) METODLARI ---
  getCurrentActiveSemester(): Observable<any> {
    const mockSemester = {
      term_name: '2025-2026 Spring',
      start_date: '2026-02-01',
      end_date: '2026-06-15',
      deadline: '2026-07-01'
    };
    return of(mockSemester).pipe(delay(300));
  }

  
}