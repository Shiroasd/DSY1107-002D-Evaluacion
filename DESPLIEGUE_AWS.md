# Despliegue AWS · procedimiento condicionado

Los identificadores, direcciones y rutas operativas se muestran como ejemplos. Confirmar los valores reales mediante el inventario privado antes de ejecutar comandos.

**Estado:** detenido en prevalidación de Fase 8.2. Las instrucciones de cambio quedan sujetas a saldo, permisos y respaldo verificados.

## Acceso y respaldo

Se localizaron <clave-frontend.pem> y <clave-backend.pem> en Descargas. OpenSSH verificó el servidor con StrictHostKeyChecking=yes, pero rechazó usar ambas claves por su ACL local. El propietario debe restringir la lectura a su cuenta, manteniendo el archivo original y sin transferir su contenido. Frontend también figura Online en SSM y tiene LabInstanceProfile. El complemento Session Manager no estaba instalado en el cliente. Backend no apareció como administrado en SSM.

Tras recuperar acceso, inventariar SO, montajes, Docker, imágenes, contenedores, redes y volúmenes de cada instancia. Identificar Compose y Nginx efectivos, propietario de los datos, usuarios y servicios activos. Respaldar configuraciones y bases de datos de forma consistente, con copia protegida y verificación de integridad. Evitar inspecciones que impriman entornos o secretos. Registrar capacidad y espacio libre antes de transferir imágenes.

## Continuación autorizada cuando se resuelvan los bloqueos

1. Revalidar permisos, presupuesto y respaldo. Detener ordenadamente los servicios del backend. Detener solo <INSTANCE_BACKEND>, esperar stopped, cambiar a t3.large, verificar el atributo y reiniciar el mismo ID. Esperar running y status ok. Comparar ENI, EIP, SG, EBS, montajes, memoria y servicios con la línea base. Ante fallo de ampliación, verificar tipo vigente y restaurar el servicio en t3.small cuando esté permitido.
2. Provisionar RDS cifrado, privado, Single-AZ, con subnet group en al menos dos AZ. Limitar 5432 al Back_SG verificado. Preparar TLS verify-full, esquema y usuario de mínimo privilegio, separado del usuario de migración. Mantener Hibernate validate.
3. Reutilizar los archivos Compose de despliegue como punto de partida. Fijar imágenes, separar el proyecto cloud y los volúmenes, limitar memoria, rotar logs y verificar los listeners. Desplegar ZooKeeper, Kafka, RabbitMQ, Kafka UI y Spring en orden, sin importar datos locales ni exponer puertos de brokers.
4. Desplegar la compilación Angular en Front-Inventario sin detener la EC2. Conservar el sitio anterior y verificar un origen HTTPS de confianza y registrado como SPA en Entra. Usar localhost y túnel si el origen cloud queda bloqueado.
5. Respaldar la configuración de CLOUD antes de actualizar rutas de inventario. Asegurar TLS hacia el origen y conservar JWT en Gateway y Spring. La integración HTTP actual queda fuera de la ruta de pruebas autenticadas.

Para cada recurso nuevo autorizado usar Project=CloudStockPro, Environment=academy, Phase=8, ManagedBy=CloudStockProDeployment.


## Orden de ejecución preparado

1. Verificar el respaldo externo del backend y el respaldo cifrado de CLOUD en el perfil Windows propietario. Consultar DIAGNOSTICO_BLOQUEOS_FASE8.md para comprobar SHA-256 y recuperar archivos.
2. Con autorización específica, preparar cuenta AMQP dedicada sin tags, permisos limitados a recursos reales, credencial protegida y drop-in exclusivo. Validar primero AMQP local con el vhost existente. Reiniciar solo inventory-backend.service. Comparar listener 8080, NRestarts y journal. Si falla, retirar el drop-in, revocar solo los permisos incorporados y restaurar la configuración previa.
3. Obtener saldo y temporizador del Learner Lab, y confirmación del instructor antes de revalidar las tres acciones EC2. Preparar una ventana separada para ampliar EBS y XFS. Conservar la identidad de ambas EC2.
4. Solo con capacidad confirmada, habilitar el RDS privado y revisar el esquema. Validar el Compose AWS con el archivo privado de configuración usando bash docker/cloudstock-aws.sh validate /ruta/cloud.env. Tras aprobar capacidad y migración, usar el modo up desde el host autorizado. Coordinar reutilización de RabbitMQ, persistencia y retiro de exposición pública antes del corte.
5. Antes de cambiar Nginx, verificar respaldo de su sitio y configuración, DNS, SAN y registro SPA. Antes de cambiar CLOUD, utilizar el respaldo cifrado y aprobar TLS al origen, CORS exacto y el rollback de las rutas. El TLS privado de Gateway requiere tlsConfig y verificación de nombre. [Integraciones privadas HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html)

## EBS en línea · ejecución condicionada

La ampliación autorizada se limita a <VOLUME_BACKEND> en Backend-Inventario. Esperar confirmación de saldo y tiempo del Learner Lab antes de ejecutar la solicitud real. DryRunOperation ya confirmó el permiso efectivo con la sesión voclabs.

1. Registrar nuevamente VolumeId, asociación raíz, tamaño, gp3, IOPS, throughput, SHA-256 de respaldo/JAR, estado Spring y RabbitMQ. Confirmar que el volumen del frontend queda fuera de la solicitud.
2. Enviar desde AWS CLI únicamente modify-volume --volume-id <VOLUME_BACKEND> --size 40 --region us-east-1. Consultar DescribeVolumesModifications hasta optimizing/completed y comprobar TargetSize=40. Si un intento falla, verificar el estado efectivo antes de repetir.
3. Por SSH, obtener el dispositivo raíz con findmnt -no SOURCE,FSTYPE / y confirmar XFS. Obtener el disco padre con lsblk -no PKNAME sobre la partición real y el número mediante lsblk -no PARTN. Comparar su serial NVMe, sin guion, con el VolumeId autorizado. Comprobar que el disco ya mide 40 GiB. Si la partición sigue menor, ampliar con growpart usando el disco padre y número efectivamente verificados. Extender el XFS montado con xfs_growfs /. No reiniciar ni formatear.
4. Comprobar que el VolumeId y los montajes siguen intactos y que df y lsblk reflejan el crecimiento. Cotejar checksum del JAR y del respaldo. Verificar estabilidad de Spring, conexión AMQP, dos nodos y seis consumidores. Si AWS creció pero Linux falla, preservar el volumen e investigar antes de reintentar exclusivamente el paso pendiente. No existe reducción directa.

## Ingreso HTTPS compatible con Spring en loopback

Diseño preparado, sin cambios activos. Mantener Spring en 127.0.0.1:8080. Preparar en Backend-Inventario un vhost HTTPS que presente un certificado de CA confiable con SAN para el DNS de origen y haga proxy HTTP únicamente al loopback del mismo host. Preservar Host, Authorization y la ruta /api/v1. Validar el vhost con nginx -t y probar su certificado, SNI y un 401 sin token mediante un túnel antes de cualquier cambio de ruta.

Para CLOUD, la opción preferida es VPC Link y un listener privado compatible, con tlsConfig.serverNameToVerify igual al SAN de origen. Un NLB interno TCP con TLS terminado en Nginx permitiría mantener cifrado el trayecto hacia el host. Se deben aprobar y cotizar VPC Link, balanceador y reglas de red antes de crearlos. Limitar el Security Group del backend al ingreso aprobado y conservar SSH restringido. El puerto 8080 permanece en loopback. El acceso directo con JWT se mantiene suspendido mientras exista el origen HTTP actual.

Para el frontend, obtener DNS y certificado confiables y confirmar con el administrador de Entra que https://DNS-FRONTEND/ esté registrado como SPA. En CLOUD configurar el origen exacto https://DNS-FRONTEND sin barra, Authorization y Content-Type, y solo métodos que cubran rutas aprobadas. Medir OPTIONS desde el origen autorizado y desde un control ajeno. Solo después de verificar TLS y CORS en todos los saltos, probar con JWT real. Una alternativa previa es Angular en localhost con túnel SSH hacia Spring.

Antes de intervenir, presentar permisos, costo y cambio exacto. Conservar vhost y certificados anteriores y el respaldo DPAPI de CLOUD. Para revertir Nginx, restaurar el vhost previo, validar y recargar solo Nginx. Para revertir CLOUD, restaurar solo la integración y CORS afectados. Si el origen vuelve a HTTP, mantener suspendido el tráfico con JWT. [Integraciones privadas HTTP API](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html)
