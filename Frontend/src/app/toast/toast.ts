import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NotificationService, ToastData } from '../services/notification_service'; // Servis yolunu kontrol et

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [CommonModule], // ngIf ve ngClass için gerekli
  templateUrl: './toast.html',
  styleUrl: './toast.css',
})
export class Toast implements OnInit {
  visible = false;
  data: ToastData | null = null;

  constructor(private notify: NotificationService) {}

  ngOnInit() {
    // Telsizden (servisten) gelen her mesajı yakala
    this.notify.toastState$.subscribe((gelenVeri) => {
      this.data = gelenVeri;
      this.visible = true; // Kutuyu göster

      // 3 saniye sonra kutuyu kapat
      setTimeout(() => {
        this.visible = false;
      }, 3000);
    });
  }
}