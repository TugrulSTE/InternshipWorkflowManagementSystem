import { Component } from '@angular/core';

@Component({
  selector: 'app-admin-home',
  standalone: true,
  template: `
    <main class="admin-home">
      <section class="admin-card">
        <h1>Admin Dashboard</h1>
        <p>Admin login works. Full admin tools can be added here in the next iteration.</p>
      </section>
    </main>
  `,
  styles: [`
    .admin-home {
      min-height: 100vh;
      display: grid;
      place-items: center;
      background: linear-gradient(135deg, #f6f7fb, #eef1f6);
      padding: 2rem;
    }

    .admin-card {
      max-width: 520px;
      width: 100%;
      padding: 2rem;
      border-radius: 18px;
      background: #fff;
      box-shadow: 0 18px 45px rgba(20, 24, 40, 0.14);
      text-align: center;
    }

    h1 {
      margin: 0 0 0.75rem;
      color: #1f2937;
    }

    p {
      margin: 0;
      color: #5b6472;
    }
  `]
})
export class AdminHome {
}
