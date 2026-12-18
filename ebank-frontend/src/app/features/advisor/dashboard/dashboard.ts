
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

interface CreditRequest {
  reference: string;
  amount: number;
  submissionDate: string;
  decisionDate?: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule
  ],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard {

  startDate = '';
  endDate = '';

  requests: CreditRequest[] = [
    {
      reference: 'CR-001',
      amount: 50000,
      submissionDate: '2026-12-01',
      status: 'PENDING'
    },
    {
      reference: 'CR-002',
      amount: 30000,
      submissionDate: '2026-12-03',
      decisionDate: '2026-12-05',
      status: 'ACCEPTED'
    },
    {
      reference: 'CR-003',
      amount: 80000,
      submissionDate: '2026-12-04',
      decisionDate: '2026-12-08',
      status: 'REJECTED'
    },
    {
      reference: 'CR-004',
      amount: 25000,
      submissionDate: '2026-12-10',
      status: 'PENDING'
    },
    {
      reference: 'CR-005',
      amount: 60000,
      submissionDate: '2026-12-12',
      decisionDate: '2026-12-13',
      status: 'ACCEPTED'
    }
  ];

  get filteredRequests(): CreditRequest[] {
    return this.requests.filter(request => {
      const date = request.submissionDate;

      const afterStart =
        !this.startDate || date >= this.startDate;

      const beforeEnd =
        !this.endDate || date <= this.endDate;

      return afterStart && beforeEnd;
    });
  }

  get pendingCount(): number {
    return this.filteredRequests.filter(
      request => request.status === 'PENDING'
    ).length;
  }

  get acceptedCount(): number {
    return this.filteredRequests.filter(
      request => request.status === 'ACCEPTED'
    ).length;
  }

  get rejectedCount(): number {
    return this.filteredRequests.filter(
      request => request.status === 'REJECTED'
    ).length;
  }

  get averageDecisionDelay(): number {
    const treatedRequests = this.filteredRequests.filter(
      request => request.decisionDate
    );

    if (treatedRequests.length === 0) {
      return 0;
    }

    const totalDays = treatedRequests.reduce((total, request) => {
      const submission = new Date(request.submissionDate);
      const decision = new Date(request.decisionDate!);

      const difference =
        decision.getTime() - submission.getTime();

      return total + difference / (1000 * 60 * 60 * 24);
    }, 0);

    return Math.round(totalDays / treatedRequests.length * 100) / 100;
  }

  resetFilters(): void {
    this.startDate = '';
    this.endDate = '';
  }

}
