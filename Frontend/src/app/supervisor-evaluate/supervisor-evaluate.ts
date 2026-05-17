import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

@Component({
  selector: 'app-supervisor-evaluate',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './supervisor-evaluate.html',
  styleUrls: ['./supervisor-evaluate.css']
})
export class SupervisorEvaluate implements OnInit {
  token: string | null = null;
  isLoading: boolean = true;
  isValidToken: boolean = true; // Backend hazır olana kadar true varsayıyoruz
  studentInfo: any = null;

  // Staj Değerlendirme Formu
  evaluationForm = new FormGroup({
    isEngineerPresent: new FormControl('', Validators.required),
    engineerDepartment: new FormControl(''),
    attendanceDays: new FormControl(0, [Validators.required, Validators.min(0)]),
    teamSize: new FormControl('1-5', Validators.required),
    isMultidisciplinary: new FormControl('hayir', Validators.required),
    isSuccessful: new FormControl('evet', Validators.required),
    finalScore: new FormControl('', [Validators.required, Validators.min(0), Validators.max(100)]),
    comments: new FormControl('')
  });

  constructor(
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit() {
    // 1. URL'den token'ı al
    this.token = this.route.snapshot.paramMap.get('token');
    
    if (!this.token) {
      this.isValidToken = false;
      this.isLoading = false;
      return;
    }

    // 2. MOCK: Backend'e token'ı soruyormuşuz gibi yapalım
    console.log("Kontrol edilecek token:", this.token);
    setTimeout(() => {
      // Backend'den öğrenci bilgisi geldiğini varsayıyoruz
      this.studentInfo = {
        name: 'Tuğrul',
        company: 'TÜBİTAK SAGE',
        startDate: '2025-07-01',
        endDate: '2025-08-01'
      };
      this.isLoading = false;
    }, 1000); // 1 saniye bekleme efekti
  }

  onSubmit() {
    if (this.evaluationForm.invalid) {
      alert('Lütfen tüm zorunlu alanları doldurun!');
      return;
    }

    const payload = {
      token: this.token,
      evaluationData: this.evaluationForm.value
    };

    // MOCK: Backend'e gönderiyormuş gibi yapalım
    console.log('BACKEND\'E GİDECEK VERİ:', payload);
    alert('Değerlendirme başarıyla gönderildi! Sekmeyi kapatabilirsiniz.');
    this.evaluationForm.reset();
  }
}