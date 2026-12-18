import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatIconModule } from '@angular/material/icon';
import { CreditRequestService } from '../../../core/services/credit-request.service';
import { errorMessage } from '../../../core/services/error-message';
import { CreditRequest, SOURCE_LABELS, STATUS_LABELS } from '../../../shared/models/credit-request.model';

/** Liste de toutes les demandes (deux canaux) et décision du conseiller. */
@Component({
  selector: 'app-credit-requests',
  imports: [
    DatePipe, DecimalPipe, FormsModule,
    MatCardModule, MatTableModule, MatButtonModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatIconModule
  ],
  templateUrl: './credit-requests.html',
  styleUrl: './credit-requests.css'
})
export class CreditRequests implements OnInit {

  private readonly api = inject(CreditRequestService);

  readonly displayedColumns = ['reference', 'clientName', 'amount', 'duration', 'source', 'submissionDate', 'status', 'actions'];
  readonly statusLabels = STATUS_LABELS;
  readonly sourceLabels = SOURCE_LABELS;

  readonly requests = signal<CreditRequest[]>([]);
  readonly error = signal('');
  readonly message = signal('');
  readonly selectedRequest = signal<CreditRequest | null>(null);
  readonly saving = signal(false);

  startDate = '';
  endDate = '';
  readonly statusFilter = signal<string>('ALL');
  decisionReason = '';

  readonly visibleRequests = computed(() => {
    const filter = this.statusFilter();
    return filter === 'ALL' ? this.requests() : this.requests().filter(r => r.status === filter);
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.byPeriod(this.startDate || undefined, this.endDate || undefined).subscribe({
      next: list => {
        this.requests.set(list);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  resetFilters(): void {
    this.startDate = '';
    this.endDate = '';
    this.statusFilter.set('ALL');
    this.load();
  }

  selectRequest(request: CreditRequest): void {
    if (request.status !== 'PENDING') {
      return;
    }
    this.selectedRequest.set(request);
    this.decisionReason = '';
    this.message.set('');
    this.error.set('');
  }

  makeDecision(status: 'ACCEPTED' | 'REJECTED'): void {
    const request = this.selectedRequest();
    if (!request) {
      return;
    }
    if (!this.decisionReason.trim()) {
      this.error.set('Veuillez saisir un motif pour cette décision.');
      return;
    }
    this.saving.set(true);
    this.api.decide(request.reference, { status, reason: this.decisionReason.trim() }).subscribe({
      next: updated => {
        this.requests.update(list => list.map(r => r.reference === updated.reference ? updated : r));
        this.message.set(`Demande ${updated.reference} ${status === 'ACCEPTED' ? 'acceptée' : 'refusée'}.`);
        this.selectedRequest.set(null);
        this.decisionReason = '';
        this.saving.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.saving.set(false);
        this.load();
      }
    });
  }

  cancelDecision(): void {
    this.selectedRequest.set(null);
    this.decisionReason = '';
  }
}
