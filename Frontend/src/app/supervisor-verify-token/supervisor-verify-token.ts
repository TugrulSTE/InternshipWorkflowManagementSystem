import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import {
  ApiService,
  SupervisorCodeRequestResult,
  SupervisorCodeVerificationResult,
  SupervisorTokenVerification
} from '../services/api';

@Component({
  selector: 'app-supervisor-verify-token',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './supervisor-verify-token.html',
  styleUrls: ['./supervisor-verify-token.css']
})
export class SupervisorVerifyToken implements OnInit {
  isLoading = true;
  isCodeSending = false;
  isCodeVerifying = false;
  errorMessage = '';
  codeErrorMessage = '';
  token = '';
  verificationCode = '';
  tokenDetails: SupervisorTokenVerification | null = null;
  codeRequest: SupervisorCodeRequestResult | null = null;
  verifiedResult: SupervisorCodeVerificationResult | null = null;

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
    this.token = token;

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

  requestCode() {
    if (!this.token || this.isCodeSending) {
      return;
    }

    this.codeErrorMessage = '';
    this.isCodeSending = true;
    this.apiService.requestSupervisorCode(this.token).subscribe({
      next: (result) => {
        this.codeRequest = result;
        this.verificationCode = '';
        this.isCodeSending = false;
      },
      error: (error) => {
        this.codeErrorMessage = error?.error?.message || 'Verification code could not be sent.';
        this.isCodeSending = false;
      }
    });
  }

  verifyCode() {
    if (!this.token || this.isCodeVerifying) {
      return;
    }

    this.codeErrorMessage = '';
    this.isCodeVerifying = true;
    this.apiService.verifySupervisorCode(this.token, this.verificationCode).subscribe({
      next: (result) => {
        this.verifiedResult = result;
        this.tokenDetails = result.internship;
        sessionStorage.setItem('supervisor_access_token', result.supervisor_access_token);
        sessionStorage.setItem('supervisor_access_token_expires_at', result.access_token_expires_at);
        this.isCodeVerifying = false;
      },
      error: (error) => {
        this.codeErrorMessage = error?.error?.message || 'Verification code could not be verified.';
        this.isCodeVerifying = false;
      }
    });
  }
}
