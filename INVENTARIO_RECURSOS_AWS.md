# Inventario AWS · línea base de Fase 8

Los identificadores, direcciones y rutas operativas se muestran como ejemplos. Confirmar los valores reales mediante el inventario privado antes de ejecutar comandos.

2 de diciembre de 2026. STS voclabs, us-east-1. Ambas EC2 running, comprobaciones System, Instance y Attached EBS en ok. VPC <VPC_INVENTARIO>, subred <SUBNET_INVENTARIO>, AZ us-east-1d, arquitectura x86_64.

| Recurso | Front-Inventario | Backend-Inventario |
|---|---|---|
| Instancia | <INSTANCE_FRONTEND> | <INSTANCE_BACKEND> |
| Tipo observado | t3.small | t3.small |
| Interfaz | <ENI_FRONTEND> | <ENI_BACKEND> |
| Elastic IP | 192.0.2.20 | 192.0.2.10 |
| Allocation | <EIP_ALLOC_FRONTEND> | <EIP_ALLOC_BACKEND> |
| Asociación | <EIP_ASSOC_FRONTEND> | <EIP_ASSOC_BACKEND> |
| Security Group | Front_SG / <SG_FRONTEND> | Back_SG / <SG_BACKEND> |
| EBS raíz | <VOLUME_FRONTEND> | <VOLUME_BACKEND> |
| Perfil IAM | LabInstanceProfile | Sin perfil |
| SSM | Online, Amazon Linux 2023 | Sin registro visible |
| Modo CPU | Unlimited | Unlimited |

Cada SG apareció asociado solo a la ENI indicada. Ambos tienen egreso IPv4 abierto. Front_SG permite TCP 22, 80 y 443 desde cualquier IPv4. Back_SG permite TCP 22, 80, 443, 8080, 8081 y 15672 desde cualquier IPv4. Son reglas preexistentes. El inventario de procesos y su alcance efectivo permanece pendiente.

Cada disco es gp3 de 8 GiB, 3000 IOPS, 125 MiB/s, sin cifrado, en /dev/xvda, con DeleteOnTermination=true. El espacio libre, los montajes y los respaldos en el SO quedaron sin verificar.

CLOUD, ID <API_CLOUD>, HTTP API. Stage $default con despliegue automático. Ruta POST /api/v1/products con autorizador JWT. Integración <INTEGRACION_ORIGEN>, INTERNET, destino con la Elastic IP de Backend-Inventario por HTTP. Frontend HTTP 200 vía IP y HTTPS con cadena de certificación no confiable. En la raíz del Gateway, HTTPS validado con HTTP 404. Sin RDS existente. La oferta confirma t3.large en us-east-1d y PostgreSQL 16 en db.t4g.micro, gp3 desde 20 GiB.

## Inventario complementario de frontend y Gateway

SSM Run Command acreditó Amazon Linux 2023.12.20260909, x86_64, 2 CPU, 1.909 MiB RAM, 1.611 MiB disponibles y 1.023 MiB swap sin uso durante la muestra. Partición XFS raíz de 8 GiB con 4,5 GiB libres. Docker no estaba disponible en PATH. Nginx 1.30.4 nativo sirve /usr/share/nginx/html y escucha en 80 y 443. server_name es un comodín. El certificado de la IP tiene sujeto y emisor iguales y no pasó la validación de confianza. Backend sin SSM operativo.

CLOUD tiene CORS con autorización y content-type, métodos GET/POST/OPTIONS, credenciales desactivadas, maxAge 3600 y origen configurado https://192.0.2.20/ con barra final. El preflight real devolvió 204 sin Access-Control-Allow-Origin para el origen del frontend sin barra y para un origen de control ajeno. El navegador no puede usar esa ruta con el origen probado. El stage carece de logs de acceso, métricas detalladas y overrides de rutas.


## Revalidación de recursos existentes

Front-Inventario y Backend-Inventario siguen running, con los mismos IDs, t3.small, ENI, EIP asignadas, EBS raíz y SG de la tabla. Ambos EBS siguen gp3 de 8 GiB, 3.000 IOPS, 125 MiB/s y sin cifrado. En la muestra SSH, backend XFS tenía 4,0 GiB libres y aproximadamente 1.063 MiB de RAM disponibles. RabbitMQ respondió en ambos nodos. RDS sin instancias visibles. CLOUD e integración <INTEGRACION_ORIGEN> siguen presentes. Ninguno se modificó en esta intervención.

## Prevalidación EBS · 8 a 40 GiB

Backend-Inventario <INSTANCE_BACKEND> sigue running en t3.small. Su volumen <VOLUME_BACKEND> sigue adjunto, in-use, gp3 de 8 GiB, 3.000 IOPS, 125 MiB/s y sin cifrar. AWS lo presenta como /dev/xvda. En el host, el disco NVMe observado tenía serial <SERIAL_VOLUME_BACKEND> y raíz /dev/nvme0n1p1 en XFS. Las particiones 127 y 128 se preservaron. df mostró 4,0 GiB usados y 4,0 GiB libres. El EBS del frontend <VOLUME_FRONTEND> sigue adjunto en 8 GiB. Ambas Elastic IP y Security Groups conservan los IDs de la línea base.
