import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, Booking, message, Ticket } from './api';
import { Auth } from './auth';

@Component({
  imports: [DatePipe, RouterLink],
  template: `
    <h1>Mes réservations</h1>
    @if (!auth.user()) {
      <div class="panel"><p>Connectez-vous pour voir vos réservations et vos billets.</p>
        <button class="primary" (click)="auth.login()">Se connecter</button> <button (click)="auth.register()">Créer un compte</button></div>
    } @else {
      <p><button (click)="load()">Actualiser</button></p>
      @if (error()) { <p class="notice" role="alert">{{ error() }}</p> }
      @for (b of bookings(); track b.id) {
        <article class="panel">
          <p class="row"><strong>{{ titles()[b.eventId] ?? 'Événement ' + b.eventId }}</strong><span class="badge {{ b.status }}">{{ label(b.status) }}</span></p>
          <p>Réservation n° {{ b.id }} · {{ b.quantity }} billet(s) · {{ b.totalPrice }} MAD</p>
          @if (b.status === 'PENDING_PAYMENT') {
            <p>À payer avant {{ b.expiresAt | date:'HH:mm' }}.</p>
            <button class="primary" (click)="run(api.pay(b.id, true))">Payer (simulation)</button>
            <button (click)="run(api.pay(b.id, false))">Simuler un échec</button>
            <button (click)="run(api.cancel(b.id))">Annuler</button>
          }
          @if (b.status === 'CONFIRMED') { <button (click)="show(b.id)">Voir mes billets</button> }
          @for (t of tickets()[b.id]; track t.id) { <div class="ticket">🎟 <code>{{ t.code }}</code><span class="badge">{{ t.status === 'VALID' ? 'Valide' : t.status }}</span></div> }
        </article>
      } @empty { <div class="panel"><p>Aucune réservation.</p><a routerLink="/">Découvrir les événements</a></div> }
    }
  `,
})
export class Reservations {
  api = inject(Api);
  auth = inject(Auth);
  bookings = signal<Booking[]>([]);
  tickets = signal<Record<number, Ticket[]>>({});
  error = signal('');
  titles = signal<Record<number, string>>({});
  label(status: string) {
    return ({ PENDING_PAYMENT: 'En attente de paiement', CONFIRMED: 'Confirmée', CANCELLED: 'Annulée', EXPIRED: 'Expirée' } as Record<string, string>)[status] ?? status;
  }
  constructor() { if (this.auth.user()) this.load(); }

  async load() {
    try {
      await this.api.profile();
      const list = (await this.api.myBookings()).reverse();
      this.bookings.set(list);
      for (const id of new Set(list.map(b => b.eventId))) {
        this.api.event(id).then(e => this.titles.update(t => ({ ...t, [id]: e.title }))).catch(() => {});
      }
    }
    catch (e) { this.error.set(message(e)); }
  }
  async run(action: Promise<unknown>) {
    this.error.set('');
    try {
      await action;
      // La confirmation passe par Kafka : elle arrive quelques secondes plus tard
      await new Promise(resolve => setTimeout(resolve, 3000));
    } catch (e) { this.error.set(message(e)); }
    await this.load();
  }
  async show(id: number) {
    try { const list = await this.api.tickets(id); this.tickets.update(all => ({ ...all, [id]: list })); }
    catch (e) { this.error.set(message(e)); }
  }
}
