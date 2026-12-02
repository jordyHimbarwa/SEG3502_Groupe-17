import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';

export const routes: Routes = [
  { path: '', title: 'Randonnées — Club Cairn', loadComponent: () => import('./pages/home/home.page').then((m) => m.HomePage) },
  {
    path: 'randonnees/:hikeId',
    title: 'Randonnée — Club Cairn',
    loadComponent: () => import('./pages/hike-detail/hike-detail.page').then((m) => m.HikeDetailPage),
  },
  { path: 'connexion', title: 'Connexion — Club Cairn', loadComponent: () => import('./pages/login/login.page').then((m) => m.LoginPage) },
  {
    path: 'adhesion',
    title: 'Devenir membre — Club Cairn',
    loadComponent: () => import('./pages/register/register.page').then((m) => m.RegisterPage),
  },
  {
    path: 'mes-inscriptions',
    title: 'Mes inscriptions — Club Cairn',
    canActivate: [roleGuard('HIKER')],
    loadComponent: () => import('./pages/my-sign-ups/my-sign-ups.page').then((m) => m.MySignUpsPage),
  },
  {
    path: 'profil',
    title: 'Mon profil — Club Cairn',
    canActivate: [roleGuard('HIKER')],
    loadComponent: () => import('./pages/profile/profile.page').then((m) => m.ProfilePage),
  },
  {
    path: 'organisateur',
    title: 'Mes randonnées — Club Cairn',
    canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./pages/organizer/organizer.page').then((m) => m.OrganizerPage),
  },
  {
    path: 'organisateur/nouvelle',
    title: 'Créer une randonnée — Club Cairn',
    canActivate: [roleGuard('ORGANIZER')],
    loadComponent: () => import('./pages/create-hike/create-hike.page').then((m) => m.CreateHikePage),
  },
  {
    path: 'administration',
    title: 'Administration — Club Cairn',
    canActivate: [authGuard, roleGuard('ADMINISTRATOR')],
    loadComponent: () => import('./pages/admin/admin.page').then((m) => m.AdminPage),
  },
  { path: '**', redirectTo: '' },
];
