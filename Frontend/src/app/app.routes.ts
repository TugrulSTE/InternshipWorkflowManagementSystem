import { Routes } from '@angular/router';
import { RoleSelection } from './role-selection/role-selection';
import { Home } from './home/home';
import { SubmitReport } from './submit-report/submit-report';
//import { CoordinatorHome } from './coordinator-home/coordinator-home';

export const routes: Routes = [
  // 1. Uygulama açıldığında direkt rol seçimine gitsin
  { path: '', component: RoleSelection }, 
  
  // 2. Öğrenci rotaları
  { path: 'home', component: Home }, 
  { path: 'submit-report', component: SubmitReport },
  { path: 'edit/:id', component: SubmitReport }, // <-- EKLENDİ
  
  // 3. Koordinatör rotası
  //{ path: 'coordinator-home', component: CoordinatorHome },
  
  // Bilinmeyen bir URL girilirse başa dönsün (opsiyonel ama iyi bir pratik)
  { path: '**', redirectTo: '' }
];