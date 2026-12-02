# Guía Completa de Pruebas en Postman
## Sistema de Gestión de Inventario (Cloud Native & Microsoft Entra ID)

Esta guía detalla el paso a paso para ejecutar las pruebas de la API RESTful en **Postman**, obtener el Token Bearer de Microsoft Entra ID (Azure AD), y todos los códigos HTTP de respuesta esperados para tu presentación.

---

## 🚀 Método Rápido: Colección Lista para Importar

Hemos creado el archivo listo para importar en Postman:
📁 **[Retail_Inventory_API.postman_collection.json](Retail_Inventory_API.postman_collection.json)**

1. Abre **Postman**.
2. Haz clic en el botón superior **Import**.
3. Arrastra y suelta el archivo `Retail_Inventory_API.postman_collection.json`.
4. En las variables de la colección encontrarás:
   - `BASE_URL`: `http://localhost:8080/api/v1` en local. Configura el dominio HTTPS autorizado cuando exista el despliegue cloud.
   - `BEARER_TOKEN`: Déjalo vacío en la colección. Si necesitas un JWT, mantenlo en un entorno privado temporal.

---

## 🔑 1. ¿Cómo Obtener el Bearer Token para Postman?

El backend está protegido con **OAuth 2.0 / JWT**. Usa autorización interactiva con PKCE si el registro Entra aprobado permite la URI de retorno de Postman. Solicita el scope de la API y usa el access token de ese recurso. La validación de Fase 7 usó la sesión local del administrador.

### Método manual local
1. Abre tu aplicación Angular en el navegador en `http://localhost:4200/` para desarrollo local.
2. Haz clic en **Iniciar Sesión (Azure AD)** e ingresa tus credenciales institucionales de DuocUC.
3. Presiona **F12** para abrir las *Herramientas de Desarrollador* (DevTools).
4. Ve a la pestaña **Red (Network)**.
5. Filtra por `Fetch/XHR` y haz clic en cualquier petición (por ejemplo `products` o `categories`).
6. En la pestaña **Encabezados (Headers)** > **Encabezados de solicitud (Request Headers)**, busca la cabecera:
   ```text
   Authorization: Bearer eyJ0eXAiOiJKV1QiLCJhbGciOiJSUzI1NiIs...
   ```
7. Copia todo el texto que comienza después de la palabra `Bearer ` (la cadena `eyJ...`).
8. En Postman:
   - En tu petición o en la Colección, ve a la pestaña **Authorization**.
   - Selecciona **Type**: `Bearer Token`.
   - Pega el token en el campo **Token**.

Usa tu propia sesión de prueba, evita exportar el entorno con el token y elimínalo al terminar. Las pruebas cloud autenticadas requieren HTTPS validado en todos los saltos.

---

## 📋 2. Catálogo de Endpoints, Cuerpos y Códigos HTTP

### A. Módulo de Categorías (`/api/v1/categories`)

#### 1. Listar todas las Categorías
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/categories`
* **Código Esperado:** `200 OK`
* **Descripción:** Retorna el listado completo de categorías en formato JSON.

#### 2. Obtener Categoría por ID
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/categories/1`
* **Código Esperado:** `200 OK`
* **Descripción:** Retorna los datos de la categoría con ID 1.

#### 3. Crear Nueva Categoría
* **Método:** `POST`
* **URL:** `{{BASE_URL}}/categories`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "name": "Iluminación y Energía",
    "description": "Generadores de emergencia, paneles solares portátiles y linternas de alta potencia"
  }
  ```
* **Código Esperado:** `201 Created`
* **Descripción:** Requiere rol `ROLE_Admin` o permisos de creación. Retorna la categoría creada con su ID asignado.

#### 4. Actualizar Categoría
* **Método:** `PUT`
* **URL:** `{{BASE_URL}}/categories/1`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "name": "Puntos de Venta (POS) y Cajas",
    "description": "Terminales táctiles actualizadas, escáneres láser e impresoras térmicas de alto rendimiento"
  }
  ```
* **Código Esperado:** `200 OK`

#### 5. Eliminar Categoría
* **Método:** `DELETE`
* **URL:** `{{BASE_URL}}/categories/10`
* **Código Esperado:** `204 No Content`
* **Descripción:** Elimina la categoría especificada. No retorna cuerpo.

---

### B. Módulo de Productos (`/api/v1/products`)

#### 1. Listar Todos los Productos
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/products`
* **Código Esperado:** `200 OK`

#### 2. Filtrar Productos por Categoría
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/products?categoryId=1`
* **Código Esperado:** `200 OK`

#### 3. Buscar Productos por Texto
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/products?search=POS`
* **Código Esperado:** `200 OK`

#### 4. Obtener Producto por ID
* **Método:** `GET`
* **URL:** `{{BASE_URL}}/products/1`
* **Código Esperado:** `200 OK`

#### 5. Crear Nuevo Producto
* **Método:** `POST`
* **URL:** `{{BASE_URL}}/products`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "sku": "POS-NEW-99",
    "name": "Terminal POS Inteligente Android 12",
    "description": "Terminal portátil inalámbrico con impresora térmica integrada de 58mm y conectividad 4G/Wi-Fi",
    "price": 189990.00,
    "stock": 15,
    "categoryId": 1
  }
  ```
* **Código Esperado:** `201 Created`

#### 6. Actualizar Producto Existente
* **Método:** `PUT`
* **URL:** `{{BASE_URL}}/products/1`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "sku": "POS-1001",
    "name": "Terminal Táctil All-in-One 15.6\" Pro",
    "description": "Pantalla táctil capacitiva True-Flat, Intel Celeron J4125 16GB RAM, SSD 256GB, base de aluminio reforzado",
    "price": 499990.00,
    "stock": 20,
    "categoryId": 1
  }
  ```
* **Código Esperado:** `200 OK`

#### 7. Eliminar Producto
* **Método:** `DELETE`
* **URL:** `{{BASE_URL}}/products/29`
* **Código Esperado:** `204 No Content`

---

### C. Módulo Administrador de RabbitMQ (`/api/v1/admin/rabbitmq`)
Usa un JWT con rol `Admin` o `ADMIN`, o con el scope delegado `OT.Admin`. Ejecuta los ejemplos de mutación en un entorno descartable. Crea primero los exchanges demo referenciados. Las consultas de colas continúan disponibles para recursos de negocio.

#### 1. Crear Cola Dinámica con Dead Letter Exchange (DLX)
* **Método:** `POST`
* **URL:** `{{BASE_URL}}/admin/rabbitmq/queues`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "name": "demo.pedidos.queue",
    "durable": true,
    "exclusive": false,
    "autoDelete": false,
    "deadLetterExchange": "demo.pedidos.exchange",
    "deadLetterRoutingKey": "demo.dead"
  }
  ```
* **Código Esperado:** `201 Created`
* **Respuesta:**
  ```json
  {
    "message": "Cola declarada exitosamente",
    "queue": "demo.pedidos.queue"
  }
  ```

#### 2. Eliminar Cola Dinámica
* **Método:** `DELETE`
* **URL:** `{{BASE_URL}}/admin/rabbitmq/queues/demo.pedidos.queue?confirm=demo.pedidos.queue`
* **Código Esperado:** `204 No Content`

#### 3. Crear Exchange Dinámico
* **Método:** `POST`
* **URL:** `{{BASE_URL}}/admin/rabbitmq/exchanges`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "name": "demo.pedidos.exchange",
    "type": "TOPIC",
    "durable": true,
    "autoDelete": false
  }
  ```
* **Código Esperado:** `201 Created`

#### 4. Eliminar Exchange Dinámico
* **Método:** `DELETE`
* **URL:** `{{BASE_URL}}/admin/rabbitmq/exchanges/demo.pedidos.exchange?confirm=demo.pedidos.exchange`
* **Código Esperado:** `204 No Content`

#### 5. Declarar Binding Dinámico
* **Método:** `POST`
* **URL:** `{{BASE_URL}}/admin/rabbitmq/bindings`
* **Headers:** `Content-Type: application/json`
* **Body (raw JSON):**
  ```json
  {
    "queueName": "demo.pedidos.queue",
    "exchangeName": "demo.pedidos.exchange",
    "routingKey": "pedidos.#"
  }
  ```
* **Código Esperado:** `201 Created`

La purga usa `POST /queues/demo.pedidos.queue/purge?confirm=demo.pedidos.queue` y devuelve 200. Para retirar un binding usa `DELETE /bindings?confirm=demo.pedidos.queue` con el mismo cuerpo de creación. Devuelve 204. La confirmación ausente o distinta devuelve 400. Las mutaciones sobre recursos de negocio, internos o declarados por la aplicación devuelven 403 cuando la solicitud es válida. Un binding o un DLX demo solo puede referenciar recursos demo permitidos.

---

### D. Administración Kafka

En la carpeta **Kafka Admin** de la colección, usa `KAFKA_LOCAL_BASE_URL` con la URL de un backend de prueba, `INVENTARIO_KAFKA_ENABLED=true` y un JWT local con rol explícito `Admin` o `ADMIN`. Las peticiones heredan la autenticación de la colección. Guarda el JWT en una variable local y evita exportarlo.

1. Ejecuta **Listar tópicos**, **Detalle de tópico de negocio** y **Listar grupos**. Espera 200. Para **Detalle de grupo**, configura `KAFKA_GROUP_ID` con un grupo registrado. Un grupo ausente devuelve 404.
2. En un clúster descartable, ejecuta **Crear tópico demo** (201), **Cambiar configuración demo** (204) y **Aumentar particiones demo** (204). Repite el aumento sin cambiar el total para comprobar 409. Intenta cambiar un tópico de negocio para comprobar 403.
3. Los ejemplos de creación y ampliación usan 3 y 4 particiones, respectivamente. El ejemplo EP6 pide RF 3. Si se usa un clúster de pruebas más pequeño, adapta el RF a su número de brokers. Un RF superior devuelve 400. La eliminación demo requiere la bandera de borrado y `confirm` igual al nombre.
4. Verifica 401 sin JWT, 403 con JWT sin rol administrativo explícito y 200 con el rol correcto. Ante 503 o 504, vuelve a consultar el recurso antes de repetir una mutación.

La [guía Kafka](IMPLEMENTACION_HISTORIAL_KAFKA.md#api-de-administración) incluye los ejemplos JSON, la interpretación de lag parcial e indeterminado y el procedimiento futuro de reasignación.

## 🛡️ 3. Códigos de Estado HTTP para la Presentación (Respuestas de la API)

Para tu presentación, los evaluadores suelen exigir demostrar tanto el **camino feliz (Happy Path)** como el **manejo de excepciones y seguridad**:

| Código HTTP | Nombre Estándar | ¿Cuándo ocurre en el Proyecto? | Ejemplo de Prueba en Postman |
| :--- | :--- | :--- | :--- |
| **`200 OK`** | Exitoso | Consultas `GET` exitosas o actualizaciones `PUT`. | `GET /api/v1/products` |
| **`201 Created`** | Creado | Registro exitoso de producto o categoría con `POST`. | `POST /api/v1/products` |
| **`204 No Content`** | Sin Contenido | Eliminación exitosa de un recurso con `DELETE`. | `DELETE /api/v1/products/29` |
| **`400 Bad Request`** | Petición Inválida | Fallo de validación Jakarta (`@NotBlank`, precio `<= 0`, stock negativo). | `POST /api/v1/products` con `price: -100` |
| **`401 Unauthorized`** | No Autorizado | Petición sin cabecera `Authorization`, token ausente, expirado o con firma inválida. | `GET /api/v1/products` seleccionando *No Auth* |
| **`403 Forbidden`** | Prohibido | Usuario autenticado pero que carece del rol `ROLE_Admin` para operaciones de escritura. | `POST /api/v1/products` con usuario sin rol |
| **`404 Not Found`** | No Encontrado | Solicitud de un ID de producto o categoría inexistente. | `GET /api/v1/products/99999` |


### Validación Fase 7

Usa `http://localhost:8080/api/v1` únicamente después de comprobar que el backend publicado pertenece al entorno temporal Fase 7. Emplea un inicio de sesión Entra interactivo autorizado para las comprobaciones reales, sin copiar tokens a evidencias ni exportar entornos con credenciales. Prueba inventario con un SKU sintético y reserva los cambios administrativos para recursos `demo.*` del Kafka o RabbitMQ temporal. Guarda únicamente método, ruta, código HTTP y un resumen de la respuesta. Consulta [Evidencias de Fase 7](EVIDENCIAS_FASE7.md) para distinguir pruebas de navegador, CLI y pruebas automatizadas.
