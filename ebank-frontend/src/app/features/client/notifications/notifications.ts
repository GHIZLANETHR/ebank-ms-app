import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { NotificationService } from '../../../core/services/notification.service';
import { errorMessage } from '../../../core/services/error-message';
import { AppNotification } from '../../../shared/models/notification.model';

/** Notifications produites par le notification-service à partir des décisions Kafka. */
@Component({
  selector: 'app-notifications',
  imports: [DatePipe, MatCardModule, MatIconModule, MatButtonModule],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class Notifications implements OnInit {

  private readonly api = inject(NotificationService);

  readonly notifications = signal<AppNotification[]>([]);
  readonly error = signal('');
  readonly unreadCount = computed(() => this.notifications().filter(n => !n.read).length);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.mine().subscribe({
      next: list => {
        this.notifications.set(list);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  markAsRead(notification: AppNotification): void {
    this.api.markAsRead(notification.id).subscribe(() =>
      this.notifications.update(list => list.map(n => n.id === notification.id ? { ...n, read: true } : n)));
  }

  markAllAsRead(): void {
    this.api.markAllAsRead().subscribe(() =>
      this.notifications.update(list => list.map(n => ({ ...n, read: true }))));
  }
}
