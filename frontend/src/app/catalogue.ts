import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, EventItem, message, Page } from './api';

@Component({
  imports: [FormsModule, RouterLink, DatePipe],
  template: `
    <section class="hero">
      <h1>Vivez vos prochains événements</h1>
      <p>Concerts, spectacles et festivals : découvrez, réservez et recevez vos billets en ligne.</p>
      <form class="search" (ngSubmit)="load(0)">
        <input name="q" [(ngModel)]="q" placeholder="Que cherchez-vous ?" aria-label="Recherche">
        <input name="city" [(ngModel)]="city" placeholder="Ville" aria-label="Ville">
        <button class="primary">Rechercher</button>
      </form>
    </section>
    <ol class="steps">
      <li><strong>1. Choisissez</strong> un événement, sans compte</li>
      <li><strong>2. Connectez-vous</strong> ou créez un compte pour réserver</li>
      <li><strong>3. Payez</strong> (simulation) et recevez vos billets</li>
    </ol>
    @if (categories().length) {
      <div class="chips" role="group" aria-label="Catégories">
        <button [class.on]="!categoryId" (click)="pick(null)">Tout</button>
        @for (c of categories(); track c.id) { <button [class.on]="categoryId === c.id" (click)="pick(c.id)">{{ c.name }}</button> }
      </div>
    }
    @if (error()) { <p class="notice" role="alert">{{ error() }} <button (click)="start()">Réessayer</button></p> }
    @if (data(); as d) {
      <h2>{{ d.totalElements }} événement(s)</h2>
      <div class="grid">
        @for (e of d.content; track e.id) {
          <a class="event" [routerLink]="['/events', e.id]">
            <div class="date"><b>{{ e.startsAt | date:'dd' }}</b>{{ e.startsAt | date:'MM/yyyy' }}</div>
            <div class="body">
              <span class="badge">{{ e.category?.name ?? 'Événement' }}</span>
              <h3>{{ e.title }}</h3>
              <p>{{ e.venue }} {{ e.city }}</p>
              <p class="row"><strong>dès {{ lowest(e) }} MAD</strong><span>{{ e.availableSeats ? e.availableSeats + ' places' : 'Complet' }}</span></p>
            </div>
          </a>
        } @empty { <p>Aucun événement pour cette recherche.</p> }
      </div>
      @if (d.totalPages > 1) {
        <p class="row"><button [disabled]="d.page === 0" (click)="load(d.page - 1)">← Précédent</button>
        <button [disabled]="d.page + 1 >= d.totalPages" (click)="load(d.page + 1)">Suivant →</button></p>
      }
    } @else if (!error()) { <p>Chargement…</p> }
  `,
})
export class Catalogue {
  private api = inject(Api);
  q = '';
  city = '';
  data = signal<Page | null>(null);
  error = signal('');
  categories = signal<{ id: number; name: string }[]>([]);
  categoryId: number | null = null;
  constructor() { this.start(); }
  start() {
    this.api.categories().then(c => this.categories.set(c)).catch(() => {});
    this.load(0);
  }
  pick(id: number | null) { this.categoryId = id; this.load(0); }
  lowest(e: EventItem) { return e.tiers.length ? Math.min(...e.tiers.map(t => t.price)) : e.price; }
  async load(page: number) {
    this.error.set('');
    try { this.data.set(await this.api.events(this.q, this.city, this.categoryId, page)); }
    catch (e) { this.error.set(message(e)); }
  }
}
