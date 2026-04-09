import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class SemesterService {
  // Veriyi burada tutuyoruz. İlk başta null.
  private semesterSource = new BehaviorSubject<any>(null);
  currentSemester = this.semesterSource.asObservable();

  setSemester(data: any) {
    this.semesterSource.next(data);
  }
}