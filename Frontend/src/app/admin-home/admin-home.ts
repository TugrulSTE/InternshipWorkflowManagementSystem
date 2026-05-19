import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { MockApiService } from '../services/mock-data-service';
import { Router, RouterLink } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';
import { FormsModule } from '@angular/forms';
import { NotificationService } from '../services/notification_service';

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
  private authService: AuthService,
  private notify: NotificationService){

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
        console.error("Error while fetching system rules:", err);
      }
    });
  }

  switchTab(tabName: string) {
    this.activeTab = tabName;
  }

  saveRules() {
    this.apiService.updateSystemRules(this.systemRules).subscribe({
      next: () => {
        this.notify.show('System rules updated successfully! New applications will be subject to these rules.', "success");
      },
      error: (err) => {
        console.error("Failed to update system rules:", err);
        this.notify.show('An error occurred while saving the rules.',"danger");
      }
    });
  }

  onLogout() {
    this.authService.logout().subscribe({
      next: () => {
        // Çıkış başarılıysa login'e fırlat
        this.router.navigate(['/login']); 
      },
      error: (err) => {
        console.error("Logout failed:", err);
      }
    });
  }
}