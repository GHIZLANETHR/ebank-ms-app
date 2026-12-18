
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatChipsModule } from '@angular/material/chips';

interface CreditRequest {
  reference: string;
  amount: number;
  duration: number;
  submissionDate: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
  reason?: string;
}

@Component({
  selector: 'app-my-requests',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatTableModule,
    MatChipsModule
  ],
  templateUrl: './my-requests.html',
  styleUrl: './my-requests.css'
})
export class MyRequests {

  displayedColumns: string[] = [
    'reference',
    'amount',
    'duration',
    'submissionDate',
    'status',
    'reason'
  ];

  requests: CreditRequest[] = [
    {
      reference: 'CR-2026-0001',
      amount: 50000,
      duration: 24,
      submissionDate: '2026-12-10',
      status: 'PENDING'
    },
    {
      reference: 'CR-2026-0002',
      amount: 30000,
      duration: 12,
      submissionDate: '2026-12-05',
      status: 'ACCEPTED',
      reason: 'Dossier validé.'
    },
    {
      reference: 'CR-2026-0003',
      amount: 80000,
      duration: 36,
      submissionDate: '2026-11-20',
      status: 'REJECTED',
      reason: 'Revenus insuffisants.'
    }
  ];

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
