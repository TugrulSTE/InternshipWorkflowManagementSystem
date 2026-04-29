import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { LoginResponse, UserRole } from './auth.types';

interface LoginRequest {
  email: string;
  password: string;
  selectedRole: UserRole;
  rememberMe: boolean;
}

export interface FaqItem {
  id: number;
  question: string;
  answer: string;
}

export interface FaqPayload {
  question: string;
  answer: string;
}

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  // Backend'in calistigi adres
  private baseUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) { }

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
  postReport(data: FormData): Observable<any> {
    return this.http.post(`${this.baseUrl}/applications`, data);
  }

  //getReports(): Observable<any[]> {
  //  return this.http.get<any[]>(`${this.baseUrl}/applications?user_id=1`);
  // }
  
getReports(params?: { user_id?: number, semester_id?: number }): Observable<any[]> {
    let url = `${this.baseUrl}/applications?`;
    
    if (params?.user_id) {
      url += `user_id=${params.user_id}`;
    } else if (params?.semester_id) {
      // Eğer semester_id gönderildiyse backend'e o dönemi soruyoruz
      url += `semester_id=${params.semester_id}`;
    } else {
      // Parametre yoksa varsayılan olarak hepsini getir
      url += `user_id=1`; // Şimdilik fallback olarak bıraktık
    }

    return this.http.get<any[]>(url);
  }

  getReportById(id: string): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/applications/${id}`);
  }

  updateReport(id: string, data: FormData): Observable<any> {
    return this.http.put(`${this.baseUrl}/applications/${id}`, data);
  }

  // === ASSESSMENTS (Koordinator icin) ===
  getPendingAssessments(): Observable<any> {
    return this.http.get(`${this.baseUrl}/assessments/pending-review`);
  }

  approveAssessment(assessmentId: number, comment: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/approve?coordinatorId=1`, {
      coordinatorComment: comment
    });
  }

  rejectAssessment(assessmentId: number, reason: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/assessments/${assessmentId}/reject?coordinatorId=1`, {
      coordinatorComment: reason
    });
  }

  // === NOTIFICATIONS ===
  getNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}`);
  }

  getUnreadNotifications(userId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/user/${userId}/unread`);
  }

  markNotificationAsRead(notificationId: number): Observable<any> {
    return this.http.put(`${this.baseUrl}/notifications/${notificationId}/read`, {});
  }

  // === ACADEMIC SEMESTERS ===
  createSemester(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/academic-semesters`, data);
  }

  getCurrentActiveSemester(): Observable<any> {
    return this.http.get(`${this.baseUrl}/academic-semesters/current/active`);
  }

  getSemesters(page: number = 0, size: number = 10): Observable<any> {
    return this.http.get(`${this.baseUrl}/academic-semesters?page=${page}&size=${size}`);
  }

  // === FAQ (SSS) ENDPOINTS ===
  getFaqs(): Observable<FaqItem[]> {
    return this.http.get<FaqItem[]>(`${this.baseUrl}/faqs`);
  }

  createFaq(data: FaqPayload): Observable<FaqItem> {
    return this.http.post<FaqItem>(`${this.baseUrl}/faqs`, data);
  }

  deleteFaq(id: number): Observable<any> {
    return this.http.delete(`${this.baseUrl}/faqs/${id}`);
  }
  updateFaq(data: FaqPayload, id: number): Observable<FaqItem> {
    return this.http.put<FaqItem>(`${this.baseUrl}/faqs/${id}`, data);
  }
  // === SYSTEM RULES (Admin & Student için) ===
  getSystemRules(): Observable<any> {
    // Gerçek API yazılana kadar LocalStorage kullanıyoruz
    const savedRules = localStorage.getItem('system_rules');
    if (savedRules) {
      return of(JSON.parse(savedRules));
    }
    // Varsayılan kurallar (Hiç ayarlanmamışsa)
    return of({ minDays: 20, allowSameCompany: false });
  }

  updateSystemRules(rules: any): Observable<any> {
    localStorage.setItem('system_rules', JSON.stringify(rules));
    return of({ success: true, message: 'Kurallar başarıyla güncellendi' });
  }
}
