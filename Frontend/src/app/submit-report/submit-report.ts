import { Component } from '@angular/core';
import { FormGroup, FormControl, ReactiveFormsModule } from '@angular/forms';

@Component({
  selector: 'app-submit-report',
  templateUrl: './submit-report.html',
  styleUrls: ['./submit-report.css'],
  standalone: true,
  imports: [ReactiveFormsModule]
})
export class SubmitReport {
  selectedFile: File | null = null;
  reportForm = new FormGroup({
    studentName: new FormControl(''),
    studentClass: new FormControl(''),
    studentNumber: new FormControl(''),
    companyName: new FormControl(''),
    companyAddress: new FormControl(''),
    reportDetails: new FormControl('') 
  });
  onFileSelected(event: any) {
    
    const file: File = event.target.files[0];
    if (file) {
      this.selectedFile = file;
      console.log('Dosya başarıyla seçildi:', this.selectedFile.name);
    }
  }
  onSubmit() {
    const formData = new FormData();

    
    formData.append('studentName', this.reportForm.get('studentName')?.value || '');
    formData.append('studentClass', this.reportForm.get('studentClass')?.value || '');
    formData.append('studentNumber', this.reportForm.get('studentNumber')?.value || '');
    formData.append('companyName', this.reportForm.get('companyName')?.value || '');
    formData.append('companyAddress', this.reportForm.get('companyAddress')?.value || '');
    formData.append('reportDetails', this.reportForm.get('reportDetails')?.value || '');

    
    if (this.selectedFile) {
   
      formData.append('reportPdf', this.selectedFile, this.selectedFile.name);
    } else {
      alert('Lütfen bir PDF dosyası seçin!');
      return; 
    }

  
    console.log('Hazırlanan FormData Paketi:');
    formData.forEach((value, key) => {
      console.log(key + ':', value);
    });
    console.log('Form Verileri:', this.reportForm.value);
  }
  onClear(fileInput: HTMLInputElement){
    this.reportForm.reset();
    this.selectedFile = null;
    fileInput.value = '';
  }
}