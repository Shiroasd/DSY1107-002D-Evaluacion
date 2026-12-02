# Tareas pendientes para el equipo

P0 bloquea seguridad, costo o despliegue. P1 sigue a los bloqueos principales. P2 corresponde a evidencias y entrega. **Responsable de todas las tareas: por asignar.** Los estados se basan en evidencia, sin rúbricas académicas oficiales disponibles en el repositorio.

| ID / tarea | Estado / prioridad | Dependencias y requisitos | Aceptación y evidencia esperada |
|---|---|---|---|
| F8-01 Presupuesto Academy | Bloqueada · P0 | Panel Learner Lab, saldo y tiempo, límite de USD 5 | Valores confirmados, cálculo y captura redactada |
| F8-02 Ampliar EBS | Autorizada condicionada · P0 | F8-01, respaldo externo, permiso efectivo vigente, mismo EBS | 40 GiB y XFS en línea, ID igual, Spring/RabbitMQ sanos |
| F8-03 IAM | Bloqueada · P0 | Instructor, poder detener/modificar/iniciar y cuota | Procedimiento autorizado o alternativa aprobada, resultado de permisos |
| F8-04 Ampliar EC2 | Bloqueada · P0 | F8-01/02/03, respaldo, capacidad | t3.large en la misma EC2, EIP/EBS preservados, SSH y health OK |
| F8-05 PostgreSQL RDS | Pendiente · P1 | F8-01/04, RDS privado, SG, subredes, CA y esquema | Conexión verify-full, tablas y persistencia, sin IP pública |
| F8-06 ZooKeeper cloud | Pendiente · P1 | F8-02/04, redes internas y volúmenes | Tres nodos, 1 líder/2 seguidores, recuperación de un nodo |
| F8-07 Kafka cloud | Pendiente · P1 | F8-06, tres brokers, disco y listeners internos | Tópicos RF3/minISR2, ISR, offsets, producción y consumo |
| F8-08 RabbitMQ cloud | Parcial · P1 | Nodos existentes recuperados. Acordar transición y aislamiento | Dos nodos privados, topología persistente, confirm/ACK/NACK/DLQ cloud |
| F8-09 Kafka UI cloud | Pendiente · P1 | F8-07, red privada o túnel | 200 por acceso seguro, brokers y grupos visibles |
| F8-10 Backend actualizado | Pendiente · P1 | F8-05/07/08, imágenes, esquema y secretos | Spring estable, roles y 401/403, conexión a tres dependencias |
| F8-11 Frontend actualizado | Pendiente · P1 | F8-10, build, rollback, F8-12/15 | Build desplegado, SPA operativa y prueba de autenticación real |
| F8-12 HTTPS | Pendiente · P0 | DNS y certificado SAN confiable, aprobación cambios | Cadena y SNI válidos de navegador a origen |
| F8-13 CORS | Pendiente · P0 | F8-12, orígenes y rutas exactos | Preflight autorizado, control negativo y cabeceras |
| F8-14 API Gateway CLOUD | Parcial · P0 | F8-10/12, integración segura aprobada y respaldo | Rutas conservadas y JWT protegido en todos los saltos |
| F8-15 Entra ID cloud | Bloqueada · P0 | F8-12, URI SPA registrada y usuario autorizado | Login/logout y rol ADMINISTRADOR reales desde HTTPS |
| F8-16 Integración | Pendiente · P1 | F8-05 a 15, datos demo | SKU exclusivo, cuatro movimientos y una alerta crítica, persistencia verificada |
| F8-17 Pruebas cloud | Pendiente · P1 | F8-16, recursos demo separados | Seguridad, resiliencia, estabilidad simultánea, rendimiento medido |
| F8-18 Evidencias | Parcial · P2 | F8-17 y revisión de redacción | Evidencias local/cloud, costo, IDs de demo y resultados reproducibles |
| F8-19 Presentación EP6 | Pendiente · P2 | F8-18, alcance académico aprobado | Guion, capturas redactadas y límites explícitos |

Si persiste el bloqueo AWS, conservar las dos EC2 y elegir entre demostración híbrida, capacidad adicional expresamente autorizada y laboratorio provisto por el instructor. [Diagnóstico](DIAGNOSTICO_BLOQUEOS_FASE8.md) · [Demo](GUIA_DEMO_AWS.md) · [Publicación](INVENTARIO_PUBLICACION.md)
