import { Injectable } from '@angular/core';
import { Subject } from 'rxjs';

export interface ToastData {
  message: string;
  type: 'success' | 'danger' | 'info';
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private toastSubject = new Subject<ToastData>();
  toastState$ = this.toastSubject.asObservable();

  show(message: string, type: 'success' | 'danger' | 'info' = 'success') {
    this.toastSubject.next({ message, type });
  }
}