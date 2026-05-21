import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../services/auth';
import { FormsModule } from '@angular/forms';
import { NotificationService } from '../services/notification_service';
import { FaqComponent } from '../faq-page/faq-page';
import { interval, Subscription } from 'rxjs';
declare var bootstrap: any;

@Component({
  selector: 'app-admin-home',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule, FaqComponent],
  templateUrl: './admin-home.html',
  styleUrls: ['./admin-home.css']
})
export class AdminHome implements OnInit {
  activeTab: string = 'dashboard';
  userSearchQuery: string = '';
  selectedRoleFilter: string = 'ALL';

  // Canlı istatistikler
  systemStats = {
    activeUsers: 0, // Artık dinamik hesaplanacak
    inactiveUsers: 0, // Yeni metrik
    totalSemesters: 0,
    pendingErrors: 0
  };

  // Dinamik Sistem Kuralları
  systemRules = {
    minDays: 20,
    allowSameCompany: false,
    allowFirstYearInternship: false,
    minAttendancePercentage: 80
  };

  // Hardcoded veriler silindi, MySQL'den dolacak boş diziler
  usersList: any[] = [];
  systemLogs: any[] = [];
  // Silinecek kullanıcıyı modalda tutmak için eklendi
  userToDelete: any = null;
  showDeleteModal: boolean = false;

  constructor(
    private router: Router,
    private apiService: ApiService,
    private authService: AuthService,
    private notify: NotificationService
  ) { }

  ngOnInit() {
    this.fetchSystemRules();
    this.loadRealUsers(); // Sayfa yüklendiğinde veritabanından kullanıcıları çek
    this.loadSystemLogs(); // Sayfa yüklendiğinde sistem loglarını çek
    this.loadDashboardData(); // Dashboard verilerini yükle
  }

  // Backend üzerinden MySQL'deki users tablosunu çeken metot
  loadRealUsers() {
    this.apiService.getUsers().subscribe({
      next: (data) => {
        this.usersList = data;
        // Dashboard'daki Active Users kartını gerçek aktif kullanıcılara göre güncelle
        this.systemStats.activeUsers = this.usersList.filter(u => u.active).length;
        this.systemStats.inactiveUsers = this.usersList.filter(u => !u.active).length;

      },
      error: (err) => {
        console.error("Failed to fetch database users:", err);
        this.notify.show("Could not load users from database.", "danger");
      }
    });
  }

  // Sadece bu metot kalsın, her işi bu görsün
  loadDashboardData() {
    // Kullanıcılar (Mevcut yapı)
    this.apiService.getUsers().subscribe(users => {
      this.usersList = users;
      this.systemStats.activeUsers = this.usersList.filter(u => u.active).length;
      this.systemStats.inactiveUsers = this.usersList.filter(u => !u.active).length;
    });

    // DÖNEMLER (Doğru eşleme)
    this.apiService.getSemesters().subscribe({
      next: (res: any) => {
        // Konsol çıktına göre veri res.semesters içinde duruyor
        this.systemStats.totalSemesters = res.semesters ? res.semesters.length : (res.total || 0);
      },
      error: (err) => {
        console.error("Dönem çekme hatası:", err);
      }
    });

  }

  fetchSystemRules() {
    this.apiService.getSystemRules().subscribe({
      next: (rules) => {
        if (rules && rules.minDays) {
          this.systemRules = rules;
        }
      },
      error: (err) => {
        console.error("Error while fetching system rules:", err);
      }
    });
  }

  switchTab(tabName: string) {
    this.activeTab = tabName;
  }

  // Arama ve filtreleme mantığı MySQL kolonlarına (first_name, last_name, student_no) uyarlandı
  get filteredUsers() {
    return this.usersList.filter(user => {
      const fullName = `${user.firstName || user.first_name || ''} ${user.lastName || user.last_name || ''}`.toLowerCase();
      const emailMatch = (user.email || '').toLowerCase().includes(this.userSearchQuery.toLowerCase());
      const studentIdMatch = user.studentNo || user.student_no ? (user.studentNo || user.student_no).includes(this.userSearchQuery) : false;

      const matchesSearch = fullName.includes(this.userSearchQuery.toLowerCase()) || emailMatch || studentIdMatch;
      const matchesRole = this.selectedRoleFilter === 'ALL' || user.role === this.selectedRoleFilter;

      return matchesSearch && matchesRole;
    });
  }

  // MySQL veritabanında kullanıcının aktif/pasif durumunu değiştiren metot (Son Admin Korumalı)
  toggleUserStatus(user: any) {
    const nextState = !user.active;
    const userId = user.userId || user.user_id;
    const role = user.role;

    // KRİTİK KONTROL: Eğer bir ADMIN pasife (Suspend) çekilmeye çalışılıyorsa
    if (role === 'ADMIN' && nextState === false) {
      // Sistemdeki "şu an aktif olan" admin sayısını bul
      const activeAdminCount = this.usersList.filter(u => u.role === 'ADMIN' && u.active).length;

      // Eğer 1 veya daha az aktif admin varsa işleme izin verme
      if (activeAdminCount <= 1) {
        this.notify.show('System Security Halt: Cannot suspend the last active administrator!', 'danger');
        return; // İşlemi iptal et ve fonksiyondan çık
      }
    }

    this.apiService.updateUserStatus(userId, nextState).subscribe({
      next: () => {
        user.active = nextState; // Arayüzü anında güncelle
        this.loadDashboardData(); // Dashboard istatistiklerini güncelle
        this.notify.show(`Status updated successfully for ${user.firstName || user.first_name}`, 'success');
      },
      error: (err) => {
        console.error("Status modify failed:", err);
        this.notify.show("Failed to update status in database.", "danger");
      }
    });
  }

  
  // Modal'ı Angular mantığıyla açan metot
  deleteUser(user: any) {
    const role = user.role;

    // KRİTİK KONTROL
    if (role === 'ADMIN') {
      const adminCount = this.usersList.filter(u => u.role === 'ADMIN').length;
      if (adminCount <= 1) {
        this.notify.show('System Security Halt: Cannot delete the last remaining administrator!', 'danger');
        return; 
      }
    }

    this.userToDelete = user;
    this.showDeleteModal = true; // JS yerine sadece bayrağı true yapıyoruz
  }

  // Modal'ı kapatan metot
  closeModal() {
    this.showDeleteModal = false;
    setTimeout(() => this.userToDelete = null, 300); // Kapanma animasyonu için hafif gecikme
  }

  // Asıl silme işlemini yapan metot
  confirmDelete() {
    if (!this.userToDelete) return;
    
    const userId = this.userToDelete.userId || this.userToDelete.user_id;

    this.apiService.deleteUser(userId).subscribe({
      next: () => {
        this.usersList = this.usersList.filter(u => (u.userId || u.user_id) !== userId);
        this.systemStats.activeUsers = this.usersList.filter(u => u.active).length;
        this.notify.show('User successfully removed from system registries.', 'success');
        this.closeModal(); // İşlem başarılıysa modalı kapat
      },
      error: (err) => {
        console.error("Delete call failed:", err);
        this.notify.show("Could not delete user from database.", "danger");
        this.closeModal(); // Hata verirse de modalı kapat
      }
    });
  }

  saveRules() {
    if (this.systemRules.minAttendancePercentage > 100) {
      this.notify.show('System Error: Attendance percentage cannot exceed 100%!', 'danger');
      return; // İşlemi burada kes, veritabanına asla gitme
    }
    this.apiService.updateSystemRules(this.systemRules).subscribe({
      next: () => {
        this.notify.show('System rules updated successfully!', "success");

        // ARTIK BELLEĞE DEĞİL, VERİTABANINA LOG ATIYORUZ
        const logPayload = {
          title: 'SysAdmin',
          message: 'System configuration parameters adjusted globally.',
          notificationType: 'INFO',
          userId: 1, // Veya aktif admin ID'si
          createdAt: new Date().toISOString() // Tarihi buradan gönderiyoruz
        };

        // Veritabanına kaydet ve sonra listeyi tazele
        this.apiService.createNotification(logPayload).subscribe(() => {
          this.loadSystemLogs(); // Veritabanından tekrar çekince SysAdmin logu da kalıcı gelir
        });
      },
      error: (err) => {
        this.notify.show('An error occurred while saving the rules.', "danger");
      }
    });
  }

  onLogout() {
    this.authService.logout().subscribe({
      next: () => {
        this.router.navigate(['/login']);
      },
      error: (err) => {
        console.error("Logout failed:", err);
      }
    });
  }

  // --- SYSTEM LOGS METOTLARI ---

  loadSystemLogs() {
    this.apiService.getSystemLogs().subscribe({
      next: (data) => {
        console.log("Gelen Log Verisi:", data);
        // Gelen veriyi (MySQL notifications tablosu) HTML log yapısına uygun hale getiriyoruz
        this.systemLogs = data.map(notif => {

          // Gelen type bilgisine göre arayüz rozet rengini belirliyoruz
          let logType = 'INFO';
          const typeStr = (notif.notificationType || notif.notification_type || '').toUpperCase();
          if (typeStr.includes('ERR') || typeStr.includes('FAIL')) logType = 'ERROR';
          else if (typeStr.includes('WARN') || typeStr.includes('INVALID')) logType = 'WARNING';

          return {
            timestamp: new Date(notif.createdAt || notif.created_at),
            type: logType,
            message: `[${notif.title || 'System'}] ${notif.message}`,
            user: notif.userId ? `User#${notif.userId}` : 'SystemEngine'
          };
        });


        // Üst paneldeki kırmızı "System Errors" sayacını gerçek verilere göre güncelliyoruz
        this.systemStats.pendingErrors = this.systemLogs.filter(log => log.type === 'ERROR').length;
      },
      error: (err) => {
        console.error("Failed to fetch system logs:", err);
      }
    });
  }

  clearLogs() {
    if (confirm("Are you sure? This will delete all logs from database.")) {
      // Önce veritabanını temizle
      this.apiService.clearAllLogs().subscribe({
        next: () => {
          this.systemLogs = [];
          this.systemStats.pendingErrors = 0;
          this.notify.show('System logs cleared from database.', 'info');
        },
        error: (err) => {
          console.error("Clear error:", err);
          this.notify.show('Failed to clear database logs.', 'danger');
        }
      });
    }
  }
}