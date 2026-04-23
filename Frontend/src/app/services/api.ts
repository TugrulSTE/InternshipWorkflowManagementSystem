import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LoginResponse, UserRole } from './auth.types';

interface LoginRequest {
  email: string;
  password: string;
  selectedRole: UserRole;
  rememberMe: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  // Backend'in calistigi adres
  private baseUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) { }

<<<<<<< HEAD
// api.service.ts

  // === INTERNSHIP REPORTS ===
  
  // Öğrenci rapor gönder
=======
  // === AUTH ===
  login(data: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.baseUrl}/auth/login`, data, { withCredentials: true });
  }

  me(): Observable<LoginResponse['user']> {
    return this.http.get<LoginResponse['user']>(`${this.baseUrl}/auth/me`, { withCredentials: true });
  }

  refresh(): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.baseUrl}/auth/refresh`, {}, { withCredentials: true });
  }

  logout(): Observable<any> {
    return this.http.post(`${this.baseUrl}/auth/logout`, {}, { withCredentials: true });
  }

  // === INTERNSHIP REPORTS ===
  // Ogrenci rapor gonder
>>>>>>> origin/feat-faq-auth-login
  postReport(data: FormData): Observable<any> {
    // ESKİ: return this.http.post(`${this.baseUrl}/internship-reports`, data);
    return this.http.post(`${this.baseUrl}/applications`, data);
  }

  // Ogrencinin raporlarini listele
  getReports(): Observable<any[]> {
    // ESKİ: return this.http.get<any[]>(`${this.baseUrl}/internship-reports?user_id=1`);
    // Backend'de RequestParam "user_id" bekliyor, bu doğru.
    return this.http.get<any[]>(`${this.baseUrl}/applications?user_id=1`);
  }

  // Tek rapor detayi
  getReportById(id: string): Observable<any> {
    // ESKİ: return this.http.get<any>(`${this.baseUrl}/internship-reports/${id}`);
    return this.http.get<any>(`${this.baseUrl}/applications/${id}`);
  }

  // Rapor guncelle
  updateReport(id: string, data: FormData): Observable<any> {
    // ESKİ: return this.http.put(`${this.baseUrl}/internship-reports/${id}`, data);
    return this.http.put(`${this.baseUrl}/applications/${id}`, data);
  }
<<<<<<< HEAD
  // === ASSESSMENTS (Koordinatör için) ===
  // Bekleyen değerlendirmeler
=======

  // === ASSESSMENTS (Koordinator icin) ===
  // Bekleyen degerlendirmeler
>>>>>>> origin/feat-faq-auth-login
  getPendingAssessments(): Observable<any> {
    return this.http.get(`${this.baseUrl}/assessments/pending-review`);
  }

  // Degerlendirme onayla
  approveAssessment(assessmentId: number, comment: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/approve?coordinatorId=1`, {
      coordinatorComment: comment
    });
  }

  // Degerlendirme reddet
  rejectAssessment(assessmentId: number, reason: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/reject?coordinatorId=1`, {
      coordinatorComment: reason
    });
  }

  // === NOTIFICATIONS ===
  // Kullanicinin bildirimleri
  getNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}`);
  }

  // Okunmamis bildirimler
  getUnreadNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}/unread`);
  }

  // Bildirimi oku
  markNotificationAsRead(notificationId: number): Observable<any> {
    return this.http.put(`${this.baseUrl}/notifications/${notificationId}/read`, {});
  }

  // === ACADEMIC SEMESTERS ===
  // Yeni Donem Olustur
  createSemester(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/academic-semesters`, data);
  }

  // Aktif Donemi Getir
  getCurrentActiveSemester(): Observable<any> {
    return this.http.get(`${this.baseUrl}/academic-semesters/current/active`);
  }

  // Donemleri Listele (Opsiyonel ama admin ekrani icin iyi olur)
  getSemesters(page: number = 0, size: number = 10): Observable<any> {
    return this.http.get(`${this.baseUrl}/academic-semesters?page=${page}&size=${size}`);
  }
}
