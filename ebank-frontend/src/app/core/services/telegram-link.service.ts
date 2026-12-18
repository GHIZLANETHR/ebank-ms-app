import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TelegramLinkStatus } from '../../shared/models/telegram-link.model';

@Injectable({ providedIn: 'root' })
export class TelegramLinkService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}/telegram-link`;

  status(): Observable<TelegramLinkStatus> {
    return this.http.get<TelegramLinkStatus>(this.baseUrl);
  }

  generateCode(): Observable<TelegramLinkStatus> {
    return this.http.post<TelegramLinkStatus>(`${this.baseUrl}/code`, {});
  }

  unlink(): Observable<void> {
    return this.http.delete<void>(this.baseUrl);
  }
}
