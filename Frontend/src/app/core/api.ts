import { inject, Injectable, ErrorHandler, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { Session } from './session';

export function problem(error: unknown) {
  if (error instanceof HttpErrorResponse) {
    const messages: Record<number, string> = {
      0: 'Connection lost or request timed out. Check your connection.',
      400: 'Check the fields and try again.',
      401: 'Sign in again to continue.',
      403: 'Your account does not have permission for this action.',
      404: 'This record or endpoint is unavailable.',
      409: 'This action conflicts with existing data. Refresh and check availability.',
      429: 'Too many requests. Wait a moment and retry.',
    };
    return (
      messages[error.status] ||
      (error.status >= 500
        ? 'The service is unavailable. Try again shortly.'
        : 'Unexpected server response. Please retry.')
    );
  }
  return error instanceof UserError
    ? error.message
    : 'Something went wrong. Please retry or reload the page.';
}
export class UserError extends Error {}
@Injectable({ providedIn: 'root' })
export class Unexpected implements ErrorHandler {
  message = signal('');
  handleError(error: unknown) {
    console.error(error);
    this.message.set(problem(error));
  }
}
export const id = (value: string | number) => encodeURIComponent(String(value));
@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  session = inject(Session);
  async request<T>(method: string, path: string, body?: unknown) {
    let token = '';
    try {
      token = await this.session.token();
    } catch {
      throw new UserError('Session expired. Reload and sign in again.');
    }
    return firstValueFrom(
      this.http.request<T>(method, '/backend' + path, {
        body,
        timeout: 10000,
        headers: token ? { Authorization: 'Bearer ' + token } : {},
      }),
    );
  }
  async list<T extends object>(path: string, valid: (row: T) => boolean) {
    const rows = await this.request<T[]>('GET', path);
    if (!Array.isArray(rows) || !rows.every((row) => row && typeof row === 'object' && valid(row)))
      throw new UserError('The service returned incomplete data. Try refreshing.');
    return rows;
  }
}
