import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  // Backend'in çalıştığı adres (Backend portuna göre 8080 veya 5000 yapabilirsin)
  private baseUrl = 'http://localhost:8080/api'; 

  constructor(private http: HttpClient) { }

  // Form verilerini backend'e gönderen metod
  postReport(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/internship-reports`, data);
  }

  // Gerekirse raporları çekmek için bir metod
  getReports(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/internship-reports`);
  }
}