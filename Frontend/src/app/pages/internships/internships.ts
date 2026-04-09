import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-internships',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './internships.html',
  styleUrls: ['./internships.css']
})
export class InternshipsComponent {
  // Örnek veriler (Backend bağlandığında burası API'den gelecek)
  applications = [
    { company: 'ABC Tech', position: 'Frontend Intern', date: '2025-06-01', status: 'Pending' },
    { company: 'XYZ Software', position: 'Backend Intern', date: '2025-05-15', status: 'Approved' },
    { company: 'Tech Solutions', position: 'Fullstack Intern', date: '2025-04-20', status: 'Rejected' }
  ];

  // Status rengine göre CSS class döndüren fonksiyon
  getStatusClass(status: string) {
    return {
      'status-pending': status === 'Pending',
      'status-approved': status === 'Approved',
      'status-rejected': status === 'Rejected'
    };
  }
}