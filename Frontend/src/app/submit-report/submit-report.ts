import { Component } from '@angular/core';
import { FormGroup, FormControl, ReactiveFormsModule } from '@angular/forms';

@Component({
  selector: 'app-submit-report',
  templateUrl: './submit-report.html',
  styleUrls: ['./submit-report.css'],
  standalone: true,
  imports: [ReactiveFormsModule]
})
export class SubmitReport {
  reportForm = new FormGroup({
    studentName: new FormControl(''),
    studentClass: new FormControl(''),
    studentNumber: new FormControl(''),
    companyName: new FormControl(''),
    companyAddress: new FormControl(''),
    reportDetails: new FormControl('') // Bu senin önceki detay alanın
  });

  onSubmit() {
    console.log('Form Verileri:', this.reportForm.value);
  }
}