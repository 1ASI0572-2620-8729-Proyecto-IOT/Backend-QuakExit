# TerraGuard QuakExit

Backend Spring Boot para monitoreo y evacuacion sismica.

## Requisitos

- Java 25.0.1
- Maven 3.9.16 o compatible
- MySQL compatible con conexiones SSL (por ejemplo, Aiven for MySQL).

El proyecto usa Java 25 y Spring Boot 3.5.6.



Verifica las versiones:

```powershell
java -version
mvn -version
```

Maven debe mostrar Java 25.0.1.

## Ejecutar la aplicacion

### Variables de entorno

En Render configura estas variables:

```text
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:mysql://HOST:PUERTO/defaultdb?sslMode=REQUIRED
DB_USER=avnadmin
DB_PASSWORD=tu-password-de-aiven
JWT_SECRET=secreto-base64-largo-y-aleatorio
ADMIN_EMAIL=admin@tu-dominio.com
ADMIN_PASSWORD=tu-password-del-administrador
ADMIN_FULL_NAME=QuakExit Administrator
CORS_ALLOWED_ORIGINS=https://tu-frontend.netlify.app
FLYWAY_ENABLED=true
```

`DB_URL` debe usar el host, puerto y base de datos que entrega Aiven. No uses `localhost` en Render. `JWT_SECRET` debe ser una cadena Base64 válida porque la aplicación la decodifica al iniciar.

Desde la carpeta raiz del proyecto:

```powershell
mvn spring-boot:run
```

La aplicacion inicia en:

```text
http://localhost:8080
```

Para detenerla, presiona `Ctrl+C` en la terminal donde se esta ejecutando.

## Swagger / OpenAPI

Interfaz Swagger UI:

```text
http://localhost:8080/swagger-ui.html
```

Especificacion OpenAPI:

```text
http://localhost:8080/v3/api-docs
```

La especificacion OpenAPI debe responder con HTTP 200 cuando la aplicacion este activa.

El endpoint publico de salud es `GET /health` y responde `{"status":"UP"}`. Swagger UI (`/swagger-ui/index.html`) y OpenAPI (`/v3/api-docs`) son accesibles sin token.

## Suscripciones y pagos

Endpoints protegidos con JWT:

```text
GET  /api/v1/subscriptions/plans
GET  /api/v1/subscriptions/current
GET  /api/v1/subscriptions/features
POST /api/v1/subscriptions/checkout
POST /api/v1/subscriptions/simulate-payment
POST /api/v1/subscriptions/cancel
POST /api/v1/subscriptions/renew
POST /api/v1/subscriptions/webhook
```

`POST /api/v1/subscriptions/checkout` crea una orden `PENDING_PAYMENT`. No recibe ni almacena datos de tarjetas. Para desarrollo, habilita `PAYMENT_SIMULATION_ENABLED=true` y confirma la orden con:

```json
{
	"orderId": "order-123",
	"result": "APPROVED"
}
```

En produccion `PAYMENT_SIMULATION_ENABLED` debe permanecer en `false`. El esquema completo se crea con las migraciones Flyway de `V1__create_core_schema.sql` a `V6__add_device_commands.sql`; el despliegue debe ejecutar Flyway (`FLYWAY_ENABLED=true`).

## Simulacro físico de emergencia

Con el dispositivo actualizado con el código de [firmware.md](./firmware.md), el usuario autenticado puede encolar una prueba de cinco segundos para uno de sus dispositivos:

```text
POST /api/v1/devices/{deviceId}/emergency-test
Authorization: Bearer <JWT>
```

La placa consulta los comandos pendientes en `GET /api/v1/internal/devices/{deviceCode}/commands/next` y confirma el resultado con `POST /api/v1/internal/devices/{deviceCode}/commands/{commandId}/complete`. Durante la prueba, el firmware enciende la luz blanca, activa el relé y hace sonar la sirena en pulsos; al terminar, vuelve al estado normal. Una orden que no se recoja en 30 segundos caduca. Ambos endpoints de comunicación también requieren el JWT del propietario del dispositivo.

## Ejecutar como JAR

Compila el proyecto:

```powershell
mvn clean package
```

Ejecuta el artefacto generado:

```powershell
java -jar target\quakexit-0.0.1-SNAPSHOT.jar
```

## Ejecutar pruebas

```powershell
mvn clean test
```

Para verificar tambien el empaquetado:

```powershell
mvn clean verify -Djacoco.skip=false
```

