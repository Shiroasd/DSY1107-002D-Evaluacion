# Git colaborativo

El propietario invita desde GitHub, en Settings → Collaborators o Manage access. Cada invitado acepta con su cuenta y comprueba acceso de escritura. Para organizaciones, revisar equipo, SSO y reglas. La integración es `develop`. El equipo propone PR hacia `develop`, con revisión, pruebas y aprobación. `main` permanece protegida para entregas aprobadas.

## Identidad, autenticación y sincronización

```powershell
git config user.name "Tu nombre"
git config user.email "Tu correo verificado o noreply"
gh auth login
gh auth status
gh auth setup-git
git status --short --branch
git fetch origin
git log --left-right --oneline HEAD...origin/develop
```

Con HTTPS, Git Credential Manager o GitHub CLI guardan la autenticación en el dispositivo. Un token personal, si hace falta, debe tener ámbito mínimo y guardarse en el gestor de credenciales. Para SSH usa `ssh-keygen -t ed25519`, incorpora a GitHub únicamente la clave pública, comprueba la huella de host y prueba `ssh -T git@github.com`. Las claves AWS y GitHub tienen propósitos distintos. Puedes clonar por HTTPS o por `git@github.com:Shiroasd/DSY1107-002D-Evaluacion.git`. [Autenticación GitHub](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/about-authentication-to-github)

Actualiza un árbol limpio con `git merge --ff-only origin/develop` desde `develop`. Si el equipo aprueba ramas individuales, parte de la referencia actualizada con `git switch -c feature/nombre-acordado`. Revisa `git diff --check`, añade rutas explícitas, revisa `git diff --cached`, crea un commit temático y publica solo la rama acordada sin forzar. Abre el PR hacia `develop` y adjunta las verificaciones. Para la entrega actual, espera autorización expresa para commit y push a `develop`.

## Diagnóstico seguro

| Error | Acción |
|---|---|
| Permission denied publickey | Verifica cuenta, llave pública registrada, agente SSH y URL. Conserva verificación del host. |
| 403 Forbidden | Comprueba cuenta activa, invitación, escritura, SSO y reglas de rama. |
| Repository not found | Confirma URL, propietario, visibilidad e invitación aceptada. |
| Authentication failed | Reautentica la cuenta correcta en GCM o gh. Revoca tokens expuestos. |
| Dubious ownership | Comprueba propietario y directorio real. Si confías en la copia, añade únicamente su ruta exacta a safe.directory o usa un clon propio. |
| Non-fast-forward | Ejecuta fetch y compara ambos historiales. Integra por fast-forward si procede o acuerda cómo preservar ambas series. |
| Merge conflict | Revisa git status y los dos cambios con su autor. Resuelve y prueba antes de marcar resuelto. Aborta únicamente el merge que iniciaste si no puedes continuar. |
| Index.lock | Busca procesos Git activos, sincronización o IDE. Si confirmas que la sesión terminó y el lock es huérfano, coordina retirar solo ese lock. |
| Protected branch | Usa el PR y satisface las revisiones y checks requeridos. |
| Sandbox permission denied | Comprueba raíz del workspace y permisos. Pide aprobación puntual para la operación bloqueada. |
| Permisos NTFS | Comprueba propietario y ACL con Get-Acl o icacls. Restringe solo el archivo necesario tras guardar su ACL. |
| AccessDenied AWS | Confirma STS, región, recurso y contexto. Consulta al instructor para políticas del laboratorio. Preserva los recursos. |

Antes de publicar, revisa [el inventario de publicación](INVENTARIO_PUBLICACION.md). El hallazgo AMQP permanece en el historial compartido. Cada responsable debe verificar en privado su Compose, variables, respaldos y cuentas RabbitMQ. Si el valor aún autentica, coordina la rotación con quienes consumen el broker. Retira los valores de arranque antiguos y configura secretos propios antes de reutilizar plantillas o restaurar respaldos. Confirma el resultado sin compartir contraseñas, cookies ni hashes. Conserva los cambios ajenos y las protecciones de Git, TLS y Codex.
