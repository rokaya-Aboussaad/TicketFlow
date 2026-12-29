import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api, EventItem, message } from './api';
import { Auth } from './auth';

@Component({
  imports: [FormsModule, DatePipe, RouterLink],
  template: `
    <a routerLink="/">← Tous les événements</a>
    @if (event(); as e) {
      <section class="hero small">
        <span class="badge">{{ e.category?.name ?? 'Événement' }}</span>
        <h1>{{ e.title }}</h1>
        <p>{{ e.startsAt | date:'dd/MM/yyyy à HH:mm' }} · {{ e.venue }} {{ e.city }}</p>
      </section>
      <div class="split">
        <div class="panel"><h2>À propos</h2><p>{{ e.description || 'Aucune description pour le moment.' }}</p><p>{{ e.availableSeats }} places disponibles</p></div>
        <form class="panel" (ngSubmit)="book()">
          <h2>Réserver</h2>
          @if (e.tiers.length) {
            <label>Catégorie de billet
              <select name="tier" [(ngModel)]="tierId" required>
                @for (t of e.tiers; track t.id) { <option [ngValue]="t.id">{{ t.name }} – {{ t.price }} MAD ({{ t.availableSeats }} restantes)</option> }
              </select>
            </label>
          }
          <label>Quantité <input type="number" name="quantity" min="1" max="10" [(ngModel)]="quantity"></label>
          <p class="total">Total : {{ total(e) }} MAD</p>
          @if (!e.availableSeats) { <p class="notice">Complet</p> }
          @else if (auth.user()) { <button class="primary" [disabled]="busy()">{{ busy() ? 'Réservation…' : 'Réserver' }}</button> }
          @else {
            <p>Connectez-vous pour réserver.</p>
            <button type="button" class="primary" (click)="auth.login()">Se connecter</button>
            <button type="button" (click)="auth.register()">Créer un compte</button>
          }
          @if (error()) { <p class="notice" role="alert">{{ error() }}</p> }
        </form>
      </div>
    } @else if (error()) { <p class="notice" role="alert">{{ error() }}</p> } @else { <p>Chargement…</p> }
  `,
})
export class Detail {
  private api = inject(Api);
  private router = inject(Router);
  auth = inject(Auth);
  event = signal<EventItem | null>(null);
  error = signal('');
  busy = signal(false);
  tierId: number | null = null;
  quantity = 1;
  private key = crypto.randomUUID();

  constructor() {
    const id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
    this.api.event(id).then(e => { this.tierId = e.tiers[0]?.id ?? null; this.event.set(e); })
      .catch(e => this.error.set(message(e)));
  }

  total(e: EventItem) {
    return (e.tiers.find(t => t.id === this.tierId)?.price ?? e.price) * this.quantity;
  }

  async book() {
    this.busy.set(true);
    this.error.set('');
    try {
      await this.api.profile();
      await this.api.book(this.event()!.id, this.quantity, this.tierId, this.key);
      await this.router.navigateByUrl('/reservations');
    } catch (e) {
      // Nouvelle clé seulement après un refus : un réessai réseau ne crée pas de doublon
      if ((e as { status?: number }).status === 409) this.key = crypto.randomUUID();
      this.error.set(message(e));
    } finally { this.busy.set(false); }
  }
}
