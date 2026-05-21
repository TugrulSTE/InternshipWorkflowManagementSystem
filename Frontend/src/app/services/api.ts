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

export interface SupervisorTokenVerification {
  application_id: number;
  student_name: string;
  student_no: string;
  student_department: string;
  company_name: string;
  supervisor_email: string;
  start_date: string;
  end_date: string;
  status: string;
  token_expires_at: string;
}

export interface SupervisorCodeRequestResult {
  supervisor_email: string;
  code_expires_at: string;
  dev_verification_code: string;
}

export interface SupervisorCodeVerificationResult {
  supervisor_access_token: string;
  access_token_expires_at: string;
  internship: SupervisorTokenVerification;
}

export interface SupervisorDocumentDraft {
  application_id: number;
  student_name: string;
  student_no: string;
  student_department: string;
  company_name: string;
  supervisor_email: string;
  engineer_name: string | null;
  engineer_profession: string | null;
  engineer_department: string | null;
  supervisor_department: string | null;
  grade: number | null;
  absent_days: number | null;
  company_comment: string | null;
  document_status: string;
  draft_saved_at: string | null;
}

export interface SupervisorDocumentDraftPayload {
  supervisor_access_token: string;
  engineer_name: string;
  engineer_profession: string;
  engineer_department: string;
  supervisor_department: string;
  grade: number;
  absent_days: number;
  company_comment: string;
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

  changePassword(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/auth/change-password`, data, { withCredentials: true });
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
    
    if (params && params.user_id !== undefined) {
      url += `user_id=${params.user_id}`;
    } else if (params && params.semester_id !== undefined && !isNaN(params.semester_id)) {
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

  getReportPdfUrl(id: number | string): string {
    return `${this.baseUrl}/applications/${id}/pdf`;
  }

  getSupervisorEvaluationPdfUrl(assessmentId: number | string): string {
    return `${this.baseUrl}/assessments/${assessmentId}/supervisor-evaluation/pdf`;
  }

  updateReport(id: string, data: FormData): Observable<any> {
    return this.http.put(`${this.baseUrl}/applications/${id}`, data);
  }

  // === SUPERVISOR TOKEN ACCESS ===
  verifySupervisorToken(token: string): Observable<SupervisorTokenVerification> {
    return this.http.get<SupervisorTokenVerification>(
      `${this.baseUrl}/supervisor/verify-token?token=${encodeURIComponent(token)}`
    );
  }

  requestSupervisorCode(token: string): Observable<SupervisorCodeRequestResult> {
    return this.http.post<SupervisorCodeRequestResult>(`${this.baseUrl}/supervisor/request-code`, { token });
  }

  verifySupervisorCode(token: string, verificationCode: string): Observable<SupervisorCodeVerificationResult> {
    return this.http.post<SupervisorCodeVerificationResult>(`${this.baseUrl}/supervisor/verify-code`, {
      token,
      verification_code: verificationCode
    });
  }

  getSupervisorDocumentDraft(supervisorAccessToken: string): Observable<SupervisorDocumentDraft> {
    return this.http.get<SupervisorDocumentDraft>(
      `${this.baseUrl}/supervisor/documents?supervisor_access_token=${encodeURIComponent(supervisorAccessToken)}`
    );
  }

  saveSupervisorDocumentDraft(payload: SupervisorDocumentDraftPayload): Observable<SupervisorDocumentDraft> {
    return this.http.post<SupervisorDocumentDraft>(`${this.baseUrl}/supervisor/documents/draft`, payload);
  }

  completeSupervisorDocument(payload: SupervisorDocumentDraftPayload): Observable<SupervisorDocumentDraft> {
    return this.http.post<SupervisorDocumentDraft>(`${this.baseUrl}/supervisor/documents/complete`, payload);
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
    return this.http.get<FaqItem[]>(`${this.baseUrl}/faqs`, { withCredentials: true });
  }

  createFaq(data: FaqPayload): Observable<FaqItem> {
    return this.http.post<FaqItem>(`${this.baseUrl}/faqs`, data, { withCredentials: true });
  }

  deleteFaq(id: number): Observable<any> {
    return this.http.delete(`${this.baseUrl}/faqs/${id}`, { withCredentials: true });
  }
  updateFaq(data: FaqPayload, id: number): Observable<FaqItem> {
    return this.http.put<FaqItem>(`${this.baseUrl}/faqs/${id}`, data, { withCredentials: true });
  }
  // === SYSTEM RULES (Admin & Student için) ===
  getSystemRules(): Observable<any> {
    return this.http.get(`${this.baseUrl}/rules`);
  }

  updateSystemRules(rules: any): Observable<any> {
    return this.http.put(`${this.baseUrl}/rules`, rules);
  }

  // Kullanıcı listesini getiren dinamik endpoint
  getUsers(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/admin/users`);
  }

  // Kullanıcının aktiflik/pasiflik durumunu MySQL'deki 'active' kolonuyla eşitleyen endpoint
  updateUserStatus(userId: number, active: boolean): Observable<any> {
    return this.http.put(`${this.baseUrl}/admin/users/${userId}/status`, { active });
  }

  // Kullanıcıyı sistemden tamamen silen endpoint
  deleteUser(userId: number): Observable<any> {
    return this.http.delete(`${this.baseUrl}/admin/users/${userId}`);
  }

  // admin-home.ts içindeki ilgili satırı veya api.ts içindeki metodu şuna çevir:
  getSystemLogs(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/notifications/admin/all`, { withCredentials: true });
  }

  createNotification(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/notifications`, data, { withCredentials: true });
  }

  clearAllLogs(): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/notifications/clear`, { withCredentials: true });
  }
}


