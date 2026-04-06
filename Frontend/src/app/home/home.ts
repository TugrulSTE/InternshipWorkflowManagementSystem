import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common'; // Döngü için eklendi
import { ApiService } from '../services/api'; // Verileri çekmek için eklendi
 

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, CommonModule], 
  templateUrl: './home.html',
  styleUrls: ['./home.css']
})
export class Home implements OnInit {
  applications: any[] = [];

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    // Sayfa açıldığında başvuruları çek
    this.apiService.getReports().subscribe({
      next: (data) => this.applications = data,
      error: (err) => console.error('Veri çekilemedi:', err)
    });
  }
}
