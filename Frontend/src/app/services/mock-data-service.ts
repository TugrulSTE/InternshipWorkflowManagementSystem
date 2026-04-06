import { Injectable } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { delay } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class MockApiService {
  private mockDatabase: any[] = []; 

  getReports(): Observable<any[]> {
    return of(this.mockDatabase).pipe(delay(500)); 
  }

  getReportById(id: string): Observable<any> {
    const report = this.mockDatabase.find(r => r.id === id);
    return report ? of(report).pipe(delay(200)) : throwError(() => new Error('Kayıt bulunamadı'));
  }

  postReport(formData: FormData): Observable<any> {
    const newEntry: any = { id: Date.now().toString(), status: 'Pending Review' }; // Yeni kayda status eklendi
    formData.forEach((value, key) => {
      if (key !== 'report_pdf') newEntry[key] = value; 
    });
    this.mockDatabase.push(newEntry);
    return of({ success: true, message: 'Kayıt Başarılı' }).pipe(delay(500));
  }

  updateReport(id: string, formData: FormData): Observable<any> {
    const index = this.mockDatabase.findIndex(r => r.id === id);
    if (index === -1) return throwError(() => new Error('Kayıt yok'));
    
    const updatedEntry: any = { id: id, status: this.mockDatabase[index].status }; // Statusu koruyoruz
    formData.forEach((value, key) => {
      if (key !== 'report_pdf') updatedEntry[key] = value;
    });
    this.mockDatabase[index] = updatedEntry;
    return of({ success: true, message: 'Güncelleme Başarılı' }).pipe(delay(500));
  }

  // YENİ FONKSİYON: Koordinatörün statü güncellemesi yapması için
  updateStatus(id: string, newStatus: string): Observable<any> {
    const index = this.mockDatabase.findIndex(r => r.id === id);
    if (index !== -1) {
      this.mockDatabase[index].status = newStatus;
    }
    return of({ success: true }).pipe(delay(200));
  }
}