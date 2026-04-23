import { ApplicationConfig, provideBrowserGlobalErrorListeners, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';

import { provideHttpClient } from '@angular/common/http'; 
import { MockApiService } from './services/mock-data-service';
import { ApiService } from './services/api';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    provideHttpClient(),
    { 
    provide: MockApiService, // Bileşenler bunu isteyecek
    useClass: ApiService    // Ama Angular bunu verecek
  }
  ]
};