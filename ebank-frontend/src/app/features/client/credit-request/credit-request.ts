import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { CreditRequestService } from '../../../core/services/credit-request.service';
import { errorMessage } from '../../../core/services/error-message';
import { CreditRequest as CreditRequestModel } from '../../../shared/models/credit-request.model';

type Step = 'form' | 'confirm' | 'done';

/**
 * Dépôt depuis Angular : saisie -> récapitulatif -> confirmation -> référence.
 */
@Component({
  selector: 'app-credit-request',
  imports: [
    ReactiveFormsModule,
    DecimalPipe,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './credit-request.html',
  styleUrl: './credit-request.css'
})
export class CreditRequest {

  private readonly fb = inject(FormBuilder);
  private readonly api = inject(CreditRequestService);

  readonly step = signal<Step>('form');
  readonly sending = signal(false);
  readonly error = signal('');
  readonly created = signal<CreditRequestModel | null>(null);

  readonly creditForm = this.fb.group({
    amount: [null as number | null, [Validators.required, Validators.min(1000)]],
    duration: [null as number | null, [Validators.required, Validators.min(1), Validators.max(60)]]
  });

  review(): void {
    if (this.creditForm.invalid) {
      this.creditForm.markAllAsTouched();
      return;
    }
    this.error.set('');
    this.step.set('confirm');
  }

  edit(): void {
    this.step.set('form');
  }

  confirm(): void {
    const { amount, duration } = this.creditForm.getRawValue();
    this.sending.set(true);
    this.error.set('');
    this.api.create({ amount: amount!, duration: duration! }).subscribe({
      next: request => {
        this.created.set(request);
        this.step.set('done');
        this.sending.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.sending.set(false);
      }
    });
  }

  newRequest(): void {
    this.creditForm.reset();
    this.created.set(null);
    this.step.set('form');
  }
}
