import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ApiService, FaqItem, FaqPayload } from '../services/api';
import { AuthService } from '../services/auth';
import { UserRole } from '../services/auth.types';

@Component({
  selector: 'app-faq',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  templateUrl: './faq-page.html',
  styleUrls: ['./faq-page.css']
})
export class FaqComponent implements OnInit {
  faqs: FaqItem[] = [];
  openFaqId: number | null = null;
  userRole: UserRole | null = null;
  isLoading = false;
  errorMessage = '';

  showAddForm = false;
  editingFaqId: number | null = null;
  faqForm: FormGroup;
  editForm: FormGroup;

  constructor(
    private apiService: ApiService,
    private authService: AuthService,
    private fb: FormBuilder
  ) {
    this.faqForm = this.buildFaqForm();
    this.editForm = this.buildFaqForm();
  }

  ngOnInit() {
    this.checkUserRole();
    this.loadFaqs();
  }

  get isAdmin(): boolean {
    return this.userRole === 'ADMIN';
  }

  get backLink(): string {
    if (this.userRole === 'ADMIN') return '/admin';
    if (this.userRole === 'COORDINATOR') return '/coordinator-home';
    return '/home';
  }

  loadFaqs() {
    this.isLoading = true;
    this.errorMessage = '';

    this.apiService.getFaqs().subscribe({
      next: (data) => {
        this.faqs = data;
        this.isLoading = false;
      },
      error: () => {
        this.errorMessage = 'FAQ listesi yuklenemedi.';
        this.isLoading = false;
      }
    });
  }

  checkUserRole() {
    this.authService.currentUser$.subscribe(user => {
      this.userRole = user?.role ?? null;
    });
    this.authService.ensureAuthenticated().subscribe();
  }

  toggleFaq(id: number) {
    this.openFaqId = this.openFaqId === id ? null : id;
  }

  addNewFaq() {
    this.cancelEdit();
    this.showAddForm = !this.showAddForm;
    if (!this.showAddForm) {
      this.faqForm.reset();
    }
  }

  submitNewFaq() {
    if (!this.isAdmin || this.faqForm.invalid) return;

    this.apiService.createFaq(this.toPayload(this.faqForm)).subscribe({
      next: () => {
        this.faqForm.reset();
        this.showAddForm = false;
        this.loadFaqs();
        window.alert('Soru basariyla eklendi!');
      },
      error: () => window.alert('Hata: Soru eklenemedi.')
    });
  }

  startEdit(faq: FaqItem) {
    if (!this.isAdmin) return;

    this.showAddForm = false;
    this.faqForm.reset();
    this.editingFaqId = faq.id;
    this.openFaqId = faq.id;
    this.editForm.setValue({
      question: faq.question,
      answer: faq.answer
    });
  }

  submitEdit(id: number) {
    if (!this.isAdmin || this.editForm.invalid) return;

    this.apiService.updateFaq(this.toPayload(this.editForm), id).subscribe({
      next: () => {
        this.cancelEdit();
        this.loadFaqs();
        window.alert('Soru basariyla guncellendi!');
      },
      error: () => window.alert('Hata: Soru guncellenemedi.')
    });
  }

  cancelEdit() {
    this.editingFaqId = null;
    this.editForm.reset();
  }

  removeID(id: number) {
    if (!this.isAdmin) return;
    if (!window.confirm('Bu soruyu silmek istediginize emin misiniz?')) return;

    this.apiService.deleteFaq(id).subscribe({
      next: () => {
        if (this.editingFaqId === id) {
          this.cancelEdit();
        }
        this.loadFaqs();
      },
      error: () => window.alert('Silme islemi basarisiz oldu.')
    });
  }

  trackByFaqId(_index: number, faq: FaqItem): number {
    return faq.id;
  }

  private buildFaqForm(): FormGroup {
    return this.fb.group({
      question: ['', [Validators.required, Validators.minLength(5)]],
      answer: ['', [Validators.required, Validators.minLength(10)]]
    });
  }

  private toPayload(form: FormGroup): FaqPayload {
    return {
      question: form.get('question')?.value ?? '',
      answer: form.get('answer')?.value ?? ''
    };
  }
}
