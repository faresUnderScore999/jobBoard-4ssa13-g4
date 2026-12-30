import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

export const identity = {
  url: 'http://localhost:8180',
  realm: 'AutismCare',
  clientId: 'autismcare-web',
};

async function bounded<T>(work: Promise<T>): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  try {
    return await Promise.race([
      work,
      new Promise<never>((_, reject) => {
        timer = setTimeout(() => reject(new Error('Authentication timed out')), 10000);
      }),
    ]);
  } finally {
    clearTimeout(timer);
  }
}

@Injectable({ providedIn: 'root' })
export class Session {
  private client = new Keycloak(identity);
  readonly warning = signal('');
  readonly busy = signal(false);
  readonly subject = signal('');
  readonly name = signal('Guest');
  readonly parent = signal(false);
  readonly staff = signal(false);
  readonly professional = signal(false);
  readonly child = signal(false);
  readonly admin = signal(false);
  async initialize() {
    try {
      const restore = sessionStorage.getItem('restoreSession') === 'yes';
      const signedIn = await bounded(
        this.client.init({
          pkceMethod: 'S256',
          checkLoginIframe: false,
          responseMode: 'query',
          ...(restore
            ? {
                onLoad: 'check-sso' as const,
                silentCheckSsoRedirectUri: location.origin + '/silent-sso.html',
                silentCheckSsoFallback: false,
              }
            : {}),
        }),
      );
      if (signedIn) {
        this.subject.set(this.client.subject || '');
        this.name.set(
          this.client.tokenParsed?.['given_name'] ||
            this.client.tokenParsed?.['preferred_username'] ||
            'Member',
        );
        this.parent.set(this.client.hasResourceRole('parent', 'gateway'));
        this.staff.set(
          ['admin', 'specialist'].some((r) => this.client.hasResourceRole(r, 'gateway')),
        );
        this.professional.set(
          ['admin', 'specialist', 'educator'].some((r) =>
            this.client.hasResourceRole(r, 'gateway'),
          ),
        );
        this.child.set(
          this.client.hasResourceRole('child', 'gateway')
        );

        this.admin.set(
          this.client.hasResourceRole('admin', 'gateway')
        );
        sessionStorage.setItem('restoreSession', 'yes');
      } else if (restore) sessionStorage.removeItem('restoreSession');
    } catch {
      this.warning.set('Sign-in could not complete. Check Keycloak and reload.');
    }
  }
  async authenticate() {
    if (this.busy()) return;
    this.busy.set(true);
    this.warning.set('');
    try {
      const response = await fetch(
        identity.url + '/realms/' + identity.realm + '/.well-known/openid-configuration',
        { signal: AbortSignal.timeout(5000) },
      );
      if (!response.ok) throw Error();
      sessionStorage.removeItem('restoreSession');
      if (this.subject()) await this.client.logout({ redirectUri: location.origin + '/' });
      // Keycloak n'accepte que la page d'accueil comme adresse de retour
      else await this.client.login({ redirectUri: location.origin + '/' });
    } catch {
      this.warning.set('Cannot reach Keycloak. Check your connection and try again.');
    } finally {
      this.busy.set(false);
    }
  }
  async token() {
    if (!this.subject()) return '';
    try {
      await bounded(this.client.updateToken(30));
      if (this.client.token) return this.client.token;
    } catch {}
    this.warning.set('Session expired. Reload to sign in again.');
    throw new Error('Session expired.');
  }
}
