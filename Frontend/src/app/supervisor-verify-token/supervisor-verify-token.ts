import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ApiService, SupervisorTokenVerification } from '../services/api';

@Component({
  selector: 'app-supervisor-verify-token',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './supervisor-verify-token.html',
  styleUrls: ['./supervisor-verify-token.css']
})
export class SupervisorVerifyToken implements OnInit {
  isLoading = true;
  errorMessage = '';
  tokenDetails: SupervisorTokenVerification | null = null;

  constructor(
    private route: ActivatedRoute,
    private apiService: ApiService
  ) {}

  ngOnInit() {
    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) {
      this.isLoading = false;
      this.errorMessage = 'Supervisor token is missing.';
      return;
    }

    this.apiService.verifySupervisorToken(token).subscribe({
      next: (details) => {
        this.tokenDetails = details;
        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage = error?.error?.message || 'Supervisor token could not be verified.';
        this.isLoading = false;
      }
    });
  }
}
