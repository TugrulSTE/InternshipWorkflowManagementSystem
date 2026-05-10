import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http'; // ⬅ Import et
import { BehaviorSubject, Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class SemesterService {
  private apiUrl = 'https://senin-backend-api-adresin.com/api/semesters'; // Backend URL'in

  private semesterSource = new BehaviorSubject<any>(null);
  currentSemester = this.semesterSource.asObservable();

  constructor(private http: HttpClient) {} // ⬅ HttpClient inject edildi

  // Backend'e veri gönderen fonksiyon
  createSemesterOnBackend(data: any): Observable<any> {
    return this.http.post(this.apiUrl, data);
  }

  setSemester(data: any) {
    this.semesterSource.next(data);
  }
}