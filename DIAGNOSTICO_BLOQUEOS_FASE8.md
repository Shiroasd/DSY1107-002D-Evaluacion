# Diagnóstico de bloqueos · CloudStock Pro · Fase 8.2

Los identificadores, direcciones y rutas operativas se muestran como ejemplos. Confirmar los valores reales mediante el inventario privado antes de ejecutar comandos.

2 de diciembre de 2026. **SSH recuperado y prueba RabbitMQ aprobada. Fase 8 sigue abierta.**

## 1. Corrección de permisos PEM

EC2 confirmó KeyName backendkey en <INSTANCE_BACKEND>. El PEM en Descargas pertenecía al usuario Windows actual y heredaba accesos para el usuario, SYSTEM, Administradores y CodexSandboxUsers. OpenSSH había rechazado esta última entrada de lectura. Se guardó la ACL con icacls /save en %TEMP%/<respaldo-acl>.txt. Se retiró la herencia únicamente de <clave-backend.pem> y se dejó una sola entrada explícita de control total para su propietario. No se abrió el PEM como texto ni se copiaron claves.

Si se requiere revertir esa ACL, el propietario puede ejecutar icacls "$env:USERPROFILE/Downloads" /restore "$env:TEMP/<respaldo-acl>.txt". El respaldo contiene únicamente el registro del archivo indicado. La ACL anterior volvería a provocar el rechazo de OpenSSH.

## 2. Acceso SSH

SSH confirmó ec2-user sobre 192.0.2.10 con BatchMode, IdentitiesOnly y StrictHostKeyChecking=yes, usando el host previamente registrado en known_hosts. El intento con la ACL corregida satisfizo autenticación y confirmó Amazon Linux 2023.12.20260909, x86_64. No se modificaron SSH, el servidor ni los Security Groups.

## 3. Inventario del backend

| Área | Evidencia |
|---|---|
| Capacidad | 2 vCPU, 1.909 MiB de RAM, 1.004 MiB disponibles durante la muestra, 1.023 MiB de swap sin uso. |
| Disco | EBS <VOLUME_BACKEND>, raíz XFS, 8 GiB, 4,1 GiB libres. El serial NVMe coincide con EBS. |
| Docker | Engine 25.0.14, Compose v5.6.1. rabbit1 y rabbit2 sanos, imagen RabbitMQ 3.13 Management, red docker_rabbit-net, reinicio unless-stopped y volúmenes docker_rabbit1-data y docker_rabbit2-data. |
| RabbitMQ | Dos nodos en ejecución sin alarmas. Tres colas clásicas durables, cero mensajes listos o pendientes de ACK en la muestra. Exchanges de negocio topic y direct. |
| Spring | Unidad /etc/systemd/system/inventory-backend.service, usuario root, Restart=always. Commit remoto observado 60ce254, JAR 1.0.0, Spring Boot 3.3.3, Build-Jdk-Spec 17. Se observó NRestarts=109 y sin socket en 8080 en las muestras. |
| Causa Spring | El journal mostró ACCESS_REFUSED al autenticar AMQP con PLAIN, con AuthenticationFailureException. El motivo exacto del rechazo de credenciales o permisos permanece pendiente. Hikari inició H2 en memoria inventorydb y cerró al fallar Spring. La configuración AWS contiene PostgreSQL, pero el servicio observado arrancaba sin perfil activo. No se halló archivo H2 de inventario ni RDS activo. |
| Exposición previa | RabbitMQ enlaza 5672/5673 y 15672/15673 en todas las interfaces. Back_SG permite 15672 y SSH desde cualquier IPv4. Se conserva la configuración por alcance. Inventariar clientes y aprobar un corte seguro antes de restringir. |

## 4. Respaldos y recuperación

Respaldo no disruptivo en /root/cloudstock-backups/<sesión-backup-remoto>, directorio 0700 y archivos 0600, exclusivos de root. runtime.tar.gz contiene la unidad systemd, Compose, rabbitmq.conf, los recursos Spring y el JAR. rabbit-definitions.json contiene tres colas y dos exchanges de la aplicación. Se verificaron inventario, comparación del tar con el origen y SHA-256 de ambos archivos contra SHA256SUMS.

La copia está en el mismo EBS. Las definiciones no incluyen mensajes y pueden contener datos de autenticación derivados. No se exportó su contenido a la estación local ni se copiaron en caliente directorios Mnesia. No hay persistencia de filas H2 demostrada para el servicio observado. Antes de restaurar, comprobar sha256sum -c SHA256SUMS en el directorio de respaldo, extraer en una ruta de revisión restringida y comparar configuraciones. Para RabbitMQ, validar una importación de definiciones en un entorno aislado antes de cualquier recuperación sobre los volúmenes existentes. Una copia de datos de broker que requiera detener servicios queda sujeta a autorización separada.

## 5. Diagnóstico IAM

IAM Simulator devolvió explicitDeny para ec2:StopInstances, ec2:ModifyInstanceAttribute y ec2:StartInstances en los ARN de ambas EC2, en us-east-1. MatchedStatements señaló Pvoclabs2 y el simulador no reportó claves de contexto faltantes. iam:GetPolicy falló, por lo que no se pudo leer la declaración ni determinar sus condiciones, ARN o alcance general. La restricción se observó en dos instancias y su alcance completo sigue indeterminado. No se enviaron solicitudes de las acciones denegadas.

## 6. Solicitud para el instructor

> En DSY1107, el Learner Lab en us-east-1 devuelve explicitDeny bajo Pvoclabs2 para ec2:StopInstances, ec2:ModifyInstanceAttribute y ec2:StartInstances sobre Backend-Inventario, <INSTANCE_BACKEND>. La simulación muestra la misma denegación para Front-Inventario. ¿Puede confirmar si la política del curso permite redimensionar la instancia existente de t3.small a t3.large conservando su ID, EIP y EBS, e indicar el procedimiento aprobado? También agradecería confirmar la cuota de vCPU T3 disponible para el laboratorio.

## 7. HTTPS y Angular

Nginx 1.30.4 sirve /usr/share/nginx/html y escucha 80 y 443 con server_name comodín. El servidor presenta un único certificado con sujeto y emisor CN=192.0.2.20, sin extensión SAN. Vigencia 14-sep-2026 22:06:38 UTC a 14-sep-2027 22:06:38 UTC. OpenSSL devolvió código 18, self-signed certificate, y Windows SEC_E_UNTRUSTED_ROOT. La cadena de confianza falla por ser autofirmado. La falta de SAN de IP deja además sin acreditar la validación de identidad en clientes modernos. El bundle público main-PI2WXVLU.js usa /api/v1 relativo y no mostró URL absoluta de CLOUD. El proyecto actual usa el origen del navegador como base de redirect MSAL.

## 8. Gateway y CORS

CLOUD <API_CLOUD> tiene stage $default con despliegue automático, POST /api/v1/products con authorizer JWT, issuer Entra v2 y dos audiencias configuradas. La integración <INTEGRACION_ORIGEN> usa HTTP_PROXY/INTERNET hacia la Elastic IP del backend por HTTP. CORS declara GET, POST y OPTIONS, headers Authorization y Content-Type, sin credenciales y maxAge=3600. El único origen configurado, https://192.0.2.20/, contiene barra final. El navegador envía un origen sin barra. Los tres preflights probados devolvieron 204 sin Access-Control-Allow-Origin, incluido el valor artificial con barra. El resultado confirma que la respuesta actual no permite al navegador realizar la solicitud. No permite aislar un segundo problema de coincidencia en Gateway. El 204 es compatible con la respuesta automática de API Gateway.

Cambio mínimo pendiente: sustituir el valor por el origen HTTPS autorizado exacto y sin ruta, mantener cabeceras y métodos específicos y volver a medir preflight positivo y negativo. Para usar JWT se requiere además TLS hasta el origen. No se cambiaron rutas, integración, authorizer ni CORS. [CORS en HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-cors.html)

## 9. Alternativas seguras

- Temporal: Angular local en localhost:4200 con el origen Entra existente y túnel SSH verificado hacia un futuro backend publicado solo en loopback. Adaptar el puerto local o la base URL de desarrollo y permitir solo el origen localhost en Spring.
- Cloud: usar un dominio con certificado público que incluya su SAN y confirmar https://dominio/ como URI SPA registrada en Entra. Mantener el mismo origen con Nginx si es viable. Si se usa CLOUD, validar TLS del upstream, conservar Authorization y aplicar CORS exacto. Una integración privada con VPC Link y destino compatible queda sujeta a autorización y presupuesto. [URI de redirección Entra](https://learn.microsoft.com/en-us/entra/identity-platform/reply-url)

## 10. Preparación cloud

docker/docker-compose.aws.yml reutiliza el Compose base. Configura tres ZooKeeper y tres brokers internos, RF3, minISR2, siete días, política delete, dos RabbitMQ y Kafka UI de solo lectura con sonda. Spring usa el perfil aws, Hibernate validate, CA RDS montada de solo lectura y localhost:18080 para túnel. Kafka UI usa localhost:18085. La SPA conserva su despliegue separado. docker/cloudstock-aws.sh valida el modelo sin imprimir valores interpolados y ofrece el modo up para una ventana futura autorizada. Se renderizó el modelo con datos ficticios y se rechazó el caso sslmode=require. No se ejecutó up.

Total propuesto en límites: 6.540 MiB, con Kafka 3×900, ZooKeeper 3×384, RabbitMQ 2×640, Kafka UI 384 y Spring 1.024. Una t3.large nominal de 8 GiB deja unos 1.652 MiB antes de reservas del sistema. Es un presupuesto ajustado para 2 vCPU y debe validarse por etapas con memoria disponible, OOM, CPU, créditos y disco. Los 4,1 GiB libres del EBS actual requieren dimensionar imágenes, datos y retención antes del despliegue. No se compiló en EC2 ni se creó RDS.

## 11. Regresión RabbitMQ

Docker Desktop disponía de unos 1,92 GiB de memoria disponible antes del ensayo. El fallo se reprodujo con código 1, OOMKilled=false y EACCES en /var/lib/rabbitmq/.erlang.cookie. En un segundo contenedor exclusivo se creó la cookie dentro del volumen con propietario rabbitmq y modo 0400. El broker quedó listo en 12 s en 127.0.0.1:56383. Maven ejecutó InventarioMensajeriaAisladaTest: 1 aprobada, 0 fallos, 0 errores y 0 omitidas. El contenedor y su volumen anónimo se retiraron tras verificar ID, nombre y etiqueta. Este resultado completa la prueba omitida de la pasada local anterior. No acredita persistencia DLQ después del reinicio.

## 12. Preservación

EC2, EIP, SG, EBS y CLOUD conservados. No se detuvieron instancias, servicios ni contenedores principales. Únicas escrituras operativas: ACL del PEM del backend, respaldo remoto y recursos locales temporales de prueba ya retirados. No hubo snapshots ni recursos AWS nuevos. Los tres SHA-256 H2 locales coinciden con la línea base. Git permanece en develop a99f199 y main b0dd6c1, sin commits ni push. Fases 9 y 10 sin iniciar.

## 13. Bloqueos restantes

- Restricciones IAM sobre ampliación y recuperación EC2, saldo/tiempo de Learner Lab sin verificar.
- Backend antiguo sin servicio HTTP estable por autenticación AMQP, disco de 8 GiB y exposición preexistente pendiente de corrección coordinada.
- HTTPS de frontend, URI SPA Entra, CORS y TLS aguas arriba de CLOUD.
- RDS y stack cloud sin despliegue. Persistencia de mensajes DLQ tras reinicio aún sin evidencia.

## 14. Orden de reanudación

1. Confirmar con el instructor el procedimiento autorizado, saldo y temporizador. Revalidar permisos y disponibilidad de recuperación antes de cualquier parada.
2. Planificar almacenamiento, respaldos fuera del EBS y ventana de intervención. Revisar usuario, vhost y permisos AMQP con acceso seguro y prever una prueba del backend antes y después de corregirlos.
3. Redimensionar solo cuando esté permitido. Comparar inventario y datos antes/después. Completar RDS privado y CA con verify-full cuando exista autorización presupuestaria.
4. Validar el Compose AWS con el entorno real, arrancar por bloques y medir memoria y disco. Verificar RF3, minISR2, ISR y flujo autenticado con las interfaces de mensajería en privado.
5. Coordinar el cierre de las reglas públicas preexistentes con la migración de clientes. Resolver TLS, URI Entra y CORS. Ejecutar pruebas extremo a extremo, de resiliencia y de persistencia antes de cerrar Fase 8.

## Cierre de preparación 8.2 · respaldo externo, AMQP y almacenamiento

### 1. Respaldo externo verificado

Copia en %LOCALAPPDATA%\CloudStockPro-Backups\<sesión-backup-backend>, fuera de Git y OneDrive. La ACL de la carpeta quedó limitada a su propietario y sus archivos la heredan. SSH con verificación estricta transfirió el tar a memoria y se guardó como backend.tar.aesgcm, cifrado y autenticado con AES-256-GCM. La clave aleatoria se protege con DPAPI CurrentUser en backup-key.dpapi. El respaldo depende del mismo usuario y perfil Windows. No se guardó un tar local en claro ni se copió la clave SSH.

| Archivo | SHA-256 validado |
|---|---|
| runtime.tar.gz | 570e3ced5bae991ef36e93e4556a1ed93a3c817e4f8894a4f315e3850cb8ca7d |
| rabbit-definitions.json | 7228c7bb8f7938e2a122c9dd04a756585e1ec734cdac9134e664ee02579f20e6 |
| SHA256SUMS | c7de6d9aee4094c4e195c21a7df54c5b41801825a04da4c42f7813467a0f97b4 |
| backend.tar.aesgcm | 86936fa45b066995fe26fcea4f9fe32989cee2647bc3a29689e2ceb2feaed533 |

Los tres primeros hashes coincidieron en el origen y después de descifrar la copia. La copia cifrada mide 71.372.828 bytes. El archivo incluye la unidad systemd, JAR, Docker Compose, configuración Spring y RabbitMQ, definiciones y metadatos de EBS, montajes, volúmenes, imágenes y reinicio. Las definiciones contienen topología y pueden contener hashes de autenticación. No se respaldaron mensajes, directorios Mnesia ni datos H2 en memoria.

Para consultar en el mismo usuario Windows, establecer PYTHONPATH a %TEMP%\cloudstock-f82-crypto y ejecutar python backup-recovery.py check dentro del directorio protegido. Si la dependencia temporal ya no existe, reinstalar cryptography 46.0.5 en un directorio aislado y ajustar PYTHONPATH. El modo restore verifica el cifrado y extrae al subdirectorio heredado restored-private, que debe estar ausente al iniciar. Usar ese modo solo cuando corresponda recuperar archivos. El descifrado y la comprobación se ejecutaron dos veces. La restauración sobre la EC2 quedó sin ejecutar.

### 2. Causa AMQP confirmada

Spring 3.3.3 se ejecuta como servicio systemd. Los argumentos y el entorno del proceso no proporcionaban overrides AMQP. La configuración empaquetada resolvió localhost:5672, usuario guest y vhost /. TCP a 127.0.0.1:5672 respondió. El vhost / existe, pero guest no existe en el clúster RabbitMQ. El único usuario visible es admin y tiene configure/write/read globales en /. Tanto la comparación con las variables iniciales Docker como la comparación con el hash activo confirmaron que Spring tampoco posee la contraseña de admin. Los logs del broker registraron PLAIN para guest e invalid credentials. Los nodos rabbit1 y rabbit2 respondieron, comparten docker_rabbit-net y no reportaron alarmas. La conexión de Spring va por el puerto publicado en el host. Las colas clásicas visibles estaban vacías en la muestra.

### 3. Corrección propuesta, impacto y rollback

Requiere autorización explícita antes de aplicar. Crear una identidad AMQP dedicada sin tags administrativos, con secreto generado localmente y permisos sobre / limitados a recursos requeridos por el JAR. La topología observada combina inventory.* y defaults inventario.*. Derivar las expresiones configure/write/read de los nombres y dependencias de bindings del JAR y verificar las operaciones mínimas de declaración, consumo y publicación. Los permisos sobre recursos demo de administración requieren una decisión separada. No usar admin ni recrear guest.

Guardar host, puerto, vhost, usuario y contraseña mediante EnvironmentFile 0600 de root y un drop-in exclusivo de inventory-backend.service. El secreto debe quedar fuera del journal, de los argumentos y del repositorio. Validar autenticación AMQP desde el host mediante una conexión al vhost antes de cambiar Spring. Comprobar si el backend sirve tráfico o retiene filas H2 justo antes de la ventana. Reiniciar únicamente inventory-backend.service una vez y monitorear el listener, el journal, NRestarts y un endpoint protegido sin JWT. RabbitMQ sigue disponible durante el cambio. El backend sufrirá un reinicio breve y cualquier estado H2 vivo se pierde al reiniciar.

Si falla, retirar únicamente el drop-in nuevo de la ruta de systemd, restaurar la configuración respaldada si corresponde, ejecutar daemon-reload y reiniciar el servicio para devolverlo a su configuración previa. Revocar exclusivamente los permisos que se hayan añadido al usuario dedicado, conservando usuarios existentes y datos. El rollback devuelve la configuración anterior, cuyo fallo AMQP está documentado. No se aplicaron cambios al servicio.

### 4. EBS observado

| Propiedad | Medición |
|---|---|
| Identificador / attachment | <VOLUME_BACKEND>, /dev/xvda en AWS, /dev/nvme0n1 en Linux |
| Tamaño / tipo | 8 GiB gp3, 3.000 IOPS, 125 MiB/s, sin cifrado |
| Particiones / FS | nvme0n1p1 XFS montado en /, p127 de 1 MiB y p128 EFI vfat de 10 MiB |
| Raíz | 4,0 GiB usados y 4,1 GiB libres según df redondeado |
| Docker | 1 imagen, 251,5 MB. 2 volúmenes con 447,2 kB lógicos, 208/212 KiB asignados. Sin caché de build. |
| Logs | Journal 79,4 MiB. Logs Docker de rabbit1/rabbit2 de 694.685 y 92.583 bytes, respectivamente. |

### 5. Permisos de volumen

DescribeVolumes respondió con el volumen asociado. DescribeVolumesModifications respondió InvalidVolumeModification.NotFound para este volumen, sin rechazo de autorización y sin modificación registrada. IAM Simulator devolvió allowed para ec2:ModifyVolume bajo Pvoclabs1 sobre ese volumen con gp3 de 40 GiB y región us-east-1. Es un resultado simulado. Las denegaciones de detener, modificar el tipo e iniciar la EC2 permanecen separadas.

### 6. Capacidad y procedimiento futuro

Modelo de laboratorio, no medición de ingesta: 4 GiB actuales, 6 GiB para imágenes nuevas y coexistencia durante rollback, 2 GiB para ZooKeeper y RabbitMQ, 2 GiB para logs rotados y 8 GiB de margen operativo. Para Kafka, 0,5 GiB/día de datos lógicos × 7 días × RF3 × 1,2 de margen = 12,6 GiB. Total estimado 34,6 GiB. Medir ambos tópicos, internos, compresión y picos antes de confirmar el volumen.

- 30 GiB resulta insuficiente para el modelo de 34,6 GiB.
- 40 GiB es la recomendación inicial para el ensayo. Quedan 5,4 GiB adicionales sobre el modelo, que ya incluye 8 GiB de margen.
- 60 GiB tiene sentido si las mediciones de ingesta o las imágenes retenidas superan el modelo. Requiere presupuesto adicional.

En una ventana futura autorizada, reconfirmar el serial NVMe, el respaldo y el espacio. Solicitar ModifyVolume y esperar optimizing/completed mediante DescribeVolumesModifications. Si la partición sigue menor que el disco, ejecutar sudo growpart /dev/nvme0n1 1 y luego sudo xfs_growfs /. Ambas herramientas están presentes. Verificar con lsblk, findmnt, df -hT / y salud de servicios. La reducción del volumen o de XFS no es un rollback disponible. Una recuperación de volumen requiere estrategia previamente aprobada. No se modificaron EBS, particiones ni sistema de archivos. [AWS EBS y extensión XFS](https://docs.aws.amazon.com/ebs/latest/userguide/recognize-expanded-volume-linux.html)

### 7. Costos incrementales de EBS

Estimación gp3 de USD 0,08/GiB-mes, manteniendo IOPS y throughput base. Los 8 GiB actuales equivalen a USD 0,64/mes. No incluye snapshots, copias externas AWS, impuestos ni transferencia. El almacenamiento sigue facturando mientras permanezca aprovisionado.

| Capacidad | Costo total mensual | Incremento sobre 8 GiB |
|---|---:|---:|
| 30 GiB | USD 2,40 | USD 1,76 |
| 40 GiB | USD 3,20 | USD 2,56 |
| 60 GiB | USD 4,80 | USD 4,16 |

No se generó costo de aprovisionamiento adicional. La estimación no acredita saldo disponible ni sustituye el límite de USD 5 de la fase. [Tarifas EBS](https://aws.amazon.com/ebs/pricing/)

### 8. Memoria y capacidad en AWS

Los 6.540 MiB incluyen Kafka 3×900 con heap de hasta 512 MiB por broker, ZooKeeper 3×384 con heap de 192, RabbitMQ 2×640, Kafka UI 384 con heap de 192 y Spring 1.024 con heap de 512. Kafka conserva hasta 388 MiB por contenedor para nativo y memoria de archivos, sujetos al límite cgroup. El margen nominal del host es 1.652 MiB para SO, Docker, procesos, cache fuera de los cgroups y sobrecarga. Erlang, buffers, logs y picos requieren medición. Configurar rotación de logs y revisar las alarmas de memoria de RabbitMQ antes de cargarlo.

t3.large es viable como ensayo controlado con arranque por etapas, imágenes preconstruidas y observación de memoria, CPU, créditos, disco, OOM y latencia de arranque. El entorno actual de 1.909 MiB de RAM no alcanza para ese conjunto. La ejecución simultánea de la topología aún no está validada en AWS. [EC2 T3](https://aws.amazon.com/ec2/instance-types/t3/) · [Memoria RabbitMQ](https://www.rabbitmq.com/docs/3.13/memory)

### 9. Plan HTTPS y Entra

Elegir un DNS bajo control del proyecto, validar su titularidad y obtener certificado de CA confiable con SAN para ese DNS. Validar cadena y nombre con un cliente estándar antes de modificar Nginx. Preservar la configuración anterior y ensayar el vhost antes del cambio. Un administrador de Entra debe confirmar o registrar https://dominio/ como URI SPA exacta. Sin ese acceso, mantener localhost ya validado y usar un túnel SSH hacia Spring. No usar el certificado autofirmado actual para el flujo autenticado. [URI SPA de Entra](https://learn.microsoft.com/en-us/entra/identity-platform/reply-url)

### 10. Plan CORS

Cuando se apruebe modificar CLOUD, usar https://dominio como origen exacto, sin barra final. Mantener Authorization y Content-Type y solo los métodos de las rutas aprobadas. Validar OPTIONS positivo desde ese origen y negativo desde un origen de control antes de probar autenticación. Si se utiliza Nginx del mismo origen para la SPA y /api/v1, el navegador no necesita CORS para ese trayecto. [CORS de HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-cors.html)

### 11. Plan Gateway y protección JWT

Conservar CLOUD y el authorizer. Para tráfico real, usar VPC Link con destino privado compatible y TLS, verificando el nombre del certificado en la integración. Un balanceador o Cloud Map, VPC Link, DNS y certificado requieren autorización, permisos y presupuesto según la opción. Hasta comprobar TLS de cliente a Gateway y de Gateway a origen, usar el acceso local por túnel para pruebas autorizadas. Spring seguirá verificando JWT y roles. No se modificaron CLOUD, Nginx ni Entra. [Integraciones privadas para HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html)

### 12. Maven consolidado

Maven Wrapper offline, JDK 21, suite completa: 63 ejecutadas y aprobadas, 0 fallos, 0 errores y 0 omitidas. BUILD SUCCESS. RabbitMQ aislado quedó listo en 11,2 s, escuchó en 127.0.0.1:56384 y usó cookie con propietario rabbitmq y modo 0400. InventarioMensajeriaAisladaTest pasó dentro de la misma suite. Contenedor y volumen se retiraron tras verificar ID, nombre y etiqueta. Resumen revisado en el log temporal cloudstock-test-f82full-b0fe090b-maven.log. Este resultado es local.

### 13. Alternativas si IAM bloquea el cambio

| Opción | Evaluación y límites | Memoria y almacenamiento | Costos y operación |
|---|---|---|---|
| A. Dos EC2 existentes y streaming local | EP5 demostrable localmente. EP6 cloud parcial. Entornos separados y acceso por túneles o evidencia local. | Mantiene ambas t3.small y usa Docker Desktop para Kafka y ZooKeeper. | USD 0 de aprovisionamiento extra. Complejidad baja para la demo y mayor si se conectan entornos. |
| B. EC2 adicional para Kafka y RabbitMQ | Puede demostrar mensajería cloud, con alta disponibilidad lógica dentro de un host. Requiere autorización adicional e IAM, red privada y permisos de creación. | Evaluar al menos 8 GiB de RAM y 40 GiB gp3 con estas hipótesis. | Referencia de USD 0,0835/h en t3.large y USD 3,20/mes por 40 GiB gp3, más egreso y acceso seguros. Complejidad media. |
| C. Laboratorio adecuado provisto por el instructor | Mejor opción si se exige validación cloud integral y Academic Lab impide el diseño. La evidencia depende de la infraestructura entregada. | Solicitar capacidad, almacenamiento y alcance explícitos. Dimensionar hosts separados si se exige alta disponibilidad física. | Costos y restricciones por confirmar. Mayor coordinación institucional. |

A sigue siendo una demostración híbrida. B y C son propuestas sin ejecutar. Las matrices son operativas y no implican calificación académica. [Tarifas EC2 T3](https://aws.amazon.com/ec2/instance-types/t3/) · [Tarifas EBS](https://aws.amazon.com/ebs/pricing/)

### 14. Preservación

Se conservaron ambas EC2, EIP, SG, EBS y CLOUD. Sin RDS, cambios IAM, cambios de seguridad cloud ni despliegue Kafka. Las nueve instancias Docker principales conservaron IDs. Los tres SHA-256 de H2 locales coincidieron. develop sigue en a99f199 y main en b0dd6c1. No hubo commits, push ni intervención de otros proyectos.

### 15. Bloqueos restantes

Pendiente autorización explícita para aplicar la identidad AMQP dedicada, el drop-in y el reinicio exclusivo de Spring. La ampliación EC2 sigue sujeta al procedimiento del instructor y a la confirmación de saldo y tiempo Learner Lab. La ampliación EBS se preparó sin ejecutar. TLS, registro SPA, CORS, integración privada, RDS y validación integral cloud siguen pendientes. Fase 8 abierta. Fases 9 y 10 sin iniciar.


## Revalidación posterior · estado operativo

El respaldo externo del backend se descifró y cotejó nuevamente con los tres hashes. En esta muestra SSH el servicio presentaba NRestarts=183, sin listener HTTP 8080, con ACCESS_REFUSED e H2 en memoria. RabbitMQ seguía respondiendo en sus dos nodos. La causa y corrección reversible descritas arriba permanecen vigentes. El usuario aún debe autorizar específicamente la cuenta AMQP, el drop-in y el reinicio de Spring.

Se guardó fuera de Git la configuración de CLOUD bajo %LOCALAPPDATA%\CloudStockPro-Backups\<sesión-backup-gateway>. Contiene API, rutas, stages, integraciones, authorizers y deployments bajo DPAPI CurrentUser y ACL del propietario. El SHA-256 de cloud-api.json.dpapi es 2DD469625AA087A594C3CDCEA0EEBDEB882C916CFBF8944FB2D741C8A7D976F0. El descifrado coincidió con la entrada. Para recuperación, usar ProtectedData.Unprotect CurrentUser y restaurar solo el componente aprobado. El respaldo no cambia CLOUD.

La ruta JWT respondió 401 con token ausente e inválido. Ambos preflights respondieron 204 sin Access-Control-Allow-Origin para el origen de la IP pública y el origen de control. El frontend HTTP respondió 200 y el verificador TLS volvió a rechazar su certificado autofirmado. No se enviaron JWT reales ni se actualizaron rutas o Nginx.

Si Academy mantiene la denegación, la alternativa A es el camino de demostración inmediata. Solicitar al instructor la alternativa C para un despliegue íntegro sujeto a las condiciones del curso. La alternativa B queda como opción con autorización y costo adicionales.

La corrección del Spring anterior se propone con SERVER_ADDRESS=127.0.0.1 porque el SG ya permite entrada al puerto 8080. La prueba sería por SSH, con impacto limitado al reinicio de la unidad systemd. El rollback retira ese ajuste junto al drop-in AMQP. La conectividad directa de CLOUD queda supeditada a un origen HTTPS autorizado.

## Resultado de la recuperación AMQP autorizada

La corrección quedó aplicada al servicio anterior. La cuenta cloudstock-legacy-app está limitada al vhost / y a las colas y exchanges concretos de inventario. El primer arranque expuso además una incompatibilidad entre los nombres heredados que esperaba el JAR y las colas existentes. El rollback retiró el drop-in y revocó los permisos nuevos. El ajuste final reutilizó inventory.audit-log.queue, inventory.stock-alert.queue e inventory.dead-letter.queue. Spring reinició, completó su arranque y conservó PID 65433 y NRestarts=0 durante 80 s. El contador era 204 antes del primer intento. Ambos nodos se mantuvieron operativos y sin alarmas. Se verificó una conexión AMQP de Spring en el vhost /.

La configuración sensible está en /etc/sysconfig/cloudstock-inventory-amqp y se carga mediante /etc/systemd/system/inventory-backend.service.d/80-cloudstock-amqp.conf. Ambos archivos son de root con modo 0600. El JAR no se sustituyó. Quedó evidencia de la configuración anterior en /root/cloudstock-backups/<directorio-evidencia>. El rollback aprobado del servicio retira solo los archivos de esta intervención de sus ubicaciones activas, recarga systemd, reinicia la unidad anterior y revoca el permiso del vhost / únicamente para cloudstock-legacy-app. La configuración anterior conserva el rechazo de guest. La H2 en memoria se inicializa al arrancar y no reemplaza RDS.

Para comprobar desde Windows, abrir un túnel con identidad verificada: ssh -N -o StrictHostKeyChecking=yes -i "$env:USERPROFILE/Downloads/<clave-backend.pem>" -L 18081:127.0.0.1:8080 ec2-user@192.0.2.10. GET http://127.0.0.1:18081/api/v1/products sin token debe devolver 401. Esta comprobación no prueba una transacción de negocio.

Próxima decisión EBS: <VOLUME_BACKEND> de 8 a 40 GiB gp3, sin detener EC2, con estimación de USD 2,56/mes y sin reducción directa posterior. Simulación favorable y respaldo externo verificado. Con aprobación y presupuesto, confirmar serial NVMe y estado optimizing/completed, ampliar nvme0n1p1 solo si hace falta y extender XFS montado en /. Comprobar tamaño, JAR, Spring, RabbitMQ y ambos montajes antes y después.

Próximo cambio HTTPS/CLOUD: elegir DNS y SAN confiables y confirmar la URI SPA con el administrador de Entra. Preparar un proxy local al Spring en loopback y una integración HTTPS con nombre validado. Si requiere VPC Link y balanceador, solicitar permisos y presupuesto adicionales. Probar DNS, certificado y una conexión sin JWT antes de autorizar el cambio activo. Para rollback de Nginx, conservar y restaurar el vhost anterior previa validación de configuración. Para CLOUD, restaurar solo la integración o CORS desde el respaldo DPAPI y mantener suspendido el tráfico autenticado si el origen vuelve a HTTP. No se modificaron esos componentes.

## Avance de la ampliación EBS

Autorización del usuario recibida para 40 GiB con requisitos previos. La simulación IAM devolvió allowed bajo Pvoclabs1 y la solicitud con --dry-run devolvió DryRunOperation. Coinciden la asociación, serial NVMe, XFS, tamaño actual y hashes del respaldo externo. Falta confirmar saldo y tiempo disponible desde el panel Learner Lab. No se ejecutó ModifyVolume real ni cambios XFS. La ampliación EC2 sigue condicionada a resolver la denegación IAM documentada. La propuesta de ingreso HTTPS y CORS compatible con loopback se amplió en DESPLIEGUE_AWS.md. Los cambios activos requieren autorización propia.
