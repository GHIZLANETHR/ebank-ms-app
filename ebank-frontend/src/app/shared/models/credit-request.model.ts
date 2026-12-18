
export enum CreditRequestStatus {
  PENDING = 'PENDING',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED'
}

export interface CreditRequest {
  id?: number;
  reference?: string;
  amount: number;
  duration: number;
  status: CreditRequestStatus;
  reason?: string;
  submissionDate?: string;
  decisionDate?: string;
}

export interface CreateCreditRequest {
  amount: number;
  duration: number;
}

export interface CreditDecision {
  status: CreditRequestStatus.ACCEPTED | CreditRequestStatus.REJECTED;
  reason: string;
}
