import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

export type AppRole = 'CLIENT' | 'ADVISOR';

/**
 * Connexion OpenID Connect avec Keycloak (Authorization Code + PKCE).
 * Le jeton d'accès est ajouté aux appels vers la Gateway par l'intercepteur.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId
  });

  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly fullName = signal('');
  readonly roles = signal<string[]>([]);

  async init(): Promise<void> {
    const ok = await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });
    this.authenticated.set(ok);
    if (ok) {
      const p = this.keycloak.tokenParsed as Record<string, any> | undefined;
      this.username.set(p?.['preferred_username'] ?? '');
      this.fullName.set([p?.['given_name'], p?.['family_name']].filter(Boolean).join(' '));
      this.roles.set(p?.['realm_access']?.['roles'] ?? []);
    }
  }

  hasRole(role: AppRole): boolean {
    return this.roles().includes(role);
  }

  /** Renvoie un jeton valide (rafraîchi s'il expire dans moins de 30 s). */
  async token(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token;
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
