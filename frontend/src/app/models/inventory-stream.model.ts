export interface InventoryPage<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}

export type MovementKind = 'CREACION' | 'ENTRADA' | 'SALIDA' | 'AJUSTE';

interface InventoryEvent {
  eventId: string;
  productoId: number;
  sku: string | null;
  nombre: string;
  fecha: string;
}

export interface InventoryMovement extends InventoryEvent {
  tipo: MovementKind;
  stockAnterior: number;
  stockNuevo: number;
  diferencia: number;
  usuario: string | null;
}

export interface InventoryAlert extends InventoryEvent {
  stockActual: number;
  umbral: number;
  usuarioResponsable: string | null;
}

export function filterEvents<T extends InventoryMovement | InventoryAlert>(rows: T[],
  filters: { search: string; kind: string; from: string; until: string }): T[] {
  const search = filters.search.trim().toLocaleLowerCase('es-CL');
  const from = filters.from ? new Date(filters.from + 'T00:00:00').getTime() : -Infinity;
  const end = filters.until ? new Date(filters.until + 'T00:00:00') : null;
  const until = end ? end.setDate(end.getDate() + 1) : Infinity;
  return rows.filter(row => {
    const timestamp = Date.parse(row.fecha);
    return (!filters.kind || ('tipo' in row && row.tipo === filters.kind))
      && (!search || [row.nombre, row.sku ?? '', String(row.productoId)]
        .some(value => value.toLocaleLowerCase('es-CL').includes(search)))
      && timestamp >= from && timestamp < until;
  });
}
