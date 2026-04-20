import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MockApiService } from '../services/mock-data-service';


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

  constructor(private mockApiService: MockApiService) {}

  ngOnInit() {
    this.mockApiService.getFaqs().subscribe({
      next: (data) => {
        this.faqs = data;
      },
      error: (err) => console.error('FAQ yüklenirken hata:', err)
    });
  }

  // Tıklanan sorunun cevabını aç/kapat (Accordion mantığı)
  toggleFaq(id: number) {
    this.openFaqId = this.openFaqId === id ? null : id;
  }
}