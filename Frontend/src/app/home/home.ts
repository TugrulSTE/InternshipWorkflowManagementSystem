import { Component } from '@angular/core';
import { RouterLink } from '@angular/router'; // Bunu ekle

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink], // Buraya eklemezsen HTML'deki linkler çalışmaz
  templateUrl: './home.html',
  styleUrls: ['./home.css']
})
export class Home {}
