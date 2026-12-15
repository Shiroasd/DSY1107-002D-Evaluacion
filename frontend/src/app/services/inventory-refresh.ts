import { EMPTY, Observable, catchError, defer, distinctUntilChanged, exhaustMap, map, merge, of, scan, startWith, switchMap, timeout, timer } from 'rxjs';

export interface RefreshState<T> {
  data: T | null;
  updatedAt: Date | null;
  loading: boolean;
  error: number | null;
}

export function refreshInventory<T>(session: Observable<string | false>, manual: Observable<void>,
  request: () => Observable<T>, intervalMs: number): Observable<RefreshState<T>> {
  const initial = { data: null, updatedAt: null, loading: false, error: null };
  return session.pipe(distinctUntilChanged(), switchMap(active => {
    if (!active) return of({ ...initial, error: 401 });
    let paused = false;
    return merge(timer(0, intervalMs).pipe(map(() => false)), manual.pipe(map(() => true))).pipe(
      exhaustMap(manually => paused && !manually ? EMPTY : defer(request).pipe(
        timeout({ first: 12000 }),
        map(data => {
          paused = false;
          return { data, updatedAt: new Date(), error: null, loading: false };
        }),
        catchError(error => {
          const status: number = error?.status ?? 0;
          paused = status === 401 || status === 403;
          return of(paused ? { ...initial, error: status } : { error: status, loading: false });
        }),
        startWith({ loading: true })
      )),
      scan((state, update): RefreshState<T> => ({ ...state, ...update }), initial as RefreshState<T>),
      startWith({ ...initial, loading: true })
    );
  }));
}

export function streamingError(status: number): string {
  if (status === 401) return 'Tu sesión expiró. Vuelve a iniciar sesión para continuar.';
  if (status === 403) return 'Tu cuenta no tiene permiso para consultar esta información.';
  if (status === 404) return 'La consulta no está disponible. Verifica que Kafka esté habilitado en el backend.';
  return 'No se pudo actualizar la información. Intenta nuevamente.';
}
