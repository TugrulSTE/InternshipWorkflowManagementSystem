import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MockApiService } from '../services/mock-data-service';
import { ApiService } from '../services/api';
import { AuthService } from '../services/auth';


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
  userRole: string = 'STUDENT'; // Varsayılan

  constructor(
    private mockApiService: MockApiService,
    private authService: AuthService // <-- GERÇEK SERVİSİ ENJEKTE ETTİK
  ) {}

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
    // 1. AuthService'in anlık değişkenini dinle (Reaktif yaklaşım)
    this.authService.currentUser$.subscribe(user => {
      if (user) {
        this.userRole = user.role;
        console.log('Şu anki kullanıcının rolü:', this.userRole);
      }
    });

    // 2. Sayfa yenilendiyse (F5) Angular hafızayı siler. 
    // Backend'e "Ben kimim?" diye sorması için ensureAuthenticated'i tetikliyoruz.
    this.authService.ensureAuthenticated().subscribe();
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