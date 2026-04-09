import { Injectable } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { delay } from 'rxjs/operators';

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

  private mockNotifications: any[] = [
    { notificationId: 1, userId: 1, title: 'Hoş Geldiniz', message: 'Sisteme başarıyla giriş yaptınız.', isRead: false, createdAt: new Date() }
  ];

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
      status: 'SUBMITTED' 
    };
    formData.forEach((value, key) => { newEntry[key] = value; });
    this.mockDatabase.push(newEntry);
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
    const app = this.mockDatabase.find(a => a.application_id === id);
    if (app) app.status = 'APPROVED';
    return of({ success: true }).pipe(delay(300));
  }

  rejectAssessment(id: number, reason: string): Observable<any> {
    const app = this.mockDatabase.find(a => a.application_id === id);
    if (app) app.status = 'REJECTED';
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
}