# Evidencias de Fase 6

- Git. `develop` en `a99f199`, `main` en `b0dd6c1` y `git diff --check` sin errores de whitespace.
- Maven Wrapper 3.9.8 con JDK 21 y release 17. 63 pruebas aprobadas, sin fallos, errores u omisiones. Kafka embebido e H2 en memoria. RabbitMQ 3.13.7 temporal confirmó las rutas de stock modificado y crítico. Se añadieron dos pruebas de CORS y exposición de infraestructura.
- Angular. 6 pruebas aprobadas con npm test y también en el build Docker con Node 20. TypeScript y compilaciones desarrollo y producción aprobadas. Tamaño inicial aproximado de 1,95 MB en desarrollo y 603,54 kB en producción.
- Docker 29.5.2 y Compose 5.1.4. Imágenes locales linux/amd64 `cloudstock-backend:phase6` (188.876.683 bytes, UID 10001) y `cloudstock-frontend:phase6` (23.259.998 bytes, UID 101). En redes de prueba exclusivas, ambas sondas HTTP pasaron. Nginx sirvió las rutas SPA y archivos JS/CSS; el proxy entregó el 401 de Spring para una solicitud sin JWT. H2 y Actuator respondieron 401 sin JWT. El login real queda pendiente.
- PostgreSQL 16 temporal. Hibernate creó el esquema de la base desechable con `update` explícito. Las filas sintéticas en las seis tablas persistieron tras reiniciar PostgreSQL. Se probaron la unicidad de SKU y la clave foránea de categoría. El perfil `aws` arrancó con DDL `validate`. El ejercicio SQL y la regresión de mensajería son pruebas distintas.
- Compose. `config --quiet` aprobado con PostgreSQL externo y con los perfiles `database` y `admin`. La prueba de arranque usó backend, frontend, PostgreSQL y RabbitMQ aislados. La ejecución conjunta de los doce servicios queda pendiente por el margen de memoria del equipo.
- Infraestructura principal. Kafka retuvo el ID de clúster `3DMAntgeSOKR0Khjhhgk3Q`, los IDs de tópico, RF 3, ISR completo, minISR 2 y los offsets 4/4 y 1/1 en las particiones iniciales de movimientos y alertas. Las otras particiones conservaron 0/0. ZooKeeper mantuvo un líder y dos seguidores. Las nueve colas RabbitMQ conservaron sus contadores y Kafka UI devolvió HTTP 200. Los tres H2 persistentes conservaron sus hashes.
- Dependencias. `npm audit` informó 71 hallazgos en el árbol completo, seis críticos. Con `--omit=dev` informó ocho, cuatro altos y cuatro moderados. Revisar aplicabilidad y compatibilidad de actualización antes de publicar.
- Secretos. Gitleaks 8.30.1 redaccionado no detectó coincidencias en 31 commits ni en el escaneo de directorio. La revisión dirigida sí detectó defaults no vacíos históricos en `application-aws.yml` y el valor por defecto del cookie de Erlang del Compose local. Si alguno se utilizó fuera del laboratorio, programar rotación controlada. El Compose de despliegue exige un cookie externo.

### Comandos de verificación

```powershell
git diff --check
# Desde frontend
npm.cmd test
.\node_modules\.bin\tsc.cmd --project tsconfig.app.json --noEmit
npm.cmd run build
# Desde backend, con las variables de RabbitMQ aislado de RESILIENCIA_MENSAJERIA.md
.\mvnw.cmd test
```

Las imágenes se conservan para reproducir la validación local. Antes de publicar, revisar los avisos críticos de las imágenes base y los avisos de Angular, elegir versiones compatibles y repetir los escaneos. Una imagen que pasa su sonda y la regresión sigue sujeta a ese criterio de seguridad.

### Escaneo de las imágenes

Trivy 0.74.0 analizó los tar de las imágenes en espacio temporal aislado. Backend Ubuntu: 116 moderados y 27 bajos. Dependencias JAR: 12 críticos, 67 altos, 80 moderados y 19 bajos. Frontend Alpine: 9 críticos, 89 altos, 125 moderados, 104 bajos y 5 de severidad desconocida. Los escaneos de secretos de imagen reportaron cero coincidencias. Los resultados indican coincidencias entre versiones instaladas y avisos del catálogo. La explotabilidad en esta aplicación y la disponibilidad de correcciones compatibles requieren análisis. No se cambió el lockfile ni se aplicaron actualizaciones forzadas. El primer análisis expiró sobre el montaje Windows. La repetición en almacenamiento Linux completó ambos escaneos y eliminó el contenedor de análisis.


### Fase 6.1

Consulta [la auditoría de vulnerabilidades](AUDITORIA_VULNERABILIDADES.md) y [la evidencia de Fase 6.1](EVIDENCIAS_FASE6_1.md). Las etiquetas `phase6.1` son candidatas locales. La publicación sigue sujeta al control de seguridad.
