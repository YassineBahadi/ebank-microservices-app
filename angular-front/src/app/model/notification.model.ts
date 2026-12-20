export interface Notification {
  id: number;
  eventId: string;
  customerId: number;
  reference: string;
  message: string;
  status: 'ACCEPTED' | 'REJECTED';
  createdAt: string;
  read: boolean;
}
