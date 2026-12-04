import { Routes } from '@angular/router';

import { authGuard, guestGuard } from './core/guards/auth.guard';

/**
 * Guest pages (home, login, register) are closed to logged-in users by guestGuard; the other pages
 * share MainLayoutComponent (header) and require a token (authGuard). Every page is lazy-loaded.
 */
export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'MDD',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/home/pages/home.component').then((m) => m.HomeComponent),
  },
  {
    path: 'register',
    title: 'Inscription – MDD',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/pages/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'login',
    title: 'Se connecter – MDD',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/pages/login/login.component').then((m) => m.LoginComponent),
  },
  // Logged-in pages share the header of MainLayoutComponent.
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./shared/components/main-layout/main-layout.component').then((m) => m.MainLayoutComponent),
    children: [
      {
        path: 'feed',
        title: 'Articles – MDD',
        loadComponent: () => import('./features/feed/pages/feed/feed.component').then((m) => m.FeedComponent),
      },
      {
        path: 'topics',
        title: 'Thèmes – MDD',
        loadComponent: () =>
          import('./features/topics/pages/topic-list/topic-list.component').then((m) => m.TopicListComponent),
      },
      {
        path: 'posts/new',
        title: 'Créer un article – MDD',
        loadComponent: () =>
          import('./features/posts/pages/post-create/post-create.component').then((m) => m.PostCreateComponent),
      },
      {
        path: 'posts/:id',
        title: 'Article – MDD',
        loadComponent: () =>
          import('./features/posts/pages/post-detail/post-detail.component').then((m) => m.PostDetailComponent),
      },
      {
        path: 'me',
        title: 'Profil – MDD',
        loadComponent: () =>
          import('./features/profile/pages/profile/profile.component').then((m) => m.ProfileComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
