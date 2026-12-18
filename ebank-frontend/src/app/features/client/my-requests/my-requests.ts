import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatChipsModule } from '@angular/material/chips';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { CreditRequestService } from '../../../core/services/credit-request.service';
import { errorMessage } from '../../../core/services/error-message';
import {
  CreditRequest, SOURCE_LABELS, STATUS_LABELS
} from '../../../shared/models/credit-request.model';

/** Toutes les demandes du client connecté, quel que soit le canal de dépôt. */
@Component({
  selector: 'app-my-requests',
  imports: [DatePipe, DecimalPipe, MatCardModule, MatTableModule, MatChipsModule, MatButtonModule, MatIconModule],
  templateUrl: './my-requests.html',
  styleUrl: './my-requests.css'
})
export class MyRequests implements OnInit {

  private readonly api = inject(CreditRequestService);

  readonly displayedColumns = ['reference', 'amount', 'duration', 'source', 'submissionDate', 'status', 'reason'];
  readonly requests = signal<CreditRequest[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly statusLabels = STATUS_LABELS;
  readonly sourceLabels = SOURCE_LABELS;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.myRequests().subscribe({
      next: list => {
        this.requests.set(list);
        this.error.set('');
        this.loading.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      }
    });
  }
}
