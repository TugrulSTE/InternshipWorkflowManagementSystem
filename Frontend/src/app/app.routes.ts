import { Routes } from '@angular/router';
import { Home } from './home/home';
import { SubmitReport } from './submit-report/submit-report';
import { CoordinatorHome } from './coordinator-home/coordinator-home';
import { CreateSemesterComponent } from './pages/create-semester/create-semester';
import { FaqComponent } from './faq-page/faq-page';
import { Login } from './login/login';
import { AdminHome } from './admin-home/admin-home';
import { authGuard, roleGuard } from './services/auth.guard';
import { SupervisorVerifyToken } from './supervisor-verify-token/supervisor-verify-token';

import { GenerateReportComponent } from './generate-report/generate-report';
import { SupervisorEvaluate } from './supervisor-evaluate/supervisor-evaluate';

export const routes: Routes = [
  { path: '', component: Login },
  { path: 'login', component: Login },
  { path: 'supervisor/verify-token', component: SupervisorVerifyToken },
  { path: 'generate-report', component: GenerateReportComponent, canActivate: [roleGuard], data: { roles: ['STUDENT'] } },

  { path: 'home', component: Home, canActivate: [roleGuard], data: { roles: ['STUDENT'] } },
  { path: 'submit-report', component: SubmitReport, canActivate: [roleGuard], data: { roles: ['STUDENT'] } },
  { path: 'submit-report/:id', component: SubmitReport, canActivate: [roleGuard], data: { roles: ['STUDENT'] } },
  { path: 'edit/:id', component: SubmitReport, canActivate: [roleGuard], data: { roles: ['STUDENT'] } },
  { path: 'evaluate/:token', component: SupervisorEvaluate }, // Public route
  { path: 'coordinator-home', component: CoordinatorHome, canActivate: [roleGuard], data: { roles: ['COORDINATOR', 'ADMIN'] } },
  { path: 'create-semester', component: CreateSemesterComponent, canActivate: [roleGuard], data: { roles: ['COORDINATOR', 'ADMIN'] } },
  { path: 'admin', component: AdminHome, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
  { path: 'faq', component: FaqComponent, canActivate: [authGuard] },

  { path: '**', redirectTo: '' }
];
