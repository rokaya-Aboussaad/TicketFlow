import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, message } from './api';
import { Auth } from './auth';

const EMPTY = { title: '', description: '', venue: '', city: '', categoryId: null as number | null, startsAt: '', endsAt: '', capacity: 100, price: 100 };

@Component({
  imports: [FormsModule, DatePipe],
  template: `
    <h1>Espace de gestion</h1>
    @if (notice()) { <p class="panel" role="status">{{ notice() }}</p> }
    @if (error()) { <p class="notice" role="alert">{{ error() }}</p> }

    <form class="panel" (ngSubmit)="check()">
      <h2>Contrôler un billet</h2>
      <label>Code du billet <input name="code" [(ngModel)]="code" required></label>
      <button class="primary">Vérifier</button>
    </form>

    @if (auth.has('organisateur', 'admin')) {
      <form class="panel fields" (ngSubmit)="create()">
        <h2>Nouvel événement</h2>
        <label>Titre <input name="title" [(ngModel)]="form.title" required></label>
        <label>Description <input name="description" [(ngModel)]="form.description"></label>
        <label>Lieu <input name="venue" [(ngModel)]="form.venue" required></label>
        <label>Ville <input name="city" [(ngModel)]="form.city"></label>
        <label>Catégorie <select name="categoryId" [(ngModel)]="form.categoryId">
          <option [ngValue]="null">Aucune</option>
          @for (c of categories(); track c.id) { <option [ngValue]="c.id">{{ c.name }}</option> }
        </select></label>
        <label>Début <input type="datetime-local" name="startsAt" [(ngModel)]="form.startsAt" required></label>
        <label>Fin <input type="datetime-local" name="endsAt" [(ngModel)]="form.endsAt" required></label>
        <label>Capacité <input type="number" min="1" name="capacity" [(ngModel)]="form.capacity" required></label>
        <label>Prix (MAD) <input type="number" min="0" name="price" [(ngModel)]="form.price" required></label>
        <button class="primary">Créer le brouillon</button>
      </form>

      @if (auth.has('admin')) {
        <form class="panel" (ngSubmit)="addCategory()">
          <h2>Nouvelle catégorie</h2>
          <label>Nom <input name="category" [(ngModel)]="category" required></label>
          <button>Ajouter</button>
        </form>
      }

      <h2>Événements</h2>
      @for (e of events(); track e.id) {
        <article class="panel">
          <p class="row"><strong>{{ e.title }}</strong><span class="badge">{{ labels[e.status] ?? e.status }}</span></p>
          <p>{{ e.startsAt | date:'dd/MM/yyyy HH:mm' }} · {{ e.venue }} · {{ e.availableSeats }}/{{ e.capacity }} places</p>
          @for (t of e.tiers; track t.id) { <span class="badge">{{ t.name }} : {{ t.price }} MAD ({{ t.availableSeats }})</span> }
          <p>
            @if (e.status === 'DRAFT') {
              <button class="primary" (click)="run(api.action(e.id, 'publish'), 'Événement publié.')">Publier</button>
              <button (click)="tierFor = e.id">Ajouter un tarif</button>
            }
            @if (e.status === 'PUBLISHED') { <button (click)="run(api.action(e.id, 'close'), 'Vente fermée.')">Fermer</button> }
            @if (e.status === 'DRAFT' || e.status === 'CLOSED') { <button (click)="run(api.action(e.id, 'archive'), 'Événement archivé.')">Archiver</button> }
          </p>
          @if (tierFor === e.id && e.status === 'DRAFT') {
            <form class="search" (ngSubmit)="addTier(e.id)">
              <input name="tierName" [(ngModel)]="tier.name" placeholder="Nom (VIP)" aria-label="Nom du tarif" required>
              <input type="number" name="tierPrice" [(ngModel)]="tier.price" aria-label="Prix" min="0" required>
              <input type="number" name="tierQuota" [(ngModel)]="tier.quota" aria-label="Nombre de places" min="1" required>
              <button>Enregistrer</button>
            </form>
          }
        </article>
      }
    }
  `,
})
export class Manage {
  api = inject(Api);
  auth = inject(Auth);
  events = signal<Awaited<ReturnType<Api['managed']>>>([]);
  categories = signal<{ id: number; name: string }[]>([]);
  notice = signal('');
  error = signal('');
  labels: Record<string, string> = { DRAFT: 'Brouillon', PUBLISHED: 'Publié', CLOSED: 'Fermé', ARCHIVED: 'Archivé' };
  form = { ...EMPTY };
  tier = { name: '', price: 200, quota: 10 };
  tierFor = 0;
  category = '';
  code = '';

  constructor() { this.load(); }

  async load() {
    if (!this.auth.has('organisateur', 'admin')) return;
    try {
      this.categories.set(await this.api.categories());
      this.events.set(await this.api.managed());
    } catch (e) { this.error.set(message(e)); }
  }

  async run(action: Promise<unknown>, done: string) {
    this.notice.set('');
    this.error.set('');
    try { await action; this.notice.set(done); await this.load(); return true; }
    catch (e) { this.error.set(message(e)); return false; }
  }

  async create() {
    if (await this.run(this.api.createEvent(this.form), 'Brouillon créé : ajoutez des tarifs puis publiez.')) this.form = { ...EMPTY };
  }
  async addTier(id: number) {
    if (await this.run(this.api.addTier(id, this.tier), 'Tarif ajouté.')) this.tierFor = 0;
  }
  async addCategory() {
    if (await this.run(this.api.createCategory(this.category), 'Catégorie ajoutée.')) this.category = '';
  }
  async check() {
    this.notice.set('');
    this.error.set('');
    try {
      const t = await this.api.verify(this.code.trim());
      this.notice.set(`Billet ${t.status === 'VALID' ? 'valide' : t.status} (événement ${t.eventId}).`);
    } catch (e) {
      this.error.set((e as { status?: number }).status === 404 ? 'Billet inconnu.' : message(e));
    }
  }
}
