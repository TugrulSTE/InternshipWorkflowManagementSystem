import { Component, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, CommonModule],
  templateUrl: './home.html',
  styleUrls: ['./home.css']
})
export class Home implements OnInit {
  reports: any[] = [];
  notifications: any[] = [];
  unreadCount: number = 0;
  showNotifications: boolean = false;
  activeSemester: any = null;
  isDeadlinePassed: boolean = false;
  constructor(private apiService: ApiService, public authService: AuthService, private router: Router) {}

  ngOnInit() {
    this.loadReports();
    this.loadNotifications();
    this.loadActiveSemester();
  }

  loadActiveSemester() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data: any) => {
        if (data) {
          // 1. Üstteki mavi bilgi banner'ı için veriyi hazırla
          this.activeSemester = {
            name: data.termName || data.term_name,
            start: data.startDate || data.start_date,
            end: data.endDate || data.end_date,
            deadline: data.deadline
          };
          const today = new Date();
          const deadlineDate = new Date(this.activeSemester.deadline);
          this.isDeadlinePassed = today > deadlineDate;
          console.log("Sadece Aktif Dönem Yüklendi");

        }
      },
      error: (err: any) => {
        console.error('Aktif dönem bilgisi alınamadı:', err);
      }
    });
  }

  loadReports() {
    const userId = this.authService.currentUser?.userId;
    if (!userId) {
      console.error('Raporlar yuklenemedi: oturum kullanicisi bulunamadi.');
      return;
    }

    this.apiService.getReports({ user_id: userId }).subscribe({
      next: (data) => {
        this.reports = data;
        console.log('Staj raporları:', this.reports);
      },
      error: (err) => {
        console.error('Raporlar yüklenemedi:', err);
      }
    });
  }

  loadNotifications() {
    const userId = this.authService.currentUser?.userId;
    if (!userId) {
      console.error('Bildirimler yuklenemedi: oturum kullanicisi bulunamadi.');
      return;
    }

    // Tüm bildirimler
    this.apiService.getNotifications(userId).subscribe({
      next: (data) => {
        this.notifications = data;
      },
      error: (err) => console.error('Bildirimler yüklenemedi:', err)
    });

    // Okunmamış bildirim sayısı
    this.apiService.getUnreadNotifications(userId).subscribe({
      next: (data) => {
        this.unreadCount = data.length;
      },
      error: (err) => console.error('Okunmamış bildirim sayısı alınamadı:', err)
    });
  }

  markAsRead(notification: any) {
    if (!notification.isRead) {
      this.apiService.markNotificationAsRead(notification.notificationId).subscribe({
        next: () => {
          notification.isRead = true;
          this.unreadCount = Math.max(0, this.unreadCount - 1);
        },
        error: (err) => console.error('Bildirim okundu işaretlenemedi:', err)
      });
    }
  }

  getStatusText(status: string): string {
    switch(status) {
      case 'SUBMITTED': return 'Gönderildi';
      case 'AUTOMATICALLY_VALIDATED': return 'Otomatik Doğrulandı';
      case 'VALIDATION_FAILED': return 'Doğrulama Başarısız';
      case 'APPROVED': return 'Onaylandı';
      case 'REJECTED': return 'Reddedildi';
      default: return status;
    }
  }

  getStatusClass(status: string): string {
    switch(status) {
      case 'APPROVED': return 'badge bg-success';
      case 'REJECTED': return 'badge bg-danger';
      case 'VALIDATION_FAILED': return 'badge bg-warning';
      default: return 'badge bg-secondary';
    }
  }

  showDetailNotice() {
    window.alert('Detay sayfasi yakinda eklenecek!');
  }
  closeNots(){
    if (!this.showNotifications) {
      this.loadReports();
      this.loadNotifications();
    }
    this.showNotifications = !this.showNotifications;
  }
  onLogout() {
  this.authService.logout().subscribe({
    next: () => {
      this.router.navigate(['/login']); // Çıkış başarılıysa login'e fırlat
    }
  });
}
}
