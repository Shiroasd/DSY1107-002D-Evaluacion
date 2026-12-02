# Operación, recuperación y costos residuales

Los identificadores, direcciones y rutas operativas se muestran como ejemplos. Confirmar los valores reales mediante el inventario privado antes de ejecutar comandos.

La ejecución se detuvo antes de modificar AWS. Ambas EC2 se mantuvieron running y no se generaron recursos de esta intervención para retirar. La recuperación actual consiste en preservar el servicio existente y resolver el acceso.

Cuando el propietario corrija la ACL de las claves existentes y valide el usuario remoto, usar SSH con verificación estricta del host. Ejemplos PowerShell, con la cuenta ec2-user que se intentó en la línea base y debe confirmarse en el backend:

    ssh -o StrictHostKeyChecking=yes -i "$env:USERPROFILE/Downloads/<clave-frontend.pem>" ec2-user@192.0.2.20
    ssh -o StrictHostKeyChecking=yes -i "$env:USERPROFILE/Downloads/<clave-backend.pem>" ec2-user@192.0.2.10

Tras el despliegue, si Kafka UI se publica solo en loopback:18085 y RabbitMQ Management solo en loopback:15672, el acceso sería:

    ssh -N -o StrictHostKeyChecking=yes -i "$env:USERPROFILE/Downloads/<clave-backend.pem>" -L 18085:127.0.0.1:18085 -L 15672:127.0.0.1:15672 ec2-user@192.0.2.10

En el directorio del proyecto cloud, usar el mismo identificador de proyecto, archivo Compose y entorno aprobados. Los ejemplos se limitan a una futura configuración que conserve los nombres de servicio previstos:

    docker compose ps
    docker compose logs --since 15m backend
    docker compose stop backend
    docker compose start backend

Para recuperar el entorno completo, iniciar primero RDS, esperar available, iniciar la EC2 si estuviera detenida y comprobar sus checks. Luego iniciar ZooKeeper, esperar quorum, iniciar Kafka, RabbitMQ, Kafka UI y el backend. Reconectar el frontend y verificar HTTPS/JWT. Detener en orden inverso para conservar datos. No usar down -v.

Comandos RDS para una instancia existente cuya titularidad e ID se verifiquen:

    aws rds stop-db-instance --db-instance-identifier <ID-RDS-verificado> --region us-east-1
    aws rds start-db-instance --db-instance-identifier <ID-RDS-verificado> --region us-east-1
    aws rds wait db-instance-available --db-instance-identifier <ID-RDS-verificado> --region us-east-1

RDS se reinicia automáticamente tras siete días detenido y mantiene cargos por almacenamiento y copias facturables. EBS e IPv4 se cobran mientras estén asignados, incluso con EC2 detenida. Preservar instancias, EIP, volúmenes, datos y API. [Detención RDS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_StopInstance.html)


## Operación mientras sigan los bloqueos

No detener ninguna EC2 mientras su permiso de recuperación siga denegado. Consultar estado del Spring anterior por SSH con systemctl show inventory-backend -p ActiveState -p NRestarts y journalctl -u inventory-backend --since "-10 min". Revisar logs solo en consola privada. El reinicio de inventario y el rollback del drop-in requieren la autorización específica documentada. Kafka UI seguirá por túnel a localhost:18085 cuando exista; para RabbitMQ Management usar túnel a 127.0.0.1:15672 en backend. No usar el acceso público actual al panel. RDS sigue sin provisionar. No hay recursos AWS nuevos que retirar.
