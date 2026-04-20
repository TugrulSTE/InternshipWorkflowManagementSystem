import { Component, OnInit } from '@angular/core'; // OnInit eklendi
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../services/api'; // ApiService import edildi
import { MockApiService } from '../../services/mock-data-service';

@Component({
  selector: 'app-internships',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './internships.html',
  styleUrls: ['./internships.css']
})
export class InternshipsComponent implements OnInit {
  
  // Array'i boş başlatıyoruz, veriler backend'den gelecek
  applications: any[] = []; 

  constructor(private apiService: MockApiService) {}

  ngOnInit() {
    this.loadApplications();
  }

  loadApplications() {
    // ApiService içindeki getReports() metodunu çağırıyoruz
    // Bu metod backend'deki /applications?user_id=1 endpointine gidiyor
    this.apiService.getReports().subscribe({
      next: (data) => {
        console.log('Backendden gelen başvurular:', data);
        this.applications = data;
      },
      error: (err) => {
        console.error('Veriler çekilirken hata oluştu:', err);
      }
    });
  }

  // Backend'den status genelde BÜYÜK HARF (PENDING, APPROVED) gelebilir, onu garantiye alıyoruz
  getStatusClass(status: string) {
    if (!status) return {};
    const lowerStatus = status.toLowerCase();
    return {
      'status-pending': lowerStatus === 'pending',
      'status-approved': lowerStatus === 'approved',
      'status-rejected': lowerStatus === 'rejected'
    };
  }
}