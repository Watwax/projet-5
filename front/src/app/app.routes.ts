import { Routes } from '@angular/router';

import { authGuard, guestGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/home/pages/home.component').then((m) => m.HomeComponent),
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/pages/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'login',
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
        loadComponent: () => import('./features/feed/pages/feed/feed.component').then((m) => m.FeedComponent),
      },
      {
        path: 'topics',
        loadComponent: () =>
          import('./features/topics/pages/topic-list/topic-list.component').then((m) => m.TopicListComponent),
      },
      {
        path: 'posts/new',
        loadComponent: () =>
          import('./features/posts/pages/post-create/post-create.component').then((m) => m.PostCreateComponent),
      },
      {
        path: 'posts/:id',
        loadComponent: () =>
          import('./features/posts/pages/post-detail/post-detail.component').then((m) => m.PostDetailComponent),
      },
      {
        path: 'me',
        loadComponent: () =>
          import('./features/profile/pages/profile/profile.component').then((m) => m.ProfileComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
