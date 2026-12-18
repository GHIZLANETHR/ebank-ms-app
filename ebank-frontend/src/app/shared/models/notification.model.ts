export interface AppNotification {
  id: number;
  reference: string;
  type: 'ACCEPTED' | 'REJECTED';
  title: string;
  message: string;
  createdAt: string;
  read: boolean;
}
