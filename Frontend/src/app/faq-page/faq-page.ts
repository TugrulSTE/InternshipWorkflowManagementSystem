import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms'; // Form eklendi
import { ApiService } from '../services/api'; // Gerçek servis
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-faq',
  standalone: true,
  imports: [CommonModule, RouterLink, FormsModule, ReactiveFormsModule], // Modüller eklendi
  templateUrl: './faq-page.html',
  styleUrls: ['./faq-page.css']
})
export class FaqComponent implements OnInit {
  faqs: any[] = [];
  openFaqId: number | null = null;
  userRole: string = 'STUDENT';
  
  // Yeni Soru Ekleme Formu İçin
  showAddForm: boolean = false;
  faqForm: FormGroup;

  constructor(
    private apiService: ApiService, // Mock yerine gerçek servis
    private authService: AuthService,
    private fb: FormBuilder
  ) {
    // Form yapısını kuruyoruz
    this.faqForm = this.fb.group({
      question: ['', [Validators.required, Validators.minLength(5)]],
      answer: ['', [Validators.required, Validators.minLength(10)]]
    });
  }

  ngOnInit() {
    this.checkUserRole();
    this.loadFaqs();
  }

  loadFaqs() {
    this.apiService.getFaqs().subscribe({
      next: (data) => this.faqs = data,
      error: (err) => console.error('FAQ yüklenirken hata:', err)
    });
  }

  checkUserRole() {
    this.authService.currentUser$.subscribe(user => {
      if (user) this.userRole = user.role;
    });
    this.authService.ensureAuthenticated().subscribe();
  }

  toggleFaq(id: number) {
    this.openFaqId = this.openFaqId === id ? null : id;
  }

  // Popup formunu aç/kapat
  addNewFaq() {
    this.showAddForm = !this.showAddForm;
  }

  // Veriyi Backend'e Gönder
  submitNewFaq() {
    if (this.faqForm.invalid) return;

    this.apiService.createFaq(this.faqForm.value).subscribe({
      next: (response) => {
        // Listeyi yenile ve formu kapat
        this.faqs.push(response); // Veya doğrudan loadFaqs() çağrılabilir
        this.faqForm.reset();
        this.showAddForm = false;
        alert('Soru başarıyla eklendi!');
      },
      error: (err) => alert('Hata: Soru eklenemedi.')
    });
  }

  removeID(id: number) {
    if (!confirm('Bu soruyu silmek istediğinize emin misiniz?')) return;

    this.apiService.deleteFaq(id).subscribe({
      next: () => {
        this.faqs = this.faqs.filter(item => item.id !== id);
      },
      error: (err) => alert('Silme işlemi başarısız oldu.')
    });
  }
}