import { Routes } from '@angular/router';
import { MsalRedirectComponent } from '@azure/msal-angular';
import { authGuard } from './guards/auth.guard';
import { adminGuard } from './guards/admin.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./components/landing/landing.component').then(m => m.LandingComponent)
  },
  {
    // Ruta dedicada para procesar el callback de redirección de Microsoft Entra ID
    path: 'auth',
    component: MsalRedirectComponent
  },
  {
    path: 'inventory',
    loadComponent: () => import('./components/inventory/inventory.component').then(m => m.InventoryComponent),
    canActivate: [authGuard]
  },
  {
    path: 'categories',
    loadComponent: () => import('./components/categories/categories.component').then(m => m.CategoriesComponent),
    canActivate: [authGuard]
  },
  {
    path: 'analytics',
    loadComponent: () => import('./components/inventory-analytics/inventory-analytics.component')
      .then(m => m.InventoryAnalyticsComponent),
    canActivate: [authGuard, adminGuard]
  },
  {
    path: 'movements',
    loadComponent: () => import('./components/inventory-events/inventory-events.component').then(m => m.InventoryEventsComponent),
    canActivate: [authGuard, adminGuard]
  },
  {
    path: 'alerts',
    loadComponent: () => import('./components/inventory-events/inventory-events.component').then(m => m.InventoryEventsComponent),
    data: { alerts: true },
    canActivate: [authGuard, adminGuard]
  },
  {
    path: '**',
    redirectTo: ''
  }
];