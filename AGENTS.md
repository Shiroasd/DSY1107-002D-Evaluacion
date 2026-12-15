# CloudStock Pro — instrucciones del repositorio

## Proyecto y arquitectura

DSY1107-002D-Evaluacion. Spring Boot (release Java 17, build de referencia JDK 21), Angular 17 y Node 20, JWT de Microsoft Entra ID, Kafka, ZooKeeper, RabbitMQ, H2 de desarrollo y PostgreSQL para despliegue. Backend modular en un proceso. Consulta [el estado actual](ESTADO_ACTUAL_PROYECTO.md) antes de cambiar supuestos. Fases 0–7 completadas, Fase 8 parcial y Fases 9–10 sin iniciar.

| Ruta | Responsabilidad |
|---|---|
| `backend/src/main` | API, seguridad, dominio, servicios, consumidores y configuración |
| `backend/src/test` | Regresión, JWT/roles, Kafka embebido y AMQP aislado |
| `frontend/src`, `frontend/tests` | SPA, MSAL, polling y pruebas |
| `docker/` | Compose local, configuración AWS, validación y perfiles |

## Flujo de trabajo

- Empieza con `git status --short --branch`, `git branch -vv` y `git diff --stat`. Lee las evidencias existentes y los archivos que toca tu tarea. Conserva los cambios de otros integrantes. Si detectas cambios incompatibles, presenta un plan de integración antes de actuar.
- Integra en `develop`. Protege `main`. Acuerda con el equipo las ramas de trabajo y los PR. Nunca hagas force push. Los commits, publicación y cambios destructivos requieren la autorización correspondiente.
- Sigue los patrones existentes. Conserva contratos REST, validación JWT, roles, aislamiento de pruebas, manejo de errores y persistencia. Acota el cambio a la tarea. Documenta comprobaciones y limitaciones.
- Para errores Git distingue acceso, estado del índice, avance remoto y archivos en conflicto. Para errores Codex comprueba CLI/cuenta, directorio, archivos AGENTS aplicables, permisos del sandbox y ACL. Usa aprobaciones puntuales. [Guía Git colaborativa](GUIA_GIT_COLABORATIVO.md)

## Configuración, pruebas y seguridad

- Usa [la guía local](GUIA_CONFIGURACION_LOCAL.md), `.env.example` y valores propios ignorados por Git. Mantén secretos, tokens, claves, backups, datos y registros sensibles fuera de commits. Los IDs públicos Entra identifican aplicaciones. La API debe seguir verificando firma, issuer, audience, expiración y permisos.
- Cambios backend: Maven Wrapper, con Kafka embebido, H2 en memoria y RabbitMQ temporal si se exige la suite completa. Cambios frontend: npm test, TypeScript y build. Cambios Compose: `config --quiet` con valores ficticios. Antes de entregar ejecuta `git diff --check`. Separa resultados nuevos de históricos.
- Conserva los nueve contenedores de referencia y los H2 de otros integrantes. Prueba fallos solo en recursos propios. Kafka de negocio usa tres particiones, RF3, minISR2 y siete días.
- AWS Academy: revisa [evidencias](EVIDENCIAS_FASE8.md) y [bloqueos](DIAGNOSTICO_BLOQUEOS_FASE8.md). Mantén ambas EC2, EIP y EBS. La ampliación EBS está autorizada de forma condicionada a presupuesto y tiempo. EC2 permanece bloqueada por IAM. No evadas restricciones ni cambies Azure. Solicita autorización para operaciones AWS, cambios de seguridad activos o acciones destructivas según el alcance vigente.

Continúa con [las tareas pendientes](TAREAS_PENDIENTES.md), [la guía de equipo](GUIA_CONTINUACION_EQUIPO.md) y [los prompts reutilizables](PROMPTS_CODEX_EQUIPO.md).
