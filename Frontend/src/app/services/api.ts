import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  // Backend'in çalıştığı adres
  private baseUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) { }

// api.service.ts

  // === INTERNSHIP REPORTS ===
  
  // Öğrenci rapor gönder
  postReport(data: FormData): Observable<any> {
    // ESKİ: return this.http.post(`${this.baseUrl}/internship-reports`, data);
    return this.http.post(`${this.baseUrl}/applications`, data);
  }

  // Öğrencinin raporlarını listele
  getReports(): Observable<any[]> {
    // ESKİ: return this.http.get<any[]>(`${this.baseUrl}/internship-reports?user_id=1`);
    // Backend'de RequestParam "user_id" bekliyor, bu doğru.
    return this.http.get<any[]>(`${this.baseUrl}/applications?user_id=1`);
  }

  // Tek rapor detayı
  getReportById(id: string): Observable<any> {
    // ESKİ: return this.http.get<any>(`${this.baseUrl}/internship-reports/${id}`);
    return this.http.get<any>(`${this.baseUrl}/applications/${id}`);
  }

  // Rapor güncelle
  updateReport(id: string, data: FormData): Observable<any> {
    // ESKİ: return this.http.put(`${this.baseUrl}/internship-reports/${id}`, data);
    return this.http.put(`${this.baseUrl}/applications/${id}`, data);
  }
  // === ASSESSMENTS (Koordinatör için) ===
  // Bekleyen değerlendirmeler
  getPendingAssessments(): Observable<any> {
    return this.http.get(`${this.baseUrl}/assessments/pending-review`);
  }

  // Değerlendirme onayla
  approveAssessment(assessmentId: number, comment: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/approve?coordinatorId=1`, {
      coordinatorComment: comment
    });
  }

  // Değerlendirme reddet
  rejectAssessment(assessmentId: number, reason: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/reject?coordinatorId=1`, {
      coordinatorComment: reason
    });
  }

  // === NOTIFICATIONS ===
  // Kullanıcının bildirimleri
  getNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}`);
  }

  // Okunmamış bildirimler
  getUnreadNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}/unread`);
  }

  // Bildirimi oku
  markNotificationAsRead(notificationId: number): Observable<any> {
    return this.http.put(`${this.baseUrl}/notifications/${notificationId}/read`, {});
  }

  // === ACADEMIC SEMESTERS ===

// Yeni Dönem Oluştur
createSemester(data: any): Observable<any> {
  return this.http.post(`${this.baseUrl}/academic-semesters`, data);
}

// Aktif Dönemi Getir
getCurrentActiveSemester(): Observable<any> {
  return this.http.get(`${this.baseUrl}/academic-semesters/current/active`);
}

// Dönemleri Listele (Opsiyonel ama admin ekranı için iyi olur)
getSemesters(page: number = 0, size: number = 10): Observable<any> {
  return this.http.get(`${this.baseUrl}/academic-semesters?page=${page}&size=${size}`);
}
}
