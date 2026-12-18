
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-credit-request',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule
  ],
  templateUrl: './credit-request.html',
  styleUrl: './credit-request.css'
})
export class CreditRequest {

  creditForm: FormGroup;
  submitted = false;

  constructor(private fb: FormBuilder) {
    this.creditForm = this.fb.group({
      amount: [
        null,
        [Validators.required, Validators.min(1000)]
      ],
      duration: [
        null,
        [
          Validators.required,
          Validators.min(1),
          Validators.max(60)
        ]
      ]
    });
  }

  confirmRequest(): void {
    this.submitted = true;

    if (this.creditForm.invalid) {
      this.creditForm.markAllAsTouched();
      return;
    }

    const request = this.creditForm.value;

    console.log('Demande de crédit à envoyer :', request);

    alert(
      'Formulaire valide ! La connexion au serveur sera ajoutée prochainement.'
    );
  }

}
