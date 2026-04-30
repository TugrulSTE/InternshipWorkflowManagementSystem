import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../services/api';
import { Router } from '@angular/router';
import { SemesterService } from '../services/semester';
import { AuthService } from '../services/auth';
import { CreateSemesterComponent } from '../pages/create-semester/create-semester';

@Component({
  selector: 'app-coordinator-home',
  standalone: true,
  imports: [CommonModule, CreateSemesterComponent],
  templateUrl: './coordinator-home.html',
  styleUrls: ['./coordinator-home.css']
})
export class CoordinatorHome implements OnInit {
  activeTab: string = 'dashboard';
  assessments: any[] = [];
  activeSemester: any = null;
  semesters: any[] = [];
  selectedSemesterId: number | null = null;

  stats = {
    total: 0,
    approved: 0,
    rejected: 0,
    pending: 0,
    approvedPercent: 0,
    rejectedPercent: 0,
    pendingPercent: 0
  };

  constructor(
    public authService: AuthService,
    private router: Router,
    private apiService: ApiService,
    private semesterService: SemesterService
  ) {}

  ngOnInit() {
    this.loadAllSemesters();
    this.loadActiveSemester();

    this.semesterService.currentSemester.subscribe(data => {
      if (data) {
        this.activeSemester = this.normalizeSemester(data);
      }
    });
  }

  onSemesterCreated() {
    this.activeTab = 'semester';
    this.loadAllSemesters();
    this.loadActiveSemester();
  }

  loadAllSemesters() {
    this.apiService.getSemesters(0, 100).subscribe({
      next: (data: any) => {
        const semesterList = data?.semesters || data?.content || data?.semesterResponses || data || [];
        this.semesters = Array.isArray(semesterList)
          ? semesterList.map((semester: any) => this.normalizeSemester(semester))
          : [];

        if (this.semesters.length > 0 && !this.selectedSemesterId) {
          this.selectedSemesterId = this.semesters[0].semesterId;
        }
      },
      error: (err) => console.error('Semesters could not be loaded:', err)
    });
  }

  onSemesterChange(event: any) {
    this.selectedSemesterId = +event.target.value;
    this.fetchAllData();
  }

  loadActiveSemester() {
    this.apiService.getCurrentActiveSemester().subscribe({
      next: (data: any) => {
        if (!data) {
          return;
        }

        this.activeSemester = this.normalizeSemester(data);
        this.selectedSemesterId = this.activeSemester.semesterId;
        this.fetchAllData();
      },
      error: (err: any) => {
        console.error('Active semester information could not be retrieved:', err);
      }
    });
  }

  switchTab(tabName: string) {
    this.activeTab = tabName;
    this.fetchAllData();
  }

  fetchAllData() {
    if (!this.selectedSemesterId) {
      this.assessments = [];
      this.calculateStats([]);
      return;
    }

    const params = { semester_id: this.selectedSemesterId };

    this.apiService.getReports(params).subscribe(allReports => {
      this.apiService.getPendingAssessments().subscribe(data => {
        const pendingList = data.assessments || data || [];

        this.assessments = pendingList
          .map((assess: any) => {
            const matchingApp = allReports.find((r: any) => {
              const reportApplicationId = r.applicationId || r.application_id;
              const assessmentApplicationId = assess.applicationId || assess.application_id;
              return reportApplicationId === assessmentApplicationId;
            });

            if (!matchingApp) {
              return null;
            }

            return {
              ...assess,
              company_name: matchingApp.company_name || matchingApp.companyName || 'Unknown',
              student_name: matchingApp.student_name || matchingApp.studentName || 'Unknown'
            };
          })
          .filter(Boolean);
      });

      this.calculateStats(allReports);
    });
  }

  calculateStats(reports: any[]) {
    this.stats.total = reports.length;
    this.stats.approved = reports.filter(r => r.status === 'APPROVED').length;
    this.stats.rejected = reports.filter(r => r.status === 'REJECTED').length;
    this.stats.pending = reports.filter(r => r.status === 'SUBMITTED' || r.status === 'PENDING_REVIEW').length;

    if (this.stats.total > 0) {
      this.stats.approvedPercent = (this.stats.approved / this.stats.total) * 100;
      this.stats.rejectedPercent = (this.stats.rejected / this.stats.total) * 100;
      this.stats.pendingPercent = (this.stats.pending / this.stats.total) * 100;
    } else {
      this.stats.approvedPercent = 0;
      this.stats.rejectedPercent = 0;
      this.stats.pendingPercent = 0;
    }
  }

  checkAssessmentRules(assessment: any): string[] {
    const errors: string[] = [];
    if (!this.activeSemester) {
      return errors;
    }

    const semesterStart = new Date(this.activeSemester.start).getTime();
    const internStart = new Date(assessment.application?.start_date).getTime();

    if (internStart < semesterStart) {
      errors.push(`Internship date (${assessment.application?.start_date}) is before semester start (${this.activeSemester.start})!`);
    }

    if (assessment.application?.student?.userId === 'N/A' || !assessment.application?.student?.userId) {
      errors.push('Student not found in the authorized list!');
    }

    return errors;
  }

  approveAssessment(assessment: any) {
    const comment = prompt('Enter approval comment:');
    if (!comment) {
      return;
    }

    this.apiService.approveAssessment(assessment.assessmentId, comment).subscribe({
      next: () => {
        alert('Assessment approved successfully!');
        this.fetchAllData();
      }
    });
  }

  rejectAssessment(assessment: any) {
    const reason = prompt('Enter rejection reason:');
    if (!reason) {
      return;
    }

    this.apiService.rejectAssessment(assessment.assessmentId, reason).subscribe({
      next: () => {
        alert('Assessment rejected!');
        this.fetchAllData();
      }
    });
  }

  downloadPDF(assessment: any) {
    const applicationId = assessment.applicationId || assessment.application_id;

    if (!applicationId) {
      alert('PDF download failed: Application ID not found.');
      return;
    }

    const a = document.createElement('a');
    a.href = this.apiService.getReportPdfUrl(applicationId);
    a.download = `${assessment.companyName || assessment.company_name || 'Internship'}_Report.pdf`;
    a.click();
  }

  onLogout() {
    this.authService.logout().subscribe({
      next: () => {
        this.router.navigate(['/login']);
      }
    });
  }

  private normalizeSemester(semester: any) {
    return {
      ...semester,
      semesterId: semester.semesterId || semester.semester_id || semester.id,
      name: semester.name || semester.termName || semester.term_name,
      termName: semester.termName || semester.term_name || semester.name,
      start: semester.start || semester.startDate || semester.start_date,
      end: semester.end || semester.endDate || semester.end_date,
      deadline: semester.deadline || semester.applicationDeadline || semester.application_deadline,
      active: semester.active === true
    };
  }
}
