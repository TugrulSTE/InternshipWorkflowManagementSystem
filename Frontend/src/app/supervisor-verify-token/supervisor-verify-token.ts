import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import {
  ApiService,
  SupervisorCodeRequestResult,
  SupervisorCodeVerificationResult,
  SupervisorDocumentDraft,
  SupervisorTokenVerification
} from '../services/api';

@Component({
  selector: 'app-supervisor-verify-token',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './supervisor-verify-token.html',
  styleUrls: ['./supervisor-verify-token.css']
})
export class SupervisorVerifyToken implements OnInit {
  private readonly accessTokenStorageKey = 'supervisor_access_token';
  private readonly accessTokenExpiryStorageKey = 'supervisor_access_token_expires_at';
  private readonly rawTokenStorageKey = 'supervisor_raw_token';

  isLoading = true;
  isCodeSending = false;
  isCodeVerifying = false;
  isDocumentLoading = false;
  isDraftSaving = false;
  isSupervisorVerified = false;
  errorMessage = '';
  codeErrorMessage = '';
  draftMessage = '';
  draftErrorMessage = '';
  token = '';
  verificationCode = '';
  verifiedAccessExpiresAt = '';
  tokenDetails: SupervisorTokenVerification | null = null;
  codeRequest: SupervisorCodeRequestResult | null = null;
  verifiedResult: SupervisorCodeVerificationResult | null = null;
  documentDraft: SupervisorDocumentDraft | null = null;

  documentForm = new FormGroup({
    engineer_name: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    engineer_profession: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    engineer_department: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    supervisor_department: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    grade: new FormControl(0, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(0), Validators.max(100)]
    }),
    absent_days: new FormControl(0, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(0)]
    }),
    company_comment: new FormControl('', { nonNullable: true })
  });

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
        this.restoreVerifiedAccess();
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
        this.isSupervisorVerified = true;
        this.verifiedAccessExpiresAt = result.access_token_expires_at;
        sessionStorage.setItem(this.accessTokenStorageKey, result.supervisor_access_token);
        sessionStorage.setItem(this.accessTokenExpiryStorageKey, result.access_token_expires_at);
        sessionStorage.setItem(this.rawTokenStorageKey, this.token);
        this.loadDocumentDraft(result.supervisor_access_token);
        this.isCodeVerifying = false;
      },
      error: (error) => {
        this.codeErrorMessage = error?.error?.message || 'Verification code could not be verified.';
        this.isCodeVerifying = false;
      }
    });
  }

  saveDocumentDraft() {
    if (this.documentForm.invalid) {
      this.documentForm.markAllAsTouched();
      this.draftErrorMessage = 'Please fill the required document fields.';
      this.draftMessage = '';
      return;
    }

    const supervisorAccessToken = sessionStorage.getItem(this.accessTokenStorageKey);
    if (!supervisorAccessToken) {
      this.draftErrorMessage = 'Supervisor access token is missing. Please verify the code again.';
      this.draftMessage = '';
      this.isSupervisorVerified = false;
      return;
    }

    const values = this.documentForm.getRawValue();
    this.isDraftSaving = true;
    this.draftErrorMessage = '';
    this.draftMessage = '';

    this.apiService.saveSupervisorDocumentDraft({
      supervisor_access_token: supervisorAccessToken,
      engineer_name: values.engineer_name,
      engineer_profession: values.engineer_profession,
      engineer_department: values.engineer_department,
      supervisor_department: values.supervisor_department,
      grade: Number(values.grade),
      absent_days: Number(values.absent_days),
      company_comment: values.company_comment
    }).subscribe({
      next: (draft) => {
        this.documentDraft = draft;
        this.patchDocumentForm(draft);
        this.draftMessage = 'Documents Draft Saved';
        this.isDraftSaving = false;
      },
      error: (error) => {
        this.draftErrorMessage = error?.error?.message || 'Document draft could not be saved.';
        this.isDraftSaving = false;
      }
    });
  }

  private restoreVerifiedAccess() {
    const storedRawToken = sessionStorage.getItem(this.rawTokenStorageKey);
    const supervisorAccessToken = sessionStorage.getItem(this.accessTokenStorageKey);
    const accessTokenExpiresAt = sessionStorage.getItem(this.accessTokenExpiryStorageKey);

    if (!supervisorAccessToken || !accessTokenExpiresAt || storedRawToken !== this.token) {
      return;
    }
    if (new Date(accessTokenExpiresAt).getTime() <= Date.now()) {
      this.clearStoredSupervisorAccess();
      return;
    }

    this.isSupervisorVerified = true;
    this.verifiedAccessExpiresAt = accessTokenExpiresAt;
    this.loadDocumentDraft(supervisorAccessToken);
  }

  private loadDocumentDraft(supervisorAccessToken: string) {
    this.isDocumentLoading = true;
    this.draftErrorMessage = '';

    this.apiService.getSupervisorDocumentDraft(supervisorAccessToken).subscribe({
      next: (draft) => {
        this.documentDraft = draft;
        this.patchDocumentForm(draft);
        this.isDocumentLoading = false;
      },
      error: (error) => {
        this.draftErrorMessage = error?.error?.message || 'Document draft could not be loaded.';
        this.isDocumentLoading = false;
        this.isSupervisorVerified = false;
        this.clearStoredSupervisorAccess();
      }
    });
  }

  private patchDocumentForm(draft: SupervisorDocumentDraft) {
    this.documentForm.patchValue({
      engineer_name: draft.engineer_name || '',
      engineer_profession: draft.engineer_profession || '',
      engineer_department: draft.engineer_department || '',
      supervisor_department: draft.supervisor_department || '',
      grade: draft.grade ?? 0,
      absent_days: draft.absent_days ?? 0,
      company_comment: draft.company_comment || ''
    });
  }

  private clearStoredSupervisorAccess() {
    sessionStorage.removeItem(this.accessTokenStorageKey);
    sessionStorage.removeItem(this.accessTokenExpiryStorageKey);
    sessionStorage.removeItem(this.rawTokenStorageKey);
  }
}
