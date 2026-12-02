# Evidencias de Fase 6.1

## Recuperación y regresión

Se recuperaron resultados de las ejecuciones que continuaron en segundo plano. El archivo Maven `%TEMP%/cloudstock-test-6be8e6f583f1-completa.log` corresponde al POM con Jackson 2.21.7 y pgJDBC 42.7.12. Maven Wrapper con JDK 21 compiló con release 17 y terminó con BUILD SUCCESS, 63 pruebas aprobadas, sin fallos, errores u omisiones. Se verificaron cuatro conexiones H2 en memoria, tres brokers embebidos en loopback y confirmaciones de publicación y tres ACK sobre RabbitMQ temporal. La seguridad JWT y las rutas administrativas se verificaron en pruebas automatizadas. La sesión real Entra ID queda pendiente.

Se recuperó la evidencia del frontend final. npm ci, seis pruebas, TypeScript y las dos compilaciones pasaron. Docker también ejecutó las seis pruebas en su etapa Node 20. Angular 17.3.12, CLI 17.3.17 y TypeScript 5.4.5 se conservaron. El único cambio posterior del Dockerfile frontend actualizó OpenSSL en la etapa de ejecución.

## Imágenes verificadas

| Etiqueta | ID local y digest de manifiesto (sha256) | Construcción UTC | Bytes | UID |
|---|---|---|---:|---|
| cloudstock-backend:phase6 | 416280567853b95a9312b31a696c84905900a4307693eec5843a3bdfff26f880 | 2026-12-02 00:37:23 | 188876683 | 10001 |
| cloudstock-backend:phase6.1 | 2b6e0f8c67c89243cdcc767708b55c67f01d5a20eafc5fdfd5496eede65facf7 | 2026-12-02 01:14:05 | 204390818 | 10001 |
| cloudstock-frontend:phase6 | 995aa75cea82bb06e734081b65b1143b4fb476c0cca2f2b370f606d58f09d546 | 2026-12-02 00:13:30 | 23259998 | 101 |
| cloudstock-frontend:phase6.1 | 33f00343c4baa936e9ec2c4c2465c3a9a0615a8109a4f2daf180f73ec7bcdaf9 | 2026-12-02 01:10:15 | 10955821 | 101 |

Arquitectura linux/amd64. Las candidatas pasaron sus sondas. Nginx sirvió las rutas SPA y JS/CSS con HTTP 200. El proxy propagó el HTTP 401 del backend. Actuator y H2 devolvieron HTTP 401 sin JWT. PostgreSQL 16 aislado aceptó seis filas sintéticas, hizo cumplir la unicidad del SKU y la clave foránea de categoría, y conservó las filas tras reiniciar. El perfil prod arrancó con inicialización explícita de esquema de prueba. El perfil aws arrancó con validate. La prueba de contenedores aisló Kafka. La suite Maven verificó Kafka embebido por separado. Compose pasó config con PostgreSQL incluido y externo. El host Docker disponía de 12 CPU, 7,61 GiB totales y alrededor de 3,5 GiB disponibles. Disco C disponible aproximado de 107 GiB. Se pospuso el arranque simultáneo de los 12 servicios.

## Escaneos

Trivy 0.74.0 usó la base versión 2 con UpdatedAt 2026-12-01T19:01:25.410722442Z para las cuatro imágenes y los escáneres vuln y secret. Los JSON conservan el digest de configuración OCI, distinto del digest de manifiesto de la tabla. Se verificó su correspondencia con las imágenes construidas. Cero coincidencias de secretos. Gitleaks 8.30.1 reportó cero coincidencias en el directorio y 31 commits del historial.

| Componente | Críticos | Altos | Moderados | Bajos | Desconocidos |
|---|---:|---:|---:|---:|---:|
| Backend JAR | 12 → 2 | 67 → 8 | 80 → 12 | 19 → 2 | 0 → 0 |
| Backend Ubuntu | 0 → 0 | 0 → 0 | 116 → 57 | 27 → 15 | 0 → 0 |
| Frontend Alpine | 9 → 0 | 89 → 0 | 125 → 1 | 104 → 0 | 5 → 3 |
| npm completo | 6 → 3 | 27 → 19 | 34 → 34 | 4 → 4 | 0 → 0 |
| npm producción | 0 → 0 | 4 → 4 | 4 → 4 | 0 → 0 | 0 → 0 |

Informes originales en `%TEMP%/cloudstock-phase61-reports-db81f0e9e27f4a45adac90d5b0a13b9d`. Informes finales backend en `%TEMP%/cloudstock-phase61-reports-b74e669dd18d40d0a8bc59e120739de2` y frontend en `%TEMP%/cloudstock-phase61-reports-1a7d24fe0f23402987b02b21367c0e22`. Comparación por imagen, tipo, paquete y CVE en `%TEMP%/cloudstock-phase61-comparacion.csv`. JSON npm en `%TEMP%/cloudstock-npm-phase61`.

## Preservación y decisión

develop a99f199 y main b0dd6c1. Los tres H2 conservaron sus hashes y los nueve contenedores conservaron sus identificadores. Kafka conservó el ID 3DMAntgeSOKR0Khjhhgk3Q, ambos IDs de tópico, tres particiones por tópico, RF 3, ISR completo, minISR 2 y rangos 4/4 y 1/1 para las particiones iniciales, 0/0 para las restantes. ZooKeeper mostró un líder y dos seguidores. RabbitMQ mantuvo dos nodos y nueve colas. Kafka UI devolvió HTTP 200. Se conservaron las cuatro imágenes. El cierre de implementación y pruebas locales deja bloqueada la publicación según [la auditoría](AUDITORIA_VULNERABILIDADES.md).

En la recuperación se inspeccionó `/app/app.jar` de la imagen final mediante un contenedor sin red. Se confirmaron las versiones efectivas, incluidos Jackson Core y Databind 2.21.7, pgJDBC 42.7.12, Tomcat 10.1.62 y Netty 4.1.141.Final. El JAR contiene cero archivos de datos H2. El árbol Maven final se guardó en `%TEMP%/cloudstock-phase61-maven-tree-final.txt`. El aviso alto nuevo corresponde a CVE-2026-106451 en lz4-java. Se comprobó la ausencia de contenedores, redes y volúmenes temporales de esta fase después de los procedimientos de limpieza por ID y etiqueta.
