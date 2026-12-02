# Costos AWS · Fase 8

Límite preliminar incremental: USD 5. AWS Budgets respondió sin presupuestos visibles. Falta confirmar saldo y temporizador en el panel Learner Lab. El gasto AWS incremental de las operaciones de despliegue realizadas en esta intervención fue cero, porque se mantuvo en prevalidación.

| Concepto | USD/h | USD/día continuo |
|---|---:|---:|
| Frontend t3.small | 0,0209 | 0,5016 |
| Backend actual t3.small | 0,0209 | 0,5016 |
| Backend objetivo t3.large | 0,0835 | 2,0040 |
| Diferencia del backend | 0,0626 | 1,5024 |
| Dos IPv4 públicas | 0,0100 | 0,2400 |
| RDS PostgreSQL db.t4g.micro Single-AZ | 0,0160 | 0,3840 |

EC2 e IPv4 actuales: USD 0,0518/h o USD 1,2432/día, más dos discos gp3 de 8 GiB por aproximadamente USD 1,28/mes en total. Después de la ampliación y con RDS activo, el total fijo horario de cómputo e IP sería USD 0,1304/h. EBS se estima a USD 0,08/GiB-mes y RDS gp3 a USD 0,115/GB-mes, equivalente a USD 2,30/mes para 20 GiB. Los valores EC2 usan la tabla pública Linux de AWS consultada, que muestra una pequeña diferencia respecto a la guía usada en Fase 8.1. [EC2 T3](https://aws.amazon.com/ec2/instance-types/t3/) · [IPv4](https://aws.amazon.com/vpc/pricing/) · [EBS](https://aws.amazon.com/ebs/pricing/) · [RDS us-east-1](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonRDS/current/us-east-1/index.json)

Modelo de ensayo: 8 horas × USD 0,0786/h incrementales por ampliación y RDS = USD 0,63. Si se retienen 20 GiB de RDS durante siete días, agregar alrededor de USD 0,54 en almacenamiento. Subtotal ilustrativo USD 1,17, antes de backups adicionales, transferencia, logs, créditos de CPU y egreso. Las dos IPv4 y los dos EBS ya existentes forman parte de la línea base. Cualquier disco nuevo, ampliación, snapshot o recurso facturable adicional exige recalcular el margen antes de ejecutarlo.

HTTP API: USD 1 por millón de solicitudes en el primer tramo de referencia, aproximadamente USD 0,10 para 100.000 solicitudes. Agregar transferencia por plan y región, CloudWatch por ingesta/retención, tráfico entre AZ si corresponde y snapshots/backups según volumen y retención. EC2 T3 Linux Unlimited cobra USD 0,05/vCPU-h por excedentes facturables. RDS burstable tiene su propia tarifa de excedentes. Medir CPUCreditBalance, CPUSurplusCreditsCharged, tráfico y duración real antes de extrapolar. [HTTP API](https://aws.amazon.com/api-gateway/pricing/) · [EC2 y créditos](https://aws.amazon.com/ec2/pricing/on-demand/) · [RDS PostgreSQL](https://aws.amazon.com/rds/postgresql/pricing/)

Al detener EC2 cesa el cómputo; EBS e IPv4 continúan cobrando. Al detener RDS continúan almacenamiento y copias facturables, y la instancia se reinicia automáticamente tras siete días. El límite de USD 5 es operativo, sujeto a medición y rezago del laboratorio. [Detención RDS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_StopInstance.html)


## Escenario actualizado con EBS de 40 GiB

El gasto actual estimado para las dos t3.small y sus dos IPv4 es USD 0,0518/h, USD 1,2432/día, más USD 1,28/mes por los dos discos de 8 GiB. Estimación continua de USD 39,09 por 730 h con almacenamiento. La alternativa de ampliar backend a t3.large, su EBS a 40 GiB y sumar RDS de 20 GiB tiene USD 0,1304/h de cómputo e IPv4, USD 3,1296/día y USD 101,33 por 730 h con almacenamiento. El incremento continuo estimado es USD 62,24 por mes. Para ocho horas de cómputo incremental y siete días de retención de almacenamiento adicional, el subtotal modelado es USD 1,75. Transferencia, snapshots, CPU excedente, logs, solicitudes de Gateway y componentes de entrada privada se calculan aparte. El límite preliminar de USD 5 requiere saldo confirmado, fechas y apagado autorizado y seguro. No se recomienda detener EC2 mientras StartInstances siga denegado. Esta intervención sumó USD 0 de aprovisionamiento. [Tarifas EC2 T3](https://aws.amazon.com/ec2/instance-types/t3/) · [EBS](https://aws.amazon.com/ebs/pricing/) · [API Gateway](https://aws.amazon.com/api-gateway/pricing/)

## Autorización EBS condicionada

El usuario autorizó ampliar el volumen gp3 del backend de 8 a 40 GiB tras verificar fondos, tiempo y permisos. Estimación: USD 2,56/mes de incremento, equivalente a USD 0,64/mes en 8 GiB y USD 3,20/mes en 40 GiB para el volumen del backend. Budgets respondió null, sin revelar saldo ni tiempo restante del Learner Lab. El permiso efectivo se confirmó con DryRunOperation. El volumen conserva 8 GiB y el costo incremental de aprovisionamiento de esta intervención es USD 0. [Precio EBS](https://aws.amazon.com/ebs/pricing/)
