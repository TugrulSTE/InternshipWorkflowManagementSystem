import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './profile.html',
  styleUrls: ['./profile.css']
})
export class Profile {
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  
  message = '';
  isError = false;

  constructor(public authService: AuthService, private router: Router) {}

  changePassword() {
    this.message = '';
    this.isError = false;

    if (this.newPassword !== this.confirmPassword) {
      this.isError = true;
      this.message = 'New passwords do not match.';
      return;
    }

    if (this.newPassword.length < 8) {
      this.isError = true;
      this.message = 'New password must be at least 8 characters long.';
      return;
    }

    this.authService.changePassword(this.currentPassword, this.newPassword).subscribe({
      next: (res) => {
        this.isError = false;
        this.message = res.message || 'Password changed successfully.';
        this.currentPassword = '';
        this.newPassword = '';
        this.confirmPassword = '';
      },
      error: (err) => {
        this.isError = true;
        this.message = err.error?.message || 'An error occurred while changing password.';
      }
    });
  }

  onLogout() {
    this.authService.logout().subscribe({
      next: () => {
        this.router.navigate(['/login']);
      }
    });
  }
}
