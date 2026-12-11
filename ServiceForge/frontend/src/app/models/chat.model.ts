export interface ChatContextMessage {
  role: 'user' | 'assistant';
  content: string;
}

export interface ChatTurnRequest {
  message: string;
  context: ChatContextMessage[];
}

export interface ReservationProposal {
  requestId: string;
  jobId: number;
  sku: string;
  quantity: number;
  expiresAt: string;
  status: 'PENDING';
}

export interface ChatTurnResponse {
  status: 'SUCCESS' | 'CLARIFICATION' | 'PROPOSAL' | 'UNCERTAIN' | 'EXPIRED'
    | 'NOT_FOUND' | 'NOT_APPLICABLE' | 'CANCELED' | 'CONFIRMED' | 'PENDING';
  message: string;
  result?: Record<string, unknown> | null;
  proposal?: ReservationProposal | null;
}
