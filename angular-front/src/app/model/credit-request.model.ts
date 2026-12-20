
export enum CreditRequestStatus {
  PENDING = 'PENDING',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED'
}

export interface CreditRequest {
  id?: number;
  reference: string;
  amount: number;
  duration: number;
  status: CreditRequestStatus;
  submittedAt: string;
  decisionAt?: string;
  decisionReason?: string;
}

export interface CreateCreditRequest {
  amount: number;
  duration: number;
}
