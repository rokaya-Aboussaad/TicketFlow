import { HttpClient, HttpInterceptorFn } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { from, switchMap, firstValueFrom } from 'rxjs';
import { Auth } from './auth';

export interface Tier { id: number; name: string; price: number; availableSeats: number; }
export interface EventItem {
  id: number; title: string; description: string | null; venue: string; city: string | null;
  startsAt: string; price: number; availableSeats: number; category: { name: string } | null; tiers: Tier[];
}
export interface Page { content: EventItem[]; page: number; totalPages: number; totalElements: number; }
export interface Booking { id: number; eventId: number; quantity: number; totalPrice: number; status: string; expiresAt: string; }
export interface Ticket { id: number; code: string; status: string; }

export const bearer: HttpInterceptorFn = (req, next) =>
  from(inject(Auth).token()).pipe(
    switchMap(token => next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req))
  );

// Message lisible à partir d'une erreur de l'API
export function message(error: any): string {
  if ([0, 500, 502, 503, 504].includes(error?.status)) return 'Le service démarre ou est indisponible. Réessayez dans un instant.';
  return error?.error?.error ?? 'Une erreur est survenue.';
}

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private get<T>(url: string, params: Record<string, string | number> = {}) {
    return firstValueFrom(this.http.get<T>('/api/v1' + url, { params }));
  }
  private post<T>(url: string, body: unknown = null, headers: Record<string, string> = {}) {
    return firstValueFrom(this.http.post<T>('/api/v1' + url, body, { headers }));
  }

  events(q: string, city: string, categoryId: number | null, page: number) {
    return this.get<Page>('/events', { q, city, page, size: 9, ...(categoryId ? { categoryId } : {}) });
  }
  managed() { return this.get<(EventItem & { status: string; capacity: number })[]>('/events/manage'); }
  createEvent(body: unknown) { return this.post<EventItem>('/events', body); }
  action(id: number, name: 'publish' | 'close' | 'archive') { return this.post(`/events/${id}/${name}`); }
  addTier(id: number, body: unknown) { return this.post(`/events/${id}/tiers`, body); }
  createCategory(name: string) { return this.post('/categories', { name }); }
  verify(code: string) { return this.get<{ status: string; eventId: number }>(`/tickets/verify/${encodeURIComponent(code)}`); }
  categories() { return this.get<{ id: number; name: string }[]>('/categories'); }
  event(id: number) { return this.get<EventItem>(`/events/${id}`); }
  profile() { return this.get<unknown>('/customers/me'); }
  book(eventId: number, quantity: number, tierId: number | null, key: string) {
    return this.post<Booking>('/bookings', { eventId, quantity, tierId }, { 'Idempotency-Key': key });
  }
  myBookings() { return this.get<Booking[]>('/me/bookings'); }
  pay(bookingId: number, simulateSuccess: boolean) { return this.post('/payments', { bookingId, simulateSuccess }); }
  cancel(id: number) { return this.post<Booking>(`/bookings/${id}/cancel`); }
  tickets(bookingId: number) { return this.get<Ticket[]>(`/tickets/booking/${bookingId}`); }
}
