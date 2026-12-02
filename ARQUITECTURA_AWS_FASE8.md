# Arquitectura AWS · Fase 8

## Estado observado

    Navegador ── HTTP 200 ──> Front-Inventario t3.small
    Navegador ── HTTPS ────> CLOUD HTTP API (JWT en POST productos)
                                  │
                                  └── HTTP ──> Elastic IP de Backend-Inventario t3.small

El certificado al acceder por HTTPS a la IP frontend no pasó la validación de confianza. La asociación de los recursos AWS quedó verificada. Las versiones y componentes dentro de las EC2 quedaron sin verificar por el bloqueo SSH.

## Diseño pendiente

    Angular / Entra ID ── HTTPS ──> CLOUD ── ingreso seguro ──> Spring Boot
                                                                     │
                                     RDS privado <── PostgreSQL TLS ─┤
                                                                     ├── 3 Kafka + 3 ZooKeeper
                                                                     └── 2 RabbitMQ

Kafka UI y administración RabbitMQ por loopback y túnel. Kafka y ZooKeeper conservarán IDs únicos, volúmenes y listeners internos. Los dos tópicos tendrán tres particiones, RF3, minISR2, siete días y política delete. Los tres grupos de negocio permanecerán independientes. Todos los brokers, ZooKeeper y RabbitMQ previstos comparten un host. RDS Single-AZ y el backend modular no acreditan alta disponibilidad física ni microservicios independientes. Persisten las limitaciones de colas clásicas y publicación post-commit sin outbox.

Presupuesto inicial de RAM para validar en el host: Kafka 3 × 768 MiB, ZooKeeper 3 × 320 MiB, RabbitMQ 2 × 640 MiB, Kafka UI 384 MiB y Spring 1024 MiB. Total de límites propuestos 5952 MiB. Reservar el resto para SO, Docker, memoria nativa y caché. Arrancar por bloques y comprobar RSS, page cache, disco y créditos CPU. Los 8 GiB del disco raíz existente hacen imprescindible medir espacio y datos antes de elegir el diseño de almacenamiento.


## Revalidación de arquitectura y alternativas

El estado real conserva las dos EC2, dos RabbitMQ anteriores, Spring anterior con rechazo de la cuenta guest inexistente y CLOUD con validación JWT por HTTPS en su entrada e integración HTTP al origen. El despliegue objetivo con RDS, tres ZooKeeper, tres brokers, Kafka UI y Spring actualizado sigue pendiente. El Compose efectivo suma 6.540 MiB, con margen nominal de 1.652 MiB sobre 8 GiB. El modelo de disco suma 34,6 GiB con retención y margen, por lo que se recomienda 40 GiB para el ensayo. Pendiente validar en AWS por etapas.

Mientras se resuelve Academy, la alternativa A permite demostrar EP5 en local y conservar los recursos AWS como evidencia parcial de EP6. Para la ejecución cloud integral, solicitar primero al instructor la alternativa C, que puede definir capacidad y permisos del laboratorio. La alternativa B exige autorización adicional y presupuesto propio para una EC2 privada de mensajería. Una EC2 por sí sola sigue siendo un único dominio de fallo.
