import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-admin-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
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

  ngOnInit() {}

  switchTab(tabName: string) {
    this.activeTab = tabName;
  }
}