import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { Subject, forkJoin, map } from 'rxjs';
import { InventoryActivity, InventoryAnalytics, InventoryService } from '../../services/inventory.service';
import { AuthService } from '../../services/auth.service';
import { refreshInventory, streamingError } from '../../services/inventory-refresh';

@Component({
  selector: 'app-inventory-analytics',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './inventory-analytics.component.html',
  styleUrls: ['../inventory/inventory.component.css', '../inventory-events/inventory-events.component.css']
})
export class InventoryAnalyticsComponent {
  private readonly inventory = inject(InventoryService);
  private readonly auth = inject(AuthService);
  private readonly refresh = new Subject<void>();

  summary?: InventoryAnalytics;
  topProducts: InventoryActivity[] = [];
  alertCount: number | null = null;
  loading = true;
  error: number | null = null;
  updatedAt: Date | null = null;
  readonly errorText = streamingError;

  constructor() {
    const session = this.auth.currentUser$.pipe(map(user => user?.username ?? false));
    refreshInventory(session, this.refresh, () => forkJoin({
      summary: this.inventory.getInventorySummary(),
      topProducts: this.inventory.getTopInventoryProducts(),
      alertCount: this.inventory.getCriticalAlerts(0, 1).pipe(map(alerts => alerts.page.totalElements))
    }), 15000).pipe(takeUntilDestroyed()).subscribe(state => {
      this.summary = state.data?.summary;
      this.topProducts = state.data?.topProducts ?? [];
      this.alertCount = state.data?.alertCount ?? null;
      this.loading = state.loading;
      this.error = state.error;
      this.updatedAt = state.updatedAt;
    });
  }

  refreshNow(): void {
    this.refresh.next();
  }

  trackProduct(_index: number, product: InventoryActivity): number {
    return product.productoId;
  }
}
