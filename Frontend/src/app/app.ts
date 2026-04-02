import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SubmitReport } from './submit-report/submit-report';

@Component({
  selector: 'app-root',
  imports: [SubmitReport],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly title = signal('iwms-frontend');
}
