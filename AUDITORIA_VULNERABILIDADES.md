# Auditoría de vulnerabilidades de CloudStock Pro

## Decisión de publicación

La Fase 6.1 actualiza componentes compatibles y conserva las imágenes originales como referencia local. La autorización de publicación requiere evaluar el alcance de los hallazgos críticos, resolver los aplicables y repetir las verificaciones con versiones mantenidas.

## Cambios y compatibilidad

- Spring Boot 3.3.3 a 3.5.16 y Spring Cloud Azure 5.23.0 a 5.25.0. Release Java 17. El BOM gestiona la actualización conjunta de Spring, Hibernate, Jackson, Kafka y PostgreSQL JDBC. Boot 3.5.16 fue el último lanzamiento OSS de la rama. Microsoft documenta Cloud Azure 5.25.0 para Boot 3.1–3.5. [Spring Boot](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/) · [Microsoft](https://learn.microsoft.com/en-us/azure/developer/java/spring-framework/developer-guide-overview)
- Tomcat 10.1.28 a 10.1.62 y Netty 4.1.112.Final a 4.1.141.Final. Se actualizaron familias completas mediante propiedades del BOM, dentro de la misma línea. [Tomcat](https://tomcat.apache.org/security-10) · [Netty](https://netty.io/news/)
- Backend Temurin 21 JRE de Ubuntu Jammy a Noble. Conserva Bash para la sonda, CA del sistema, usuario sin root y Java como proceso principal. Frontend Nginx 1.28 Alpine a 1.30.8 con Alpine 3.24 slim, fijado por digest y con los mismos proxy, sonda y caché. [NGINX](https://nginx.org/en/security_advisories.html)
- Se regeneró el lockfile con `npm audit fix --package-lock-only --ignore-scripts`, sin forzar cambios de rango. El árbol completo pasó de 71 a 60 hallazgos. Producción conserva 8. Angular 17.3, TypeScript 5.4 y Node 20 de compilación siguen como transición temporal. La ejecución usa Nginx y recursos estáticos. [Angular](https://angular.dev/reference/versions)

## Priorización y aplicabilidad

1. La exposición HTTP de Tomcat, Spring MVC, Spring Security y Nginx es prioritaria. Spring Security CVE-2026-22732 afecta la escritura diferida de headers. La rama 6.5 corrige desde 6.5.9. Tomcat CVE-2025-24813 tiene condiciones de escritura de servlet y persistencia de sesión que deben distinguirse de la presencia del JAR. CVE-2026-68525 requiere autenticación FORM según Apache Tomcat, distinta de la configuración JWT de CloudStock Pro. CVE-2026-123007 de Nginx requiere HTTP/2. La configuración actual escucha HTTP en el contenedor, y el parche evita depender de ese límite al configurar el ingreso. [Spring Security](https://spring.io/security/cve-2026-22732) · [Tomcat](https://tomcat.apache.org/security-10) · [NGINX](https://nginx.org/en/security_advisories.html)
2. Netty, Jackson, clientes Kafka y RabbitMQ y JDBC son librerías empaquetadas. La exposición depende de qué rutas, codecs, protocolos y partes de mensajes controla un actor. Mantener los brokers en redes privadas y verificar ACL, autenticación y TLS antes de incorporar tráfico externo. [Apache Kafka](https://kafka.apache.org/community/cve-list/) · [RabbitMQ](https://www.rabbitmq.com/security)
3. Los avisos de Angular Common requieren revisar cada ruta cliente. Los avisos XSRF dependen, entre otras condiciones, de una cookie XSRF y de que el atacante controle la URL de una solicitud de escritura. Los avisos de SSR requieren un servidor Angular activo. CloudStock Pro sirve la SPA con Nginx y autentica el API con tokens Bearer. La versión Angular permanece fuera de soporte. Revisar la migración 17→18→19→20→21, la compatibilidad de MSAL con cada paso y la configuración standalone, RxJS, TypeScript y Node. [Avisos de Angular](https://github.com/angular/angular/security/advisories) · [Ciclo de soporte](https://angular.dev/reference/releases)
4. Kafka, ZooKeeper, RabbitMQ y Kafka UI principales quedan sujetos a sus propios calendarios, parches y superficie administrativa. RabbitMQ 3.13 terminó su soporte comunitario. Antes de publicar, actualizar en una prueba aislada con respaldo, restringir administración a una red privada y mantener las versiones de broker compatibles con los clientes. PostgreSQL debe seguir en una revisión de seguridad actual de la rama 16 y con TLS verificado si es remoto. [Soporte RabbitMQ](https://www.rabbitmq.com/commercial-features) · [Versiones PostgreSQL](https://www.postgresql.org/support/versioning/)

## Reversión y siguiente control

Para reproducir la fase anterior en aislamiento, elegir `BACKEND_IMAGE=cloudstock-backend:phase6` y `FRONTEND_IMAGE=cloudstock-frontend:phase6`. Conservar volúmenes y redes principales fuera del proyecto de ensayo. Para revertir código, aplicar únicamente las diferencias de este inventario a `pom.xml`, los dos Dockerfiles y `package-lock.json` a partir de una copia de trabajo verificada. Mantener las dos parejas de imágenes para comparación. Antes de Fase 7, evaluar Spring Boot con soporte activo y Angular soportado en cambios separados. Dimensionar un host dedicado, ejecutar el Compose de 12 servicios con un proyecto nuevo y comprobar login real, flujo completo y dependencias privadas.

## Hallazgos residuales de las candidatas finales

| Hallazgo | Versión efectiva | Referencia de corrección | Aplicabilidad y tratamiento |
|---|---|---|---|
| CVE-2026-47884 | Spring MVC 6.2.19 | 6.2.20 comercial o 7.0.9 OSS | Trivy crítico, proveedor moderado. Requiere XsltView y resolución de vista con ruta comodín. La revisión estática halló controladores REST y ninguna configuración XsltView. Confirmar restricciones del despliegue y migrar a versión de soporte activo. |
| CVE-2026-47890 | Spring MVC 6.2.19 | 6.2.20 comercial o 7.0.9 OSS | Trivy crítico, proveedor bajo. Requiere SSE con fragmentos de vistas y datos controlados por un tercero. La interfaz usa polling y la revisión estática no encontró renderizado SSE. |
| CVE-2026-106451 | lz4-java 1.10.1 | 1.11.4 según Trivy | Riesgo de archivos temporales en la librería de compresión. Revisar la carga nativa y aislamiento del directorio temporal antes de probar un parche. |
| CVE-2026-63337 | amqp-client 5.25.0 | 5.33.0 según Trivy | Carga de clases vía JSON-RPC según el catálogo. Verificar si la aplicación invoca esa API. |
| CVE-2026-69219, CVE-2026-69220 y CVE-2026-75516 | amqp-client 5.25.0 | 5.33.1, 5.33.1 y 5.34.0 según Trivy | Evaluar exposición a mensajes de un broker controlado por un tercero. Mantener AMQP privado y verificar compatibilidad cliente-broker antes de actualizar. |
| CVE-2026-66274 | proton-j 0.34.1 | 0.35.0 según Trivy | Anidamiento AMQP. Determinar alcance de la ruta transitiva Azure antes de excluir o actualizar. |
| CVE-2026-108106 y CVE-2026-93451 | snappy-java 1.1.10.5 | 1.1.10.9 según Trivy | Descompresión de datos no confiables. Validar codecs y límites con Kafka aislado. |

Los avisos de Spring son fuentes primarias. Las versiones de corrección de la tabla que proceden del catálogo requieren confirmación con el proveedor antes de actualizar. Los dos críticos siguen registrados, sin exclusiones. [CVE-2026-47884](https://spring.io/security/cve-2026-47884/) · [CVE-2026-47890](https://spring.io/security/cve-2026-47890/).

Los parches finales añadieron Jackson BOM 2.21.7 y pgJDBC 42.7.12. El frontend actualizó libssl3 y libcrypto3 de 3.5.9-r1 a 3.5.10-r0 para corregir el aviso alto CVE-2026-124709 según Trivy. Entre originales y candidatas dejan de aparecer 11 críticos y 60 altos del backend y 9 críticos y 89 altos del frontend por identidad de paquete y CVE. Se incorporan un crítico del backend (CVE-2026-47890) y un alto, además de hallazgos de otras severidades. Consultar el CSV para la identidad y el motivo de cada diferencia. La ausencia en una candidata puede deberse al reemplazo o eliminación del paquete. [Jackson](https://github.com/FasterXML/jackson/wiki/Jackson-Release-2.21.7) · [pgJDBC](https://jdbc.postgresql.org/security/).

**Publicación bloqueada.** Completar la validación de aplicabilidad, migrar Angular a una rama mantenida con aprobación previa y decidir el soporte de Spring antes de exponer la aplicación.
