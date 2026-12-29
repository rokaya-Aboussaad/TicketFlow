import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class Auth {
  private keycloak = new Keycloak({ url: 'http://localhost:8095', realm: 'ticketflow', clientId: 'ticketflow-web' });
  readonly user = signal<string | null>(null);

  readonly down = signal(false);
  readonly roles = signal<string[]>([]);

  has(...wanted: string[]) { return wanted.some(r => this.roles().includes(r)); }

  private async reachable() {
    try {
      const r = await fetch('http://localhost:8095/realms/ticketflow/.well-known/openid-configuration', { signal: AbortSignal.timeout(4000) });
      return r.ok;
    } catch { return false; }
  }

  async init() {
    this.down.set(!(await this.reachable()));
    if (this.down()) return;
    try {
      // Code d'autorisation avec PKCE ; la session est retrouvée après un rechargement
      const ok = await this.keycloak.init({
        pkceMethod: 'S256', checkLoginIframe: false, onLoad: 'check-sso',
        silentCheckSsoRedirectUri: location.origin + '/silent-check-sso.html',
      });
      this.roles.set(this.keycloak.realmAccess?.roles ?? []);
      this.user.set(ok ? (this.keycloak.tokenParsed?.['given_name'] ?? 'Mon compte') : null);
    } catch {
      this.user.set(null);
    }
  }

  async login() { await this.go(() => this.keycloak.login({ redirectUri: location.href })); }
  async register() { await this.go(() => this.keycloak.register({ redirectUri: location.href })); }

  private async go(action: () => Promise<void>) {
    // Évite la page d'erreur du navigateur si Keycloak est arrêté
    const up = await this.reachable();
    this.down.set(!up);
    if (!up) return;
    if (!this.keycloak.didInitialize) await this.init();
    await action();
  }

  logout() { return this.keycloak.logout({ redirectUri: location.origin }); }

  async token(): Promise<string | null> {
    if (!this.keycloak.authenticated) return null;
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.login();
    }
    return this.keycloak.token ?? null;
  }
}
