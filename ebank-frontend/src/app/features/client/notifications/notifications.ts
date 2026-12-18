
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';

interface Notification {
  id: number;
  title: string;
  message: string;
  date: string;
  read: boolean;
  type: 'SUCCESS' | 'ERROR' | 'INFO';
}

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatIconModule,
    MatButtonModule
  ],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class Notifications {

  notifications: Notification[] = [
    {
      id: 1,
      title: 'Demande acceptée',
      message: 'Votre demande CR-2026-0001 a été acceptée par le conseiller.',
      date: '18/12/2026',
      read: false,
      type: 'SUCCESS'
    },
    {
      id: 2,
      title: 'Demande refusée',
      message: 'Votre demande CR-2026-0002 a été refusée. Motif : revenus insuffisants.',
      date: '17/12/2026',
      read: false,
      type: 'ERROR'
    },
    {
      id: 3,
      title: 'Nouvelle demande',
      message: 'Votre demande de crédit a été enregistrée et est en attente de traitement.',
      date: '15/12/2026',
      read: true,
      type: 'INFO'
    }
  ];

  markAsRead(notification: Notification): void {
    notification.read = true;
  }

  markAllAsRead(): void {
    this.notifications.forEach(notification => {
      notification.read = true;
    });
  }

  get unreadCount(): number {
    return this.notifications.filter(n => !n.read).length;
  }

}
