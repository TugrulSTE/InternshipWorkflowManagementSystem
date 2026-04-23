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

  onSubmit() {
    if (this.loginForm.invalid) {
      this.errorMessage = 'Lutfen gecerli bir e-posta ve sifre giriniz.';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.login(
      this.loginForm.value.email,
      this.loginForm.value.password,
      this.selectedRole,
      !!this.loginForm.value.rememberMe
    ).subscribe({
      next: (user) => {
        this.isLoading = false;
        this.router.navigate([this.authService.redirectPathForRole(user.role)]);
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error?.error?.message || 'Login failed. Please check your credentials.';
      }
    });
  }
}
