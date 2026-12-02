# Prompts reutilizables para Codex

Anteponer este contexto a todos los prompts: «Lee AGENTS.md y ESTADO_ACTUAL_PROYECTO.md. Verifica rama y cambios existentes. Preserva archivos y trabajo ajeno. No modifiques main ni publiques, crees ramas, cambies AWS o borres recursos sin la autorización aplicable. Protege secretos y entrega evidencia comprobada».

1. **Continuación general.** Lee TAREAS_PENDIENTES.md y la evidencia más reciente. Continúa la tarea [ID], propón el cambio mínimo, valida sus criterios y registra el estado.
2. **Git y GitHub.** Audita estado, upstream, remoto redactado y divergencia. Distingue fallos de red, identidad y permisos. Presenta un plan sin alterar las ramas.
3. **Permisos Codex.** Reproduce únicamente la lectura o escritura autorizada. Identifica sandbox, ACL, ubicación o dependencia. Solicita la aprobación más acotada.
4. **Configuración local.** Valida versiones y puertos. Usa .env.example y recursos propios. Registra health checks y pasos de recuperación.
5. **Backend.** Ejecuta Maven Wrapper con H2 en memoria, Kafka embebido y RabbitMQ temporal exclusivo cuando corresponda. Reporta aprobaciones, fallos y omitidas.
6. **Frontend.** Ejecuta npm test, TypeScript y compilación con Node compatible. Verifica MSAL y configuración sin mostrar tokens.
7. **AWS.** Lee EVIDENCIAS_FASE8.md y DIAGNOSTICO_BLOQUEOS_FASE8.md. Verifica permisos, costos, alcance y rollback antes de cualquier cambio autorizado.
8. **HTTPS y CORS.** Verifica cadena, SAN, orígenes exactos y HTTPS hasta el origen. No uses JWT real antes de validar TLS. Prepara cambios y rollback para aprobación.
9. **Conflictos Git.** Identifica base y autores, propone conciliación por archivo, preserva ambos cambios y pausa antes de operaciones que puedan crear conflictos.
10. **Preparar commit.** Lista rutas exactas, verifica diff y secretos y propone mensaje. Espera autorización antes de tocar el índice o crear el commit.
11. **Publicación segura.** Verifica capacidades, rama, referencias, integridad y remediación de secretos. Publica únicamente la rama autorizada con push normal.
12. **Documentar avances.** Actualiza evidencia existente, distingue local y cloud, resultados históricos y nuevos, limitaciones, responsables por asignar y pendientes verificables.
