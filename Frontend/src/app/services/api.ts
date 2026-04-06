import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  // Backend'in çalıştığı adres (Backend portuna göre 8080 veya 5000 yapabilirsin)
  private baseUrl = 'http://localhost:8080/api/applications';

  constructor(private http: HttpClient) { }

  // Form verilerini backend'e gönderen metod
  postReport(data: FormData): Observable<any> {
    return this.http.post(this.baseUrl, data);
  }

  // Gerekirse raporları çekmek için bir metod
  getReports(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}?user_id=1`);
  }

  getReportById(id: string): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/${id}`);
  }

  updateReport(id: string, data: FormData): Observable<any> {
    return this.http.put(`${this.baseUrl}/${id}`, data);
  }
}
