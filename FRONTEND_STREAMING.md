# Frontend y streaming de inventario

CloudStock Pro reutiliza Angular 17, componentes standalone con carga diferida, MSAL, el interceptor JWT, `authGuard` e `InventoryService`. El componente `InventoryEventsComponent` comparte filtros, tabla y paginación entre historial y alertas. Analítica conserva sus métricas y su lista de productos con mayor actividad.

| Ruta Angular | Llamadas GET, relativas a `/api/v1` | Contenido |
|---|---|---|
| `/movements` | `/movimientos?page=0&size=20&orden=desc`, con `productoId` opcional | Historial paginado y ordenado por el servidor. `InventoryMovement` contiene UUID, producto, SKU opcional, tipo, stocks anterior y nuevo, diferencia, fecha y usuario opcional. |
| `/alerts` | `/alertas?page=0&size=20` | Eventos históricos con UUID, producto, SKU, stock registrado, umbral, fecha y responsable. El stock vigente se consulta en Inventario. |
| `/analytics` | `/analytics/inventory/summary`, `/analytics/inventory/top-products`, `/alertas?page=0&size=1` | Métricas acumuladas, actividad por producto, última fecha de procesamiento y total de alertas históricas de `page.totalElements`. |

Las respuestas paginadas de Spring usan `{ content, page }`, con índice inicial 0 y `page.totalPages`. La búsqueda por nombre, SKU o ID y los filtros por tipo y fechas se aplican a la página cargada. Las fechas usan días del navegador con ambos extremos inclusivos. Los movimientos se ordenan en el servidor. En alertas, la paginación siempre comienza por lo más reciente y el orden ascendente solo invierte la página visible. El acceso por producto filtra en el servidor. Desde una alerta se enlaza ese historial con su UUID para identificar la fila correlacionada al llegar a su página. La API carece de una consulta directa por UUID. Ajuste se muestra si aparece en los registros.

## Actualización y permisos

Kafka procesa eventos asíncronamente. Angular consulta la API REST y no recibe actualizaciones push. Historial y alertas consultan cada cinco segundos, ajustables en `inventoryRefreshMs` por entorno de build. Analítica conserva el período de 15 segundos. Las tres vistas ofrecen refresco manual. `exhaustMap` evita solicitudes superpuestas para la consulta activa. Un cambio de página, orden o cuenta reemplaza la consulta y cancela la anterior. Al salir de la vista se libera la suscripción. Los resultados anteriores se conservan ante fallos temporales y se muestra la última hora exitosa. Ante 401 o 403 se limpia la información y se pausa el polling automático hasta un reintento manual o una nueva sesión.

Las lecturas requieren sesión. Crear requiere rol Admin o `OT.Create`. Editar admite Admin, `OT.Create` o `OT.Update`. Eliminar admite Admin o `OT.Delete`. El frontend usa los claims de un access token para ajustar las acciones de productos y categorías. Spring Security sigue decidiendo la autorización. El interceptor conserva la restricción de origen y ruta y, si la API rechaza el token con 401, invalida el token en memoria y habilita la reautenticación. El 403 se presenta como falta de permiso, sin mostrar acciones adicionales.

## Validación

Desde `frontend`, con las dependencias del lockfile:

```powershell
npm.cmd test
.\node_modules\.bin\tsc.cmd --project tsconfig.app.json --noEmit
.\node_modules\.bin\ng.cmd build --configuration development --output-path dist/phase5-development
.\node_modules\.bin\ng.cmd build --configuration production --output-path dist/phase5-production
```

Las pruebas de Node cargan los módulos TypeScript reales de filtro, permisos y polling con el compilador instalado. RxJS usa un reloj virtual y respuestas controladas. Los builds comprueban rutas, imports y templates. La validación con una sesión real, datos reales y navegación visual queda para la Fase 7. [Guía de demostración](GUIA_DEMO_EP6.md)
