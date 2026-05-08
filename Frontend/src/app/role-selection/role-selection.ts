import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-role-selection',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="container mt-5 text-center">
      <div class="card shadow border-0 bg-light p-5 mx-auto" style="max-width: 600px;">
        <h1 class="mb-4 fw-bold text-primary">Staj Takip Sistemi</h1>
        <p class="text-muted mb-5">Lütfen sisteme giriş yapmak istediğiniz rolü seçin. (Demo 1)</p>
        
        <div class="d-flex justify-content-center gap-4">
          <button class="btn btn-primary btn-lg px-4 shadow" routerLink="/home">
            👨‍🎓 Öğrenci Girişi
          </button>
          
          <button class="btn btn-dark btn-lg px-4 shadow" routerLink="/coordinator-home">
            👨‍🏫 Koordinatör Girişi
          </button>
        </div>
      </div>
    </div>
  `
})
export class RoleSelection {}