import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
@Component({
  selector: 'app-login',
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  loginForm: FormGroup;
  selectedRole: string = 'STUDENT'; // Varsayılan rol
  isLoading: boolean = false;
  errorMessage: string = '';

  constructor(private fb: FormBuilder, private router: Router) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }
  setRole(role: string){
    this.selectedRole = role; 
  }

  onSubmit(){
    if (this.loginForm.invalid) {
      this.errorMessage = 'Lütfen geçerli bir e-posta ve şifre giriniz.';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    const loginData = {
      email: this.loginForm.value.email,
      password: this.loginForm.value.password,
      role: this.selectedRole
    };

    setTimeout(()=>{
      this.isLoading=false;
      localStorage.setItem('currentUser', JSON.stringify({ email: loginData.email, role: loginData.role }));
      if (this.selectedRole === 'STUDENT') {
        this.router.navigate(['/home']);
      } else if (this.selectedRole === 'COORDINATOR') {
        this.router.navigate(['/coordinator-home']);
      } else {
        this.router.navigate(['/home']); // Admin sayfanız varsa
      }
    }, 1000);
  }
}
