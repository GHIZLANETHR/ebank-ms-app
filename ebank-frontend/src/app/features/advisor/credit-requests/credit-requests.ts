
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatDialogModule } from '@angular/material/dialog';

interface CreditRequest {
  reference: string;
  clientName: string;
  amount: number;
  duration: number;
  submissionDate: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
  reason?: string;
}

@Component({
  selector: 'app-credit-requests',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatCardModule,
    MatTableModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatDialogModule
  ],
  templateUrl: './credit-requests.html',
  styleUrl: './credit-requests.css'
})
export class CreditRequests {

  displayedColumns: string[] = [
    'reference',
    'clientName',
    'amount',
    'duration',
    'submissionDate',
    'status',
    'actions'
  ];

  requests: CreditRequest[] = [
    {
      reference: 'CR-001',
      clientName: 'Ahmed',
      amount: 50000,
      duration: 24,
      submissionDate: '2026-12-01',
      status: 'PENDING'
    },
    {
      reference: 'CR-002',
      clientName: 'Sara',
      amount: 30000,
      duration: 12,
      submissionDate: '2026-12-03',
      status: 'ACCEPTED',
      reason: 'Dossier validé.'
    },
    {
      reference: 'CR-003',
      clientName: 'Youssef',
      amount: 80000,
      duration: 36,
      submissionDate: '2026-12-04',
      status: 'REJECTED',
      reason: 'Revenus insuffisants.'
    }
  ];

  selectedRequest: CreditRequest | null = null;
  decisionReason = '';

  selectRequest(request: CreditRequest): void {
    if (request.status !== 'PENDING') {
      return;
    }

    this.selectedRequest = request;
    this.decisionReason = '';
  }

  makeDecision(status: 'ACCEPTED' | 'REJECTED'): void {

    if (!this.selectedRequest) {
      return;
    }

    if (!this.decisionReason.trim()) {
      alert('Veuillez saisir un motif pour cette décision.');
      return;
    }

    this.selectedRequest.status = status;
    this.selectedRequest.reason = this.decisionReason.trim();

    alert(
      status === 'ACCEPTED'
        ? 'Demande acceptée avec succès.'
        : 'Demande refusée avec succès.'
    );

    this.selectedRequest = null;
    this.decisionReason = '';
  }

  cancelDecision(): void {
    this.selectedRequest = null;
    this.decisionReason = '';
  }

  getStatusLabel(status: string): string {
    switch (status) {
      case 'PENDING':
        return 'En attente';
      case 'ACCEPTED':
        return 'Acceptée';
      case 'REJECTED':
        return 'Refusée';
      default:
        return status;
    }
  }
}
