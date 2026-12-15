import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BehaviorSubject, Subject, distinctUntilChanged, map, switchMap, tap } from 'rxjs';
import { InventoryAlert, InventoryMovement, InventoryPage, MovementKind, filterEvents } from '../../models/inventory-stream.model';
import { AuthService } from '../../services/auth.service';
import { InventoryService } from '../../services/inventory.service';
import { RefreshState, refreshInventory, streamingError } from '../../services/inventory-refresh';
import { environment } from '../../../environments/environment';

type EventPage = InventoryPage<InventoryMovement | InventoryAlert>;

@Component({
  selector: 'app-inventory-events',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './inventory-events.component.html',
  styleUrls: ['../inventory/inventory.component.css', './inventory-events.component.css']
})
export class InventoryEventsComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly inventory = inject(InventoryService);
  private readonly auth = inject(AuthService);
  private readonly refresh = new Subject<void>();
  private readonly pageRequest = new BehaviorSubject({ page: 0, order: 'desc' as 'asc' | 'desc' });
  readonly alerts = this.route.snapshot.data['alerts'] === true;
  readonly label: Record<MovementKind, string> = {
    CREACION: 'Creación', ENTRADA: 'Entrada', SALIDA: 'Salida', AJUSTE: 'Ajuste'
  };
  readonly errorText = streamingError;
  readonly filters = { search: '', kind: '', from: '', until: '' };
  readonly size = 20;
  alertOrder: 'asc' | 'desc' = 'desc';
  linkedEventId: string | null = null;
  productId?: number;
  state: RefreshState<EventPage> = { data: null, updatedAt: null, loading: true, error: null };

  constructor() {
    const session = this.auth.currentUser$.pipe(map(user => user?.username ?? false));
    this.route.queryParamMap.pipe(
      tap(params => { this.linkedEventId = this.alerts ? null : params.get('evento'); }),
      map(params => Number(params.get('productoId'))),
      distinctUntilChanged(),
      switchMap(id => {
        this.productId = !this.alerts && Number.isSafeInteger(id) && id > 0 ? id : undefined;
        this.changePage(0);
        return this.pageRequest.pipe(switchMap(({ page, order }) => refreshInventory<EventPage>(session, this.refresh,
          () => this.alerts ? this.inventory.getCriticalAlerts(page, this.size)
            : this.inventory.getMovements(page, this.size, order, this.productId), environment.inventoryRefreshMs)));
      }),
      takeUntilDestroyed()
    ).subscribe(state => {
      const page = state.data?.page;
      if (page && page.number > 0 && page.number >= page.totalPages) {
        this.changePage(Math.max(0, page.totalPages - 1));
        return;
      }
      this.state = state;
    });
  }

  get rows() {
    const rows = filterEvents(this.state.data?.content ?? [], this.filters);
    return this.alerts && this.alertOrder === 'asc' ? rows.reverse() : rows;
  }
  get order() { return this.pageRequest.value.order; }
  get kinds() {
    const kinds = new Set<MovementKind>(['CREACION', 'ENTRADA', 'SALIDA']);
    if (this.filters.kind === 'AJUSTE' || this.state.data?.content.some(row => this.movement(row)?.tipo === 'AJUSTE')) {
      kinds.add('AJUSTE');
    }
    return [...kinds];
  }
  movement(row: InventoryMovement | InventoryAlert) { return 'tipo' in row ? row : null; }
  alert(row: InventoryMovement | InventoryAlert) { return 'umbral' in row ? row : null; }
  trackEvent(_index: number, row: InventoryMovement | InventoryAlert) { return row.eventId; }
  changePage(page: number) { this.pageRequest.next({ page, order: this.order }); }
  changeOrder(order: 'asc' | 'desc') { this.pageRequest.next({ page: 0, order }); }
  refreshNow() { this.refresh.next(); }
}
