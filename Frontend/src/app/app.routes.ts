import { Routes } from '@angular/router';
import { SubmitReport } from './submit-report/submit-report';
import { Home } from './home/home';

export const routes: Routes = [
  { path: '', component: Home },
  // Tarayıcıya /submit-report yazınca bu bileşeni aç
  { path: 'submit-report', component: SubmitReport },
  
  // Ana sayfayı (boş adres) istersen boş bırakabilir veya intro sayfasında tutabilirsin
  // { path: '', redirectTo: 'submit-report', pathMatch: 'full' } 
];