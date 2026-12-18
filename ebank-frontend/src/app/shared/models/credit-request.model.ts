export type CreditRequestStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type CreditRequestSource = 'ANGULAR' | 'TELEGRAM';

export interface CreditRequest {
  id: number;
  reference: string;
  amount: number;
  duration: number;
  status: CreditRequestStatus;
  source: CreditRequestSource;
  reason?: string | null;
  customerUsername?: string | null;
  submissionDate: string;
  decisionDate?: string | null;
}

export interface CreateCreditRequest {
  amount: number;
  duration: number;
}

export interface CreditDecision {
  status: 'ACCEPTED' | 'REJECTED';
  reason: string;
}

export interface CreditDashboard {
  pendingCount: number;
  acceptedCount: number;
  rejectedCount: number;
  totalCount: number;
  averageDecisionDelayHours: number;
  averageDecisionDelayMinutes: number;
  averageDecisionDelay: number;
}

export const STATUS_LABELS: Record<string, string> = {
  PENDING: 'En attente',
  ACCEPTED: 'Acceptée',
  REJECTED: 'Refusée'
};

export const SOURCE_LABELS: Record<string, string> = {
  ANGULAR: 'Application web',
  TELEGRAM: 'Telegram'
};
