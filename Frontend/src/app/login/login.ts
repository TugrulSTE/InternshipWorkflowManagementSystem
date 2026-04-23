import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth';
import { UserRole } from '../services/auth.types';

@Component({
  selector: 'app-login',
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  loginForm: FormGroup;
  selectedRole: UserRole = 'STUDENT';
  isLoading: boolean = false;
  errorMessage: string = '';

  constructor(private fb: FormBuilder, private router: Router, private authService: AuthService) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      rememberMe: [false]
    });
  }

  setRole(role: UserRole) {
    this.selectedRole = role;
  }

  // login.ts

// 1. selectedRole değişkenini ve setRole fonksiyonunu tamamen silebilirsin.
// selectedRole: UserRole = 'STUDENT'; <--- SİL

onSubmit() {
  if (this.loginForm.invalid) {
    this.errorMessage = 'Lütfen geçerli bir e-posta ve şifre giriniz.';
    return;
  }

  this.isLoading = true;
  this.errorMessage = '';

  // 2. authService.login içinden 'this.selectedRole' parametresini KALDIR.
  // Sadece email, password ve rememberMe kalsın.
  this.authService.login(
    this.loginForm.value.email,
    this.loginForm.value.password,
    !!this.loginForm.value.rememberMe
  ).subscribe({
    next: (user) => {
      this.isLoading = false;
      // Burası çok kritik: Backend'den gelen 'user.role' bilgisine göre otomatik yönlenir.
      this.router.navigate([this.authService.redirectPathForRole(user.role)]);
    },
    error: (error) => {
      this.isLoading = false;
      this.errorMessage = error?.error?.message || 'Login failed. Please check your credentials.';
    }
  });
}
}
