import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { Router, RouterLink } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-admin-home',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule],
  templateUrl: './admin-home.html',
  styleUrls: ['./admin-home.css'] // Koordinatör CSS'inin aynısı burada olacak
})
export class AdminHome implements OnInit {
  activeTab: string = 'dashboard';

  // Demo için Placeholder Veriler
  systemStats = {
    activeUsers: 142,
    totalSemesters: 4,
    serverUptime: '99.9%',
    pendingErrors: 0
  };

  systemRules = {
    minDays: 20,
    allowSameCompany: false,
    allowFirstYearInternship: false,
    minAttendancePercentage: 80
  };

  constructor(private router: Router, 
  private apiService: ApiService, 
  private authService: AuthService){

  }

  ngOnInit() {
    this.apiService.getSystemRules().subscribe({
      next: (rules) => {
        // Eğer rules dolu gelirse eşitle, boş gelirse mevcut varsayılanlarda bırak
        if (rules && rules.minDays) {
          this.systemRules = rules;
        }
      },
      error: (err) => {
        console.error("Kurallar çekilirken hata:", err);
      }
    });
  }

  switchTab(tabName: string) {
    this.activeTab = tabName;
  }

  saveRules() {
    this.apiService.updateSystemRules(this.systemRules).subscribe(() => {
      alert('Sistem kuralları başarıyla güncellendi! Yeni başvurular bu kurallara tabi olacak.');
    });
  }
  onLogout() {
  this.authService.logout().subscribe({
    next: () => {
      this.router.navigate(['/login']); // Çıkış başarılıysa login'e fırlat
    }
  });
}
}