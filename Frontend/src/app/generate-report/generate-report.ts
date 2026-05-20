import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { NotificationService } from '../services/notification_service';

@Component({
  selector: 'app-generate-report',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './generate-report.html',
  styleUrls: ['./generate-report.css']
})
export class GenerateReportComponent {
  constructor(private notify: NotificationService)
  {}
  reportForm = new FormGroup({
    studentName: new FormControl('', Validators.required),
    studentId: new FormControl('', Validators.required),
    department: new FormControl('Computer Engineering', Validators.required),
    companyName: new FormControl('', Validators.required),
    startDate: new FormControl('', Validators.required),
    endDate: new FormControl('', Validators.required),
    supervisorName: new FormControl('', Validators.required),
    dailyTasks: new FormControl('', Validators.required),
    conclusion: new FormControl('', Validators.required)
  });

  currentDate: Date = new Date();

  printReport() {
    if (this.reportForm.invalid) {
      this.notify.show('Please fill out all required fields before generating the report.', "success");
      return;
    }
    window.print();
  }
}
