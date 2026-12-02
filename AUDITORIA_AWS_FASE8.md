# CloudStock Pro · Fase 8.1 · Auditoría de AWS Academy

Fecha de las consultas: 2 de diciembre de 2026. Proyecto DSY1107-002D-Evaluacion.

## 1. Resumen ejecutivo

**Viable de forma condicionada: EC2 con Docker Compose y RDS PostgreSQL en N. Virginia, manteniendo Angular en localhost para la primera demostración.** La simulación contextual respaldó la instancia t3.large, la base db.t4g.micro y las operaciones principales de red. Queda por confirmar el saldo, el temporizador del laboratorio, las cuotas efectivas y los parámetros del acceso privado. La simulación de creación de MSK y Amazon MQ devolvió denegación explícita.

## 2. Estado de la sesión AWS

AWS CLI 2.35.4. Región configurada y consultada: us-east-1. STS confirmó el rol asumido **voclabs** al inicio y al cierre de las consultas. EC2 devolvió seis zonas disponibles, de us-east-1a a us-east-1f. La sesión estaba operativa durante la auditoría. La hora de expiración y el tiempo restante del Learner Lab quedaron sin confirmar. La disponibilidad de zona y catálogo no acredita capacidad de lanzamiento ni permisos efectivos.

## 3. Inventario de recursos existentes

| Servicio | Resultado en us-east-1 |
|---|---|
| EC2 | Dos t3.small activas: Front-Inventario y Backend-Inventario. |
| VPC y subredes | Una VPC predeterminada. Seis subredes predeterminadas, una por AZ, con asignación automática de IPv4 pública. |
| IGW y rutas | Un Internet Gateway unido a esa VPC. Una tabla principal, con ruta local y salida por IGW. No se observó una subred privada existente. |
| Security Groups | Front_SG, Back_SG, default y launch-wizard-1. Front_SG permite 22, 80 y 443 desde cualquier origen. Back_SG permite 22, 80, 443, 8080, 8081 y 15672 desde cualquier origen. Son reglas observadas. No se comprobó alcance a procesos desde Internet. |
| Elastic IP | Dos asignaciones y ambas asociadas a las dos instancias anteriores. |
| RDS | Cero instancias y cero DB subnet groups. El catálogo ofrece PostgreSQL 16 en db.t4g.micro con gp3 desde 20 GiB. |
| ECR | Cero repositorios visibles y cero reglas de replicación. |
| ECS y Fargate | Cero clústeres y cero definiciones de tareas registradas. Fargate es una opción de capacidad de ECS. |
| EKS | Cero clústeres. Sin clústeres sobre los que enumerar node groups. Se observaron roles de laboratorio para clúster y nodos. |
| API Gateway | Cero REST API. Una HTTP API llamada CLOUD, con stage $default de despliegue automático y ruta POST /api/v1/products protegida por JWT. Integración HTTP_PROXY de tipo INTERNET. Cero VPC Links visibles. |
| S3 | Cero buckets propios devueltos con el filtro regional. |
| CloudFront | Inventario global denegado. |
| ALB | Cero balanceadores ELBv2. |
| Amazon MSK y Amazon MQ | ListClustersV2 y ListBrokers denegados. Inventario desconocido. |
| CloudWatch | Tres grupos de logs Lambda de funciones de Redshift y creación de roles. Sin alarmas de métricas ni compuestas. |
| IAM | LabRole, LabInstanceProfile, roles existentes de EKS y roles vinculados de EKS, API Gateway y ELB. No apareció AWSServiceRoleForECS. |

El nombre de las dos EC2, los Security Groups y la ruta de CLOUD sugieren una evaluación previa de inventario. Las EC2 carecían de etiquetas Project, Environment y Evaluation. La titularidad exacta y el vínculo entre grupos, instancias y API no se determinaron por nombres. Todos se trataron como preexistentes y quedaron excluidos de reutilización o modificación. Los grupos CloudWatch observados corresponden por nombre a funciones del laboratorio.

## 4. Matriz de permisos y restricciones

**Respaldado** significa que la simulación IAM devolvió allowed para las acciones y el contexto indicados. **Denegado** identifica un rechazo observado o una denegación explícita simulada. **Indeterminado** indica un permiso sin contexto o evidencia suficiente. **Servicio no disponible** se reserva para ausencia comprobada de oferta o soporte regional. Ningún servicio se clasificó así únicamente por una denegación del rol.

| Servicio o capacidad | Clasificación | Evidencia y límites |
|---|---|---|
| EC2 y EBS | Respaldado | RunInstances con t3.large, tenencia default y gp3 de 50 GiB. CreateVolume, CreateTags y AssociateIamInstanceProfile permitidos en simulación. t3.xlarge se vio en catálogo y queda por simular con su contexto concreto. |
| VPC, rutas, Security Groups y EIP | Respaldado | Simulaciones para VPC, subredes, IGW, adjuntar IGW, tablas de rutas, asociación, rutas, SG, reglas de ingreso y AllocateAddress. |
| RDS PostgreSQL | Respaldado | La simulación genérica devolvió implicitDeny con contexto faltante. Con motor postgres, db.t4g.micro, 20 GiB y 0 PIOPS provisionadas devolvió allowed. CreateDBSubnetGroup también. La oferta regional confirmó PostgreSQL 16 con gp3. |
| ECR | Respaldado | CreateRepository, GetAuthorizationToken, BatchCheckLayerAvailability, InitiateLayerUpload, UploadLayerPart, CompleteLayerUpload y PutImage. También se simularon BatchGetImage y GetDownloadUrlForLayer para el principal auditado. El rol de ejecución requiere su propia comprobación. |
| ECS y Fargate | Respaldado | CreateCluster, RegisterTaskDefinition, CreateService y RunTask. Allowed para crear el rol vinculado de ECS al simular el ARN y nombre de servicio concretos. Cuota Fargate y recorrido integral indeterminados. |
| EKS | Respaldado en acciones base | CreateCluster y CreateNodegroup permitidos en simulación. La aptitud del par concreto de roles de clúster y nodos, asociación, addons, cuota y capacidad quedan indeterminados. |
| API Gateway REST y HTTP | Respaldado en acción base | Simulación genérica de apigateway:POST permitida. Una HTTP API preexistente confirma uso anterior. Permisos específicos para VPC Link, rutas, dominios y autorizadores quedan por verificar con ARN y contexto concretos. |
| S3 | Respaldado en acción base | CreateBucket permitido en simulación. Las políticas de objetos, cifrado y entrega CDN requieren evaluación separada. |
| CloudFront | Lectura denegada, creación sin autorización demostrada | ListDistributions rechazado por ausencia de Allow. CreateDistribution devolvió implicitDeny en simulación general con contexto faltante. Se excluye del diseño recomendado. |
| ELBv2 | Respaldado | CreateLoadBalancer, CreateListener y CreateTargetGroup permitidos en simulación. La cuota aplicada y el registro de destinos quedan por verificar. |
| MSK | Denegado | ListClustersV2 rechazado. CreateClusterV2 devuelve explicitDeny. |
| Amazon MQ | Denegado | ListBrokers rechazado. CreateBroker devuelve explicitDeny. |
| CloudWatch Logs | Respaldado para el principal auditado | CreateLogGroup, CreateLogStream y PutLogEvents permitidos en simulación. Verificar identidad efectiva cuando se configure el servicio. |
| IAM, asociación de roles | Respaldado para LabRole en el contexto probado | PassRole permitido con EC2, ECS Tasks y EKS. La política de confianza incluye los tres servicios. LabInstanceProfile contiene LabRole y LabRole tiene políticas administradas para SSM y ECR de lectura, además de políticas del laboratorio. GetRole sobre voclabs recibió denegación explícita. No se atribuyó a LabRole una política de mínimo privilegio ni se asumió que pueda crearse un rol propio. |
| DNS, certificados y parámetros | Respaldado en acciones base | Route53 CreateHostedZone, ACM RequestCertificate y SSM PutParameter permitidos en simulación. Propiedad del dominio, validación DNS, permisos de sesión SSM y acceso a secretos desde el servicio siguen por comprobar. |

El simulador evaluó políticas del rol IAM, recursos y claves de contexto proporcionadas. La sesión asumida, las políticas organizacionales o de red, condiciones adicionales, cuotas y políticas del laboratorio pueden afectar el resultado real. No se ejecutaron operaciones de creación ni DryRun de creación. [AWS IAM Policy Simulator](https://docs.aws.amazon.com/IAM/latest/UserGuide/access_policies_testing-policies.html)

## 5. Cuotas y presupuesto

- Service Quotas rechazó las consultas de EC2, red, RDS, Fargate, EKS, ELB y MSK. Las cuotas de vCPU On-Demand y Fargate permanecen indeterminadas.
- EC2 reportó por atributos un máximo de 5 Elastic IP, 5 SG por interfaz y un atributo max-instances de 20. Este último no reemplaza la cuota de vCPU ni acredita un límite específico de Academy. Se observaron dos Elastic IP en uso. El catálogo mostró t3.large y t3.xlarge en cinco AZ cada una.
- RDS reportó 0 de 40 instancias y 20 subredes como máximo por DB subnet group. El límite específico del laboratorio y el saldo disponible son comprobaciones separadas.
- AWS Budgets respondió sin presupuestos visibles. Cost Explorer informó costo Unblended de USD 0 para noviembre cerrado y aproximadamente USD 0 estimado para diciembre al momento de la consulta. Esos valores pueden reflejar rezago del registro y no acreditan el saldo Academy, especialmente con dos EC2 activas e IPv4 asignadas.
- Antes de autorizar despliegue, revisar manualmente el panel del Learner Lab en Canvas/Vocareum: monto asignado, gasto acumulado, saldo, tiempo restante, restricciones de servicios/tamaños y comportamiento de los recursos tras End Lab. Corroborar los cargos de las instancias preexistentes. AWS Pricing API denegó GetProducts; las estimaciones usan fuentes públicas.

## 6. Estado actual del proyecto para AWS

| Área | Preparación y trabajo posterior |
|---|---|
| Backend | Dockerfile multietapa, usuario sin privilegios, puerto 8080 y health check. El código apunta a Java 17, pero la imagen compila y ejecuta con Temurin 21. Confirmar la versión de runtime exigida y recompilar con la matriz aprobada si se exige Java 17 estricto. |
| Frontend | Angular 17 con Node 20 en build, pruebas incluidas, Nginx sin privilegios, fallback SPA y sonda. Nginx resuelve backend:8080 mediante DNS Docker. Para ECS u otro ingreso, adaptar ese destino a DNS de servicio o enrutar /api mediante el ingreso. |
| Compose | Compose de despliegue y override Kafka con redes privadas, volúmenes propios, Kafka UI optativa de solo lectura y frontend en loopback. Con RDS se omite el perfil database. Configurar imágenes reproducibles, persistencia EBS y acceso TLS. El Compose base usa etiquetas de fase anteriores, por lo que hace falta fijar las imágenes de la candidata. |
| Perfil AWS y PostgreSQL | application-aws.yml importa prod. PostgreSQL externo, H2 deshabilitado, ddl-auto=validate e inicialización SQL deshabilitada. Preparar esquema reproducible y validado, usuario de migración separado, RDS privado con CA de confianza y JDBC sslmode=verify-full. La migración de datos H2 queda fuera del ensayo inicial. |
| Variables y secretos | .env.example y Compose definen JDBC, credenciales DB/AMQP, brokers, Entra y CORS. Usar valores de despliegue fuera del repositorio. Resolver entrega de secretos y permisos del rol antes de elegir SSM o Secrets Manager. |
| Kafka y RabbitMQ | Kafka de tres brokers y tres ZooKeeper reutilizable en Compose. RabbitMQ conserva dos nodos con colas clásicas. Mensajería interna usa protocolos sin TLS en la configuración académica. Si se distribuye entre hosts, preparar identidad, puertos privados, TLS/autenticación y almacenamiento estable. |
| Health y persistencia | /healthz certifica vivacidad HTTP, con sonda separada de Nginx. Diseñar validación de disponibilidad de RDS, producción/consumo y recuperación de volúmenes aparte. Alinear límites de RAM y dimensionar el almacenamiento para RF3 y siete días. |
| Seguridad y documentación | Spring valida JWT y roles. CORS de producción es una lista explícita y vacía por defecto. CONFIGURACION_PRODUCCION.md cubre TLS JDBC, esquema, Compose y Gateway. Los hallazgos de seguridad de fases anteriores siguen siendo una condición para exponer el servicio públicamente. |

## 7. Comparación de arquitecturas

| Criterio | A · Una EC2, Compose y RDS | B · ECS/Fargate, ECR, RDS y EC2 de mensajería | C · ECS/Fargate, RDS, MSK y Amazon MQ |
|---|---|---|---|
| Academy | Mayor respaldo observado. Depende de saldo, cuotas, red y acceso. | Respaldo parcial del recorrido. Depende de cuota Fargate, salida privada y rol de ejecución. | Bloqueada en este laboratorio por denegación explícita de MSK y MQ. |
| Persistencia y Kafka | EBS para Kafka/RabbitMQ y RDS privado. Mantiene tres brokers, tres ZooKeeper, RF3 y minISR2. | Misma topología con EBS en la EC2 de mensajería. Fargate ejecuta los servicios sin estado. | MSK aprovisionado con tres brokers y RF3 posibles. Una variante KRaft no cumple tres ZooKeeper. Un MSK con metadatos ZooKeeper administrados tampoco acredita tres instancias visibles y verificables por el equipo. C requiere aceptación explícita de esa diferencia. |
| Seguridad y disponibilidad | Acceso de laboratorio por túnel y SG dedicados. Todos los contenedores dependen de un host. RDS Single-AZ es otro punto de fallo. | Permite separar ingreso, tareas y DB y distribuir tareas entre AZ. La mensajería sigue compartiendo un host en la variante presupuestada. | Servicios privados multi-AZ y equipos administrados. Requiere adaptar TLS, autenticación y la compatibilidad de operaciones AMQP/Kafka. El costo modelado usa RDS Single-AZ. |
| EP5 y EP6 | Conserva la demostración local de topología y datos cloud. Gateway es un hito separado. Backend modular y alta disponibilidad entre hosts siguen parciales. | Mejor separación de infraestructura y demostración de orquestación. Las tareas conservan un backend modular. | Demuestra servicios administrados y distribución si se aprueba la diferencia de ZooKeeper. La disponibilidad real y equivalencia funcional deben probarse. |
| Demo, complejidad y tiempo | Demo directa con Angular local. Aproximadamente 1–2 jornadas con esquema, permisos y acceso disponibles. | Complejidad media/alta. Aproximadamente 2–4 jornadas. | Complejidad alta. Aproximadamente 4–7 jornadas desde habilitación y aprobación de alcance. |
| Riesgo y costo relativo | Menor costo previsto, margen de RAM en 8 GiB y pérdida del host. | Costo intermedio. Dependencias de conectividad, roles, descubrimiento y despliegue independiente. | Costo alto y denegación Academy. Revisar equivalencia de administración y colas. |

Si EP6 requiere tolerancia a pérdida de host para Kafka, agregar como variante futura tres EC2 en tres AZ, cada una con un broker y un ZooKeeper más sus propios EBS. Exige red privada, redistribución, prueba de pérdida de un host y presupuesto propio. EKS es secundario para este ensayo por costo del plano de control y esfuerzo de estado persistente. [Metadatos MSK](https://docs.aws.amazon.com/msk/latest/developerguide/metadata-management.html) · [Precios EKS](https://aws.amazon.com/eks/pricing/)

## 8. Costos estimados

USD On-Demand en us-east-1. Modelos ilustrativos de 8 horas activas y 730 horas continuas, sin impuestos, créditos ni Free Tier. El total de ocho horas de la tabla incluye solo componentes horarios. El almacenamiento continúa cobrando mientras esté aprovisionado.

| Modelo | Componentes horarios | 8 h activas | Almacenamiento base al mes | 730 h + almacenamiento base |
|---|---|---:|---:|---:|
| A, 8 GiB | t3.large 0,0832 + RDS 0,016 + IPv4 0,005 = 0,1042/h | 0,83 | EBS 50 GiB = 4,00 + RDS 20 GiB = 2,30 | **82,37** |
| A, 16 GiB | t3.xlarge 0,1664 + RDS 0,016 + IPv4 0,005 = 0,1874/h | 1,50 | 6,30 | **143,10** |
| B | Fargate 1,25 vCPU y 2,5 GiB totales = 0,06171 + t3.large 0,0832 + RDS 0,016 + ALB interno 0,0225 = 0,18341/h | 1,47 | EBS 4,00 + RDS 2,30 + ECR 2 GB = 0,20 | **140,39** |
| C | MSK Standard 3 × 0,204 + MQ RabbitMQ 3 × 0,2734 + Fargate 0,06171 + RDS 0,016 + ALB interno 0,0225 = 1,53241/h | 12,26 | Ejemplo 30 GB totales MSK = 3,00 + RDS 2,30 + ECR 0,20. Agregar almacenamiento MQ según modalidad. | **1.124,16** antes de almacenamiento MQ y extras |

- A usa las tarifas orientativas us-east-1 de la guía de AWS para EC2. Verificar SKU Linux y tarifa exacta de las dos clases antes de reservar presupuesto. RDS PostgreSQL Single-AZ db.t4g.micro de USD 0,016/h y gp3 a USD 0,115/GB-mes se cotejaron en el catálogo regional. EBS gp3 usa USD 0,08/GB-mes de referencia. IPv4 pública, activa o retenida, USD 0,005/h. [EC2 us-east-1](https://docs.aws.amazon.com/prescriptive-guidance/latest/optimize-costs-microsoft-workloads/right-size-selection.html) · [Catálogo RDS us-east-1](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonRDS/current/us-east-1/index.json) · [EBS](https://aws.amazon.com/ebs/pricing/) · [VPC e IPv4](https://aws.amazon.com/vpc/pricing/)
- B y C usan Fargate Linux/x86 a USD 0,04048/vCPU-h y 0,004445/GB-h. Las tareas supuestas son backend 1 vCPU/2 GiB y frontend 0,25 vCPU/0,5 GiB. ALB incluye USD 0,0225/h más USD 0,008 por LCU-h según uso. ECR privado usa USD 0,10/GB-mes. [Fargate y ALB](https://docs.aws.amazon.com/solutions/latest/prebid-server-deployment-on-aws/cost1.html) · [ECR](https://aws.amazon.com/ecr/pricing/) · [MSK](https://aws.amazon.com/msk/pricing/) · [Amazon MQ](https://aws.amazon.com/amazon-mq/pricing/)
- Transferencia y extras excluidos del subtotal: salida Internet y tráfico entre AZ según origen/destino y volumen, VPC endpoints o NAT según diseño de egreso, logs CloudWatch, copias y snapshots adicionales, créditos CPU de instancias burstable y DNS/dominio. Un NAT de USD 0,045/h agrega USD 32,85 por 730 h, más IPv4 y procesamiento por GB. Para HTTP API, 100.000 solicitudes facturables a USD 1/millón agregan USD 0,10 más transferencia, logs e ingreso privado si aplica. Confirmar tarifas regionales y tráfico previsto. [EC2 y transferencia](https://aws.amazon.com/ec2/pricing/on-demand/) · [VPC y NAT](https://aws.amazon.com/vpc/pricing/) · [API Gateway](https://aws.amazon.com/api-gateway/pricing/)
- Las dos t3.small y las dos Elastic IP previas podrían representar aproximadamente USD 0,052/h juntas, antes de sus volúmenes y cargos asociados, si se facturan a tarifa pública. Ese costo es ajeno al proyecto de despliegue nuevo y puede compartir presupuesto del laboratorio.

## 9. Riesgos y bloqueos

Saldo Academy y vencimiento sin confirmar. Cuotas efectivas de vCPU y Fargate no verificables por Service Quotas. La configuración de 8 GiB necesita comprobar memoria y arranque simultáneo con imágenes precompiladas. La mensajería en una EC2 conserva la topología lógica y comparte un dominio de fallo. Persisten la ventana de pérdida post-commit, las limitaciones de colas clásicas y el riesgo de publicar componentes con hallazgos de seguridad pendientes. Un ensayo abreviado debe prever limpieza autorizada y comprobar cargos residuales de almacenamiento y red.

## 10. Viabilidad de Microsoft Entra ID

- **Angular local y backend AWS:** viable conservando el origen localhost ya probado y el mismo registro, tenant, audiencia y scope delegado. En desarrollo la API apunta a http://localhost:8080/api/v1 y MSAL calcula el retorno como la raíz del origen actual, normalmente http://localhost:4200/. Un túnel desde localhost:8080 al ingreso privado AWS puede mantener la URL actual. Configurar CORS exacto para localhost:4200. Si se usa un endpoint HTTPS directo, actualizar la base URL y verificar el interceptor, que compara origen y prefijo de ruta antes de adjuntar el JWT.
- **Angular en AWS:** el navegador calcularía https://dominio/ porque MSAL usa el origen real, aunque el valor de entorno productivo sea /. Requiere confirmar que esa URI HTTPS exacta está registrada como SPA o pedir a un administrador de Entra que la agregue. Sin acceso al portal ni prueba de un origen AWS ya registrado, la autenticación de la SPA publicada queda sin acreditar. Mantener HTTPS, el cliente público y PKCE. El backend sigue validando emisor, audiencia, expiración, firma y roles. [URI de redirección de Microsoft Entra](https://learn.microsoft.com/en-us/entra/identity-platform/reply-url) · [Flujo de código y PKCE](https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-auth-code-flow)

## 11. Viabilidad de API Gateway

**HTTP API viable como hito posterior.** Los metadatos de CLOUD mostraron un issuer Entra v2 del mismo tenant y dos audiencias que coinciden con la configuración del repositorio. Esto demuestra configuración previa, sin ejecutar llamadas ni atribuirle cobertura funcional. Para un Gateway nuevo, conservar Authorization, configurar issuer y audience compatibles con el access token y validar rutas, prefijo del stage, CORS y preflight. Spring conserva la autorización de negocio y el rol de administración. Spring acepta issuers v1/v2 del tenant y un autorizador configurado para v2 exige validar qué versión emite el cliente antes de activarlo. Crear el Gateway no exige cambiar el redirect de Entra si Angular sigue en localhost y mantiene audiencia y scope. Para integración privada, evaluar VPC Link y listener interno compatibles. Un proxy hacia un origen público HTTPS requeriría aprobar y proteger ese origen. La API CLOUD no se reutiliza. [Autorizadores JWT de HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html) · [Integraciones privadas](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html)

## 12. Recomendación de arquitectura

Elegir **A** como ensayo corto y privado, con t3.large de 8 GiB e imágenes precompiladas, RDS PostgreSQL 16 Single-AZ privado, EBS cifrado y Angular local. Validar acceso por SSM o un túnel autorizado antes de arrancar. Si 8 GiB no alcanza, revisar permisos y costo de t3.xlarge antes de cambiar de tamaño. Integrar HTTP API con TLS y un ingreso privado en un hito separado. B queda como evolución si se confirma demanda de orquestación y saldo. C queda excluida del laboratorio actual.

## 13. Plan de implementación condicionado a Fase 8.2

1. Obtener autorización explícita de alcance, saldo, tope de gasto, duración y limpieza. Confirmar requisitos de Java y alcance académico de alta disponibilidad.
2. Definir nombres y etiquetas propios, VPC/subredes o uso autorizado de una VPC común, rutas, egreso, SG y acceso privado. Confirmar cuotas y permisos sobre los parámetros exactos.
3. Revisar esquema reproducible, TLS JDBC y privilegios. Preparar versiones de imágenes, tratamiento de secretos y checks de salud. Validar requisitos de exposición y resolver hallazgos previos si se abre ingreso público.
4. Solo después de autorización, provisionar red, EC2/EBS y RDS. Aplicar esquema aprobado, configurar credenciales, montar almacenamiento y desplegar la topología Compose.
5. Verificar quorum, brokers, RF3, minISR2, offsets, confirms/ACK/NACK/DLQ, recuperación y conectividad desde Angular local con JWT real y roles.
6. Si se aprueba, incorporar HTTP API con entrada HTTPS. Verificar rutas, preflight, autorización, y medir HTTP a visualización. Para la SPA AWS, obtener antes la confirmación de la URI Entra.
7. Preservar evidencias, comprobar consumo y ejecutar únicamente la limpieza previamente autorizada.

## 14. Recursos que requerirán autorización de creación

- Diseño A: EC2, EBS y snapshots previstos, SG, subredes privadas en dos AZ, rutas y VPC/IGW según el diseño, RDS y su DB subnet group, IPv4 o endpoints de acceso según conectividad, parámetros o secretos y logs. ECR y recursos de DNS/ACM si se eligen.
- Gateway posterior: nueva HTTP API, stage, integración, autorizador y, si procede, VPC Link, ALB, target groups, listeners y DNS/certificado.
- Diseño B: ECR, ECS/Fargate, tareas y servicios, logs, posibles endpoints o NAT, roles o autorización para asociar LabRole. EKS, MSK y MQ requieren una decisión separada. C requiere resolver primero las denegaciones y aprobar expresamente la diferencia de ZooKeeper.

## 15. Preservación local y Git

Rama develop en a99f199 y main en b0dd6c1. Consultas AWS limitadas a describe/get/list, simulación IAM y catálogo público. Las operaciones locales se limitaron a lectura y a este informe. Docker confirmó los nueve contenedores principales operativos al verificar su estado. Se preservaron los cambios acumulados, AWS, Azure, el código funcional, las bases de datos y los demás proyectos. Fase 8.1 completada. Fase 8.2 requiere autorización explícita.


## Revalidación operativa · continuación de Fase 8

STS confirmó voclabs y us-east-1. Ambas EC2 siguen running en t3.small y conservaron ENI, VPC, EIP, EBS y SG de la línea base. RDS sigue sin instancias visibles. Budgets devolvió null. El saldo y tiempo del panel siguen pendientes. La denegación explícita previa de StopInstances, ModifyInstanceAttribute y StartInstances no se volvió a simular porque no hay evidencia de un cambio autorizado. La simulación previa de ModifyVolume a 40 GiB devolvió allowed, con autorización específica aún pendiente. Las comprobaciones actuales, respaldos y pruebas están en EVIDENCIAS_FASE8.md.
