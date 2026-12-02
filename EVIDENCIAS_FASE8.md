# Informe de ejecución AWS · Fase 8

Los identificadores, direcciones y rutas operativas se muestran como ejemplos. Confirmar los valores reales mediante el inventario privado antes de ejecutar comandos.

2 de diciembre de 2026. **Fase 8 parcialmente completada; despliegue bloqueado en la prevalidación de 8.2.**

| Nº | Área | Estado y evidencia |
|---:|---|---|
| 1 | Resumen ejecutivo | Parcial. Línea base cloud y local verificada. Despliegue detenido antes de cambios. |
| 2 | AWS Academy | Verificado. CLI 2.35.4, us-east-1, STS voclabs. |
| 3 | Presupuesto | Bloqueado. Budgets sigue sin mostrar saldo ni temporizador del Learner Lab. Se solicitaron ambos valores. |
| 4 | Cuotas | Parcial. t3.large ofertada en us-east-1d y RDS reportó 0/40. Cuota efectiva vCPU sigue sin verificar por denegación previa. |
| 5 | Inventario inicial | Verificado. Ver INVENTARIO_RECURSOS_AWS.md. |
| 6 | Ampliación EC2 | Bloqueada por la denegación IAM documentada. No se detuvo ni cambió de tipo. |
| 7 | Comparación de tipos | Verificado en catálogo. t3.small 2 vCPU/2 GiB y t3.large 2 vCPU/8 GiB. Tipo efectivo t3.small. |
| 8 | Instance ID | Verificado. Backend-Inventario <INSTANCE_BACKEND>. |
| 9 | Elastic IP | Verificado. Backend 192.0.2.10 y frontend 192.0.2.20, ambas asociadas a las ENI correctas. |
| 10 | EBS | Verificado a nivel AWS. Ambos volúmenes raíz originales gp3 8 GiB. Integridad de datos dentro de las EC2 pendiente. |
| 11 | Security Groups | Verificado. IDs y asociaciones correctos. Reglas preexistentes de ingreso amplio identificadas. |
| 12 | Arquitectura implementada | Parcial. Spring anterior recuperado en loopback con RabbitMQ existente. CLOUD conserva un origen HTTP sin acceso a ese listener. |
| 13 | Fase 8.2 | Recuperación AMQP verificada. Ampliaciones EBS y EC2 pendientes. |
| 14 | Fase 8.3 | Pendiente. No había RDS. PostgreSQL 16 db.t4g.micro disponible en catálogo. |
| 15 | Fase 8.4 | Pendiente. Sin despliegue de mensajería. |
| 16 | Fase 8.5 | Pendiente para la candidata. Se recuperó el Spring anterior. |
| 17 | Fase 8.6 | Parcial. Compilaciones Angular nuevas exitosas. El sitio existente responde HTTP 200. TLS y Entra cloud pendientes. |
| 18 | Fase 8.7 | Parcial. Respaldo cifrado de CLOUD, JWT ausente/inválido 401 y CORS 204 sin ACAO verificados. TLS de origen pendiente. |
| 19 | Fase 8.8 | Pendiente en AWS. Regresión local y prueba aislada de persistencia DLQ completadas. |
| 20 | EC2 frontend | Verificado. Running t3.small. System, instance y EBS ok. |
| 21 | EC2 backend | Verificado. Running t3.small. System, instance y EBS ok. |
| 22 | PostgreSQL RDS | Pendiente. Cero instancias existentes. |
| 23 | ZooKeeper | Cloud pendiente. Tres contenedores principales locales operativos. |
| 24 | Kafka | Cloud pendiente. Clúster local y ambos tópicos verificados con RF3/minISR2. |
| 25 | RabbitMQ | Cloud pendiente. Dos nodos y nueve colas locales verificados. |
| 26 | Kafka UI | Cloud pendiente. HTTP 200 en loopback local. |
| 27 | Backend Spring | Spring 3.3.3 anterior verificado activo en loopback. Candidata 3.5.16 conservada localmente. |
| 28 | Frontend Angular | Parcial. Nginx preexistente HTTP 200. HTTPS por IP falló con SEC_E_UNTRUSTED_ROOT. SSM confirmó Nginx 1.30.4 nativo, raíz /usr/share/nginx/html y certificado con sujeto y emisor iguales para la IP. Versión de la SPA preexistente y login pendientes. |
| 29 | API Gateway | Parcial. POST productos devuelve 401 a JWT ausente/inválido. HTTP hacia origen y preflight sin ACAO persisten. |
| 30 | Entra ID | Parcial. Experiencia local acreditada en Fase 7. SSO cloud y URI registrada pendientes. |
| 31 | Pruebas funcionales | Cloud pendientes. No se enviaron JWT ni operaciones de escritura a CLOUD. |
| 32 | Pruebas de resiliencia | Cloud pendientes. DLQ persistente verificada localmente tras reiniciar un broker exclusivo. |
| 33 | Regresión automatizada | Verificada localmente. Maven 63/63 sin omisiones. Frontend 6/6, TypeScript y builds Angular exitosos. Compose valida TLS estricto. |
| 34 | Seguridad | Parcial. SSH, puertos administrativos y backend con reglas públicas preexistentes. Ninguna regla fue ampliada. |
| 35 | Rendimiento | Pendiente. Sin latencia cloud, mediciones de carga ni correlación HTTP a Angular. |
| 36 | Consumo de recursos | Parcial. EBS de backend de 8 GiB, 4,0 GiB libres. Se recuperó Spring anterior. Stack objetivo sin prueba simultánea cloud. |
| 37 | Costos actuales | Estimados USD 0,0518/h EC2 + IPv4 y USD 1,28/mes de EBS base. |
| 38 | Costos incrementales | USD 0 de despliegue ejecutado. Modelo de ensayo en COSTOS_AWS_FASE8.md. |
| 39 | Recursos reutilizados | Ambas EC2 y sus EIP, EBS y SG se conservaron. Se recuperó el servicio en Backend-Inventario y se reutilizaron el clúster RabbitMQ y sus colas heredadas. |
| 40 | Recursos modificados | Cuenta y permisos AMQP en el clúster existente, drop-in y archivo protegido de Spring. Sin cambios EC2, EBS, IAM, CLOUD, Nginx o Azure. |
| 41 | Recursos nuevos | Identidad AMQP dedicada y topología de aplicación declarada en el RabbitMQ existente. Sin nuevos recursos de infraestructura AWS. |
| 42 | Archivos creados | Respaldo cifrado de CLOUD fuera de Git y artefactos temporales de regresión. Ningún archivo nuevo en el repositorio por esta continuación. |
| 43 | Archivos modificados | Se actualizaron nueve documentos de Fase 8 y README. Código funcional y Compose conservados. |
| 44 | Evidencias | Metadatos AWS, verificaciones locales, resultados de pruebas y bloqueos documentados. |
| 45 | Preservación local | Nueve contenedores principales operativos, tres SHA-256 H2 coincidentes y clúster local 3DMAntgeSOKR0Khjhhgk3Q. |
| 46 | Preservación Git | develop a99f199, main b0dd6c1. Git diff --check exitoso. Los siete documentos nuevos se revisaron directamente por credenciales y espacios finales. Sin operaciones de publicación. |
| 47 | Matriz EP5 | Verificados localmente eventos, historial, analítica, alertas, grupos y administración. Cloud pendiente. Recuperación y publicación post-commit parciales. |
| 48 | Matriz EP6 | Local verificado en topología, flujo y DLQ aislada. Parciales despliegue, seguridad cloud, latencia, persistencia y microservicios. Pendientes TLS, RDS y ejecución integral. |
| 49 | Limitaciones | Backend modular, host único para Kafka/ZooKeeper/RabbitMQ, colas clásicas posibles, sin outbox, Entra y Academy restringidos. Rúbricas oficiales no localizadas en el workspace. |
| 50 | Bloqueos | IAM EC2, presupuesto y autorización de EBS, HTTPS, CORS y Entra desde cloud. AMQP anterior recuperado. |
| 51 | URLs verificadas | http://192.0.2.20/ HTTP 200; https://192.0.2.20/ error de confianza; https://api-id.execute-api.us-east-1.amazonaws.com/ HTTP 404 en raíz; http://127.0.0.1:8085/ HTTP 200 local. |
| 52 | Recuperación | GUIA_LIMPIEZA_AWS.md contiene acceso, túnel, orden de servicios y comandos RDS condicionados al despliegue. |
| 53 | Veredicto | Parcial. Spring anterior recuperado. Capacidad y despliegue integral siguen pendientes. |
| 54 | Requisitos previos a Fase 9 | Resolver bloqueos, completar 8.2–8.8 y cerrar la validación integral. Fases 9 y 10 sin iniciar. |

## Consultas y errores comprobados

- AWS CLI: sts get-caller-identity; ec2 describe-instances, describe-instance-status, describe-network-interfaces, describe-addresses, describe-volumes, describe-security-groups, describe-instance-credit-specifications y describe-instance-type-offerings; rds describe-db-instances, describe-account-attributes y describe-orderable-db-instance-options; apigatewayv2 get-api, get-routes, get-stages y get-integrations; ssm describe-instance-information; iam simulate-principal-policy; service-quotas get-service-quota; budgets describe-budgets.
- SSH: OpenSSH alcanzó ambos servidores con comprobación estricta del host. Rechazó las dos claves locales con 'UNPROTECTED PRIVATE KEY FILE' y 'bad permissions' debido a una ACL de lectura para un grupo adicional. El servidor terminó con 'Permission denied (publickey,gssapi-keyex,gssapi-with-mic)'. No se cambió ninguna clave ni ACL.
- Docker local: docker ps -a; consulta de /cluster/id, kafka-topics --describe y rabbitmqctl list_queues/cluster_status. SSM Run Command ejecutó dos inventarios de solo lectura sobre Front-Inventario y una consulta de metadatos Nginx/certificado. El primer inventario completó en AWS, pero la consola local falló al mostrar caracteres Unicode. Se repitió con salida ASCII. El inventario interno y el respaldo del backend quedaron pendientes.

## Regresión local nueva

Maven Wrapper offline con JDK 21: 63 contabilizadas, 0 fallos, 0 errores y 1 omitida condicionalmente en la pasada general. Angular con Node 20.19.5: 6/6, TypeScript sin emisión y builds de desarrollo (1,95 MB iniciales) y producción (603,54 kB) exitosos. Compose existente validado con variables ficticias y sin levantar servicios del proyecto local. Las 13 pruebas REST históricas no se repitieron en AWS. Se intentó ejecutar por separado la prueba omitida. RabbitMQ temporal salió antes de estar listo. El segundo intento confirmó exit 1, OOMKilled=false y BOOT FAILED en el componente auth. La causa de fondo quedó sin establecer y esa prueba no se ejecutó. El primer contenedor se retiró automáticamente y el segundo se retiró por ID y etiqueta verificados. Los nueve principales no intervinieron.

## Documentos

ARQUITECTURA_AWS_FASE8.md, DESPLIEGUE_AWS.md, EVIDENCIAS_FASE8.md, COSTOS_AWS_FASE8.md, GUIA_DEMO_AWS.md, INVENTARIO_RECURSOS_AWS.md y GUIA_LIMPIEZA_AWS.md.

## Seguimiento 8.2 · recuperación de acceso y diagnóstico

ACL de <clave-backend.pem> respaldada y restringida a su propietario. SSH estricto recuperado como ec2-user. Backend AWS sigue en t3.small y sus RabbitMQ se conservaron. Los logs del Spring preexistente muestran ACCESS_REFUSED de AMQP y reinicios. Se respaldaron JAR, configuración y definiciones RabbitMQ con SHA-256 verificados, sin detener servicios. Pvoclabs2 sigue denegando las tres acciones de ampliación en ambas EC2. CLOUD y el certificado preexistente se diagnosticaron sin cambios. Compose AWS y su validador se prepararon sin desplegar.

Regresión complementaria: InventarioMensajeriaAisladaTest ejecutada y aprobada, sin omisiones. Se corrigió EACCES de la cookie de Erlang únicamente en RabbitMQ local aislado. Ambos recursos de prueba quedaron retirados. [Diagnóstico de bloqueos](DIAGNOSTICO_BLOQUEOS_FASE8.md)

## Seguimiento 8.2 · recuperación preparada

Copia externa de configuraciones, JAR, definiciones RabbitMQ y metadatos verificada fuera de EBS mediante AES-256-GCM, clave Windows DPAPI y cotejo de SHA-256 origen/destino. Las definiciones no respaldan mensajes. Spring usa guest en localhost:5672 y vhost /, pero guest no existe en RabbitMQ. La corrección de identidad dedicada y configuración systemd, con rollback, queda pendiente de autorización antes de aplicarla.

EBS gp3 de 8 GiB, 3.000 IOPS, 125 MiB/s, sin cifrado, XFS y 4,1 GiB libres. ModifyVolume simulado como allowed para 40 GiB, sin efectuar cambios. Se recomienda provisionar 40 GiB solo tras autorización y presupuesto. Incremento estimado USD 2,56/mes. Continúa el bloqueo IAM para ampliar la EC2.

Suite Maven completa posterior: 63/63, 0 fallos, 0 errores y 0 omitidas con RabbitMQ aislado. BUILD SUCCESS. Recursos temporales retirados. [Diagnóstico y plan de recuperación](DIAGNOSTICO_BLOQUEOS_FASE8.md)

## Continuación integral · comprobaciones y regresión consolidadas

- Identidad AWS STS voclabs en us-east-1, ambas EC2 en running/t3.small, mismas ENI, EIP, EBS y SG. RDS 0 de 40 y t3.large ofertada en us-east-1d. La simulación ModifyVolume anterior respaldó 40 GiB. Las acciones EC2 denegadas no se reintentaron. Budgets devolvió null. Se solicitaron saldo y temporizador de Learner Lab.
- Respaldo externo del backend revalidado con AES-GCM y tres SHA-256 de origen. Segundo respaldo cifrado DPAPI de CLOUD con verificación de descifrado. No contiene mensajes RabbitMQ. Los detalles de recuperación están en DIAGNOSTICO_BLOQUEOS_FASE8.md.
- Por SSH, Spring anterior continúa sin listener 8080 en la muestra y con ACCESS_REFUSED, H2 en memoria, NRestarts=183. Los dos RabbitMQ respondieron. Cuenta dedicada, drop-in, bind loopback y reinicio exclusivo de Spring pendientes de autorización. El bind a loopback permite validación por túnel y mantiene pendiente la conexión segura de CLOUD.
- CLOUD POST /api/v1/products devolvió 401 sin JWT y con JWT inválido. OPTIONS devolvió 204 sin Access-Control-Allow-Origin para https://192.0.2.20 y un origen de control. Frontend anterior HTTP 200. TLS de IP rechazado por certificado autofirmado. No se enviaron JWT reales. Pendientes JWT expirado, roles reales, éxito autenticado y pruebas cloud de negocio.
- Maven JDK 21, suite completa offline: 63 ejecutadas y aprobadas, 0 fallos, 0 errores y 0 omitidas. Log temporal cloudstock-test-f8c-9db9f788-maven.log. RabbitMQ exclusivo quedó operativo en 13,6 s con cookie 0400 de rabbitmq. Frontend 6/6 con Node 20.19.5, TypeScript sin emisión y builds desarrollo/producción aprobados. Build de producción 603,54 kB iniciales. Validador Compose positivo con verify-full y negativo con sslmode=require. Resultados locales, separados de las 13 pruebas REST históricas.
- DLQ local independiente: mensaje durable en cola durable tras publisher confirm y NACK sin reencolar. Una entrega antes y una después de reiniciar solo el broker exclusivo con su volumen original. Se verificaron ID, cuerpo, delivery_mode=2, x-death rejected y ACK, tras el cual la cola quedó vacía. Ambos contenedores de prueba y sus respectivos volúmenes se retiraron. Esta evidencia no reproduce el apagado anterior de Docker ni sustituye la prueba cloud.
- Sin recursos AWS creados o modificados, sin cargos incrementales de aprovisionamiento. Sigue pendiente IAM/budget para capacidad, autorización específica para EBS y AMQP, y autorización de cambios activos Nginx/CLOUD. Sin RDS, stack Kafka cloud ni autenticación real cloud. Fases 9 y 10 sin iniciar.

Empaquetado de la candidata backend local con JDK 21 y release Java 17: BUILD SUCCESS sin repetir tests. El intento offline no tenía todas las dependencias de repackage. El intento posterior las resolvió y generó inventory-backend-1.0.0.jar con SHA-256 2CC54A571AE520BE98359163A78BD5FC384FD626A198FFAC5E637B273BFA7341. La candidata quedó local. Verificación final: git diff --check exitoso, tabla 54/54, tres hashes H2 originales, nueve contenedores principales y Kafka UI local HTTP 200. Inventario Docker externo con los mismos IDs y sin recursos temporales de esta ejecución.

## Recuperación AMQP autorizada · 2 de diciembre de 2026

| Comprobación | Evidencia |
|---|---|
| Respaldo | Confirmados los SHA-256 dentro de la EC2 y el descifrado del respaldo externo. Evidencia anterior de unidad y colas en /root/cloudstock-backups/<directorio-evidencia>. |
| Antes de intervenir | NRestarts=204 al iniciar el primer intento. ACCESS_REFUSED con guest inexistente. H2 inventorydb en memoria. En 20 minutos de journal se observaron arranques transitorios de Tomcat, cero arranques completos de Spring y cero señales de mutaciones API. Sin sesión establecida en 8080 en la muestra. No se detectó información de negocio recuperable anterior al cambio. |
| Cuenta | cloudstock-legacy-app sin tags administrativos. Permisos configure, write y read acotados a los nombres de colas y exchanges observados en el JAR y la topología existente, en vhost /. Autenticación y apertura de canal probadas antes del reinicio. |
| Ajuste y rollback | El primer intento autenticó, pero falló por el nombre heredado audit-log. Se retiró el drop-in, se restauró la unidad previa y se revocaron los permisos nuevos. Un intento intermedio de importar por stdin fue rechazado por la CLI antes del reinicio. Se reutilizó la misma cuenta con una credencial nueva y se mapearon las tres colas heredadas a inventory.audit-log.queue, inventory.stock-alert.queue e inventory.dead-letter.queue. |
| Arranque final | Se reinició únicamente inventory-backend.service. NRestarts=4 justo antes del intento final, tras el reinicio anterior de rollback. Después, el contador quedó en 0, MainPID=65433 y ActiveState=active durante al menos 80 s, sin ACCESS_REFUSED en la invocación válida. Escucha exclusiva en loopback 8080. |
| HTTP | Productos, categorías y administración RabbitMQ devolvieron 401 sin JWT por SSH. healthz y actuator/health devolvieron 401. La salud se acreditó por arranque completo, proceso estable y consumo AMQP. No se demostró un endpoint de salud HTTP 200. |
| RabbitMQ | Dos nodos operativos y sin alarmas, conexión de la cuenta dedicada en / y seis consumidores en las colas heredadas y de aplicación. No se reinició RabbitMQ ni se eliminaron mensajes, colas o usuarios. |
| H2 | La instancia válida abrió una H2 en memoria al arrancar. Las pruebas fueron de solo lectura sin JWT. No se verificó un flujo autenticado de negocio ni persistencia cloud. Los tres SHA-256 H2 locales coincidieron. |

EBS original <VOLUME_BACKEND>, gp3 8 GiB, 3.000 IOPS, 125 MiB/s y sin cifrar. XFS en /dev/nvme0n1p1 y 4,0 GiB libres. ModifyVolume para 40 GiB devolvió allowed bajo Pvoclabs1, sin cambio real. El incremento estimado es USD 2,56/mes y la capacidad no puede reducirse directamente después. Se solicitó aprobación definitiva y valores de saldo/tiempo de Academy. Budgets devolvió null. Ninguna ampliación ejecutada y ningún costo incremental de aprovisionamiento AWS.

Ambas EC2 siguen en t3.small con las EIP, EBS y SG originales. La denegación documentada de detener, cambiar tipo e iniciar sigue condicionando la ampliación. CLOUD y su integración <INTEGRACION_ORIGEN> permanecen en HTTP al origen anterior. El Spring recuperado solo se verifica por túnel o SSH. TLS confiable, CORS, Entra cloud y pruebas con JWT real siguen pendientes. 8.2 completó la recuperación AMQP del servicio anterior. 8.3–8.8 siguen pendientes para la solución cloud integral, con las prevalidaciones documentadas. Fase 8 parcial, Fases 9 y 10 sin iniciar. develop a99f199, main b0dd6c1, nueve contenedores Docker locales preservados.

## Ampliación EBS autorizada · prevalidación y estabilidad

2 de diciembre de 2026. AWS STS confirmó voclabs. La simulación ModifyVolume devolvió allowed y la solicitud con --dry-run para 40 GiB devolvió DryRunOperation. El volumen backend <VOLUME_BACKEND> estaba adjunto a <INSTANCE_BACKEND> e in-use, gp3 de 8 GiB, 3.000 IOPS, 125 MiB/s y sin cifrar. Se confirmó por SSH el NVMe por serial, la partición raíz y XFS. El disco registró 4,0 GiB usados y 4,0 GiB libres. Coincidieron el hash del JAR y los hashes del respaldo remoto y del respaldo local cifrado.

Budgets respondió null y sigue pendiente obtener saldo y tiempo del panel de Learner Lab. Se respetó esa condición. El mismo VolumeId sigue en 8 GiB, la partición y XFS se conservaron y el costo incremental de aprovisionamiento es USD 0. El estimado para 40 GiB es USD 2,56/mes adicionales. Ninguna operación de redimensionamiento, particionado o reinicio EC2 se ejecutó.

Observación adicional de 60 s, 20:25:04–20:26:04 UTC: Spring conservó PID 65433 y NRestarts=0. Productos devolvió 401 en siete muestras. Categorías y administración RabbitMQ también devolvieron 401 en la verificación inicial. Spring escucha solo en loopback. Ambos nodos RabbitMQ respondieron, sin alarmas, con conexión AMQP activa en / y seis consumidores. Cero errores seleccionados en la ventana. Última muestra: 899 MiB de RAM disponibles, swap sin uso y 99 %/98 % de CPU ociosa en dos intervalos de un segundo. Estas mediciones son de reposo.

Las dos EC2 se conservaron running en t3.small, con sus Elastic IP, EBS y Security Groups originales. Los tres SHA-256 de H2 y los nueve contenedores principales locales coinciden con la línea base. develop quedó en a99f199 y main en b0dd6c1. Sin cambios de IAM, Azure, Gateway o Nginx. El plan para TLS, CORS y loopback quedó preparado. La recuperación del Spring anterior sigue verificada. EBS, ampliación EC2, RDS y despliegue integral siguen pendientes. Fase 8 parcial. Fases 9 y 10 sin iniciar.
