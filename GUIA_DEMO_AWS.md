# Demostración AWS · guion pendiente

Demo cloud bloqueada en 8.2. La evidencia local histórica conserva 63 Maven, 6 frontend y 13 REST manuales. Separar resultados históricos, regresión nueva y ejecución AWS.

1. Mostrar ambas EC2, tipo e IDs, EIP y EBS. Mostrar RDS privado y conectividad TLS desde la EC2 backend.
2. Mostrar quorum ZooKeeper, brokers, RF3, minISR2, grupos e ISR. Acceder a Kafka UI por túnel y comprobar dos nodos RabbitMQ y la política de colas.
3. Iniciar sesión real Entra como administrador en el origen válido. Crear un SKU exclusivo con stock 12 y ejecutar 12→17→5→2. Correlacionar cuatro movimientos, cuatro eventos analíticos, alerta con umbral 3 y persistencia RDS.
4. Probar JWT ausente/inválido, identidad sin rol si está disponible, administrador y CORS. Usar recursos demo para operaciones REST administrativas, rebalanceo y fallos de broker, ZooKeeper y RabbitMQ DLQ. Registrar estado antes y después de cada recuperación.
5. Medir los hitos HTTP, publicación, consumo, persistencia, consulta y primera visualización Angular. Guardar solo metadatos y resultados sanos para compartir.

Capturas pendientes: panel Learner Lab con saldo y temporizador; instancia backend antes/después con checks, EIP y EBS; RDS Connectivity & security con Publicly accessible = No; Kafka UI con ISR y grupos; estado RabbitMQ; frontend autenticado con SKU demo y alerta; ruta e integración HTTPS de CLOUD. Excluir credenciales y datos personales.


## Distinción entre demostración local y cloud

En esta continuación, Maven 63/63, frontend 6/6, TypeScript y ambos builds son regresiones locales. CLOUD devolvió 401 para JWT ausente e inválido. El preflight CORS no autorizó el origen público probado. No se envió JWT real ni se ejecutó la secuencia de stock en AWS. Para la captura de saldo y tiempo, abrir AWS Academy Learner Lab y encuadrar solo el indicador de presupuesto disponible y el temporizador. Para la captura futura de Entra y frontend, mostrar la URL HTTPS, el rol visible y la secuencia del SKU demo sin incluir credenciales o almacenamiento del navegador.
