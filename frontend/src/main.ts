import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { Component, inject, provideAppInitializer } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter, RouterLink, RouterOutlet } from '@angular/router';
import { bearer } from './app/api';
import { Auth } from './app/auth';
import { Catalogue } from './app/catalogue';
import { Detail } from './app/detail';
import { Reservations } from './app/reservations';
import { Manage } from './app/manage';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  template: `
    <header>
      <a class="brand" routerLink="/">🎫 TicketFlow</a>
      <nav>
        <a routerLink="/">Événements</a>
        <a routerLink="/reservations">Mes réservations</a>
        @if (auth.has('organisateur', 'support', 'admin')) { <a routerLink="/gestion">Gestion</a> }
        @if (auth.user(); as name) { <span>Bonjour {{ name }}</span> <button (click)="auth.logout()">Déconnexion</button> }
        @else { <button (click)="auth.login()">Connexion</button> <button class="primary" (click)="auth.register()">Créer un compte</button> }
      </nav>
    </header>
    @if (auth.down()) { <p class="notice banner" role="alert">La connexion est momentanément indisponible. Vérifiez que Keycloak est démarré.</p> }
    <main><router-outlet /></main>
  `,
})
class App { auth = inject(Auth); }

bootstrapApplication(App, {
  providers: [
    provideHttpClient(withInterceptors([bearer])),
    provideRouter([
      { path: '', component: Catalogue },
      { path: 'events/:id', component: Detail },
      { path: 'reservations', component: Reservations },
      { path: 'gestion', component: Manage },
      { path: '**', redirectTo: '' },
    ]),
    provideAppInitializer(() => inject(Auth).init()),
  ],
}).catch(console.error);
