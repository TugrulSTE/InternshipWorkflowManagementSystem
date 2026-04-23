import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MockApiService } from '../services/mock-data-service';
import { ApiService } from '../services/api';


@Component({
  selector: 'app-faq',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './faq-page.html',
  styleUrls: ['./faq-page.css']
})
export class FaqComponent implements OnInit {
  faqs: any[] = [];
  openFaqId: number | null = null;
  userRole: string = 'STUDENT';
  constructor(private mockApiService: MockApiService) {
    if (typeof window !== 'undefined' && window.localStorage) {
      const savedData = localStorage.getItem('internship_db');
      if (savedData) {
        this.faqs = JSON.parse(savedData);
      }
    }
  }

  ngOnInit() {
    this.checkUserRole();
    this.mockApiService.getFaqs().subscribe({
      next: (data) => {
        this.faqs = data;
      },
      error: (err) => console.error('FAQ yüklenirken hata:', err)
    });
  }
  checkUserRole() {
    if (typeof window !== 'undefined' && window.localStorage) { 
    const userString = localStorage.getItem('currentUser');
    if (userString) {
      const user = JSON.parse(userString);
      this.userRole = user.role; // 'STUDENT', 'COORDINATOR' veya 'ADMIN'
      console.log('Şu anki kullanıcının rolü:', this.userRole);
    };
  }
  }

  // Tıklanan sorunun cevabını aç/kapat (Accordion mantığı)
  toggleFaq(id: number) {
    this.openFaqId = this.openFaqId === id ? null : id;
  }

  removeID(id: number){
    this.mockApiService.deleteFaq(id).subscribe({
      next: () => {
        // Servisten başarılı cevabı gelince ekrandan da siliyoruz
        this.faqs = this.faqs.filter(item => item.id !== id);
        console.log(`${id} numaralı soru kalıcı olarak silindi.`);
      },
      error: (err) => alert('Silme işlemi başarısız oldu.')
    });
  }
  addNewFaq() {
    alert('Yeni FAQ ekleme modülü açıldı!');
  }
}