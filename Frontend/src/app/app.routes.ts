import { Routes } from '@angular/router';
import { RoleSelection } from './role-selection/role-selection';
import { Home } from './home/home';
import { SubmitReport } from './submit-report/submit-report';
import { CoordinatorHome } from './coordinator-home/coordinator-home';
import { CreateSemesterComponent } from './pages/create-semester/create-semester';
import { FaqComponent } from './faq-page/faq-page';
import { Login } from './login/login';

export const routes: Routes = [
  // 1. Uygulama açıldığında direkt rol seçimine gitsin
  { path: '', component: Login }, 
  
  // 2. Öğrenci rotaları
  { path: 'home', component: Home }, 
  { path: 'submit-report', component: SubmitReport },
  { path: 'submit-report/:id', component: SubmitReport },
  { path: 'edit/:id', component: SubmitReport },
  
  // 3. Koordinatör rotası
  { path: 'coordinator-home', component: CoordinatorHome },
  { path: 'faq', component: FaqComponent },
  // 4. Yeni eklenen CreateSemesterComponent rotası
  { path: 'create-semester', component: CreateSemesterComponent }, 
  { path: 'login', component: Login }, 
  
  // Bilinmeyen bir URL girilirse başa dönsün (opsiyonel ama iyi bir pratik)
  { path: '**', redirectTo: '' }
];
