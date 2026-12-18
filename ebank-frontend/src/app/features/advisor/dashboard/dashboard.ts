import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { CreditRequestService } from '../../../core/services/credit-request.service';
import { errorMessage } from '../../../core/services/error-message';
import { CreditDashboard } from '../../../shared/models/credit-request.model';

/** Indicateurs calculés par le credit-service (les deux canaux confondus). */
@Component({
  selector: 'app-dashboard',
  imports: [DecimalPipe, FormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {

  private readonly api = inject(CreditRequestService);

  startDate = '';
  endDate = '';
  readonly stats = signal<CreditDashboard | null>(null);
  readonly error = signal('');

  /** Délai moyen affiché dans l'unité la plus lisible. */
  readonly delayLabel = computed(() => {
    const s = this.stats();
    if (!s || s.acceptedCount + s.rejectedCount === 0) {
      return '-';
    }
    if (s.averageDecisionDelayHours >= 48) {
      return `${s.averageDecisionDelay.toLocaleString('fr-FR')} jours`;
    }
    if (s.averageDecisionDelayHours >= 1) {
      return `${s.averageDecisionDelayHours.toLocaleString('fr-FR')} h`;
    }
    return `${s.averageDecisionDelayMinutes.toLocaleString('fr-FR')} min`;
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.dashboard(this.startDate || undefined, this.endDate || undefined).subscribe({
      next: s => {
        this.stats.set(s);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  resetFilters(): void {
    this.startDate = '';
    this.endDate = '';
    this.load();
  }
}
