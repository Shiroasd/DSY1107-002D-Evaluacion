# Continuación del equipo

## Primer día

1. Acepta la invitación de GitHub y confirma permisos. Usa un directorio propio y local. En PowerShell:

   ```powershell
   git clone https://github.com/Shiroasd/DSY1107-002D-Evaluacion.git
   Set-Location DSY1107-002D-Evaluacion
   git switch develop
   git status --short --branch
   git fetch origin
   git merge --ff-only origin/develop
   ```

   Si hay cambios locales, revisa `git diff` y `git log --left-right --oneline HEAD...origin/develop` antes de integrar. Coordina un procedimiento si hay divergencia.

2. Lee [AGENTS.md](AGENTS.md), [estado actual](ESTADO_ACTUAL_PROYECTO.md), [tareas](TAREAS_PENDIENTES.md) y [configuración local](GUIA_CONFIGURACION_LOCAL.md).
3. Inicia Codex desde la raíz con `codex`. Verifica rama y contexto. Pide al agente leer las evidencias de la tarea y enumerar archivos a tocar antes de editar. Usa el inicio de sesión interactivo de tu cuenta. [Codex CLI](https://developers.openai.com/codex/cli) · [AGENTS.md](https://learn.chatgpt.com/docs/agent-configuration/agents-md)

## Ciclo de trabajo

- Asigna una tarea y un responsable en la reunión o tablero. Alinea aceptación, dependencias y archivos que podrían tocar dos personas. Para empezar, el equipo puede acordar `feature/aws`, `feature/security` y `feature/testing`. `develop` integra. Las ramas son una propuesta.
- Entrega diff acotado, nombre/ID de tarea, pruebas ejecutadas, evidencia sin secretos y bloqueos. Guarda en la guía de fase correspondiente la fecha, entorno y resultado. Sitúa resultados históricos como referencia.
- Prueba por impacto según la [guía local](GUIA_CONFIGURACION_LOCAL.md). Usa recursos de prueba propios, con nombres/puertos exclusivos. Pide revisión y publica según el flujo acordado en la [guía Git](GUIA_GIT_COLABORATIVO.md).
- Si hay conflicto, deriva remota, ACL o sandbox, detén la operación concreta, registra el error sin secretos y sigue con tareas independientes. Para AWS consulta [bloqueos](DIAGNOSTICO_BLOQUEOS_FASE8.md) y el [inventario público](INVENTARIO_RECURSOS_AWS.md). Retoma desde la última evidencia, con permisos efectivos y autorización de cada cambio activo.

## Aviso AMQP para cada integrante

Una revisión antigua de Compose publicó una contraseña de arranque. Revisa en privado tus archivos Compose, variables de entorno, usuarios y volúmenes RabbitMQ. Si una cuenta aún acepta una credencial expuesta, coordina su rotación con los consumidores. Si solo queda en una plantilla, sustituye esa configuración antes de inicializar o restaurar. Usa credenciales propias y conserva la cookie efectiva al reutilizar un volumen. Confirma al equipo el estado y los entornos comprobados sin compartir secretos. [Hallazgo y plan de recuperación](INVENTARIO_PUBLICACION.md)
