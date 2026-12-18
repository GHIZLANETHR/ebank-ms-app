import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { TelegramLinkService } from '../../../core/services/telegram-link.service';
import { errorMessage } from '../../../core/services/error-message';
import { TelegramLinkStatus } from '../../../shared/models/telegram-link.model';

/**
 * Association du compte Telegram à l'identité E-Bank, depuis la session
 * authentifiée : le code à usage unique est à envoyer au bot avec /lier.
 */
@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe, MatCardModule, MatButtonModule, MatIconModule],
  templateUrl: './telegram-link.html',
  styleUrl: './telegram-link.css'
})
export class TelegramLink implements OnInit {

  private readonly api = inject(TelegramLinkService);

  readonly status = signal<TelegramLinkStatus | null>(null);
  readonly error = signal('');

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {
    this.api.status().subscribe({
      next: s => {
        this.status.set(s);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  generate(): void {
    this.api.generateCode().subscribe({
      next: s => this.status.set(s),
      error: err => this.error.set(errorMessage(err))
    });
  }

  unlink(): void {
    this.api.unlink().subscribe(() => this.refresh());
  }
}
