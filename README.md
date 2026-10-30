# Iron House Gym

Sistema de seguimiento del entrenamiento y aprobación de bajas de membresía. APF3 Grupo 3.

## Requisitos y ejecución

Java 21, PostgreSQL 16 y Maven (o el wrapper incluido). Crea `irongym_db` y abre esta carpeta en Visual Studio Code.

```powershell
.\mvnw.cmd test
.\mvnw.cmd -DskipTests package
powershell -NoProfile -ExecutionPolicy Bypass -File .\INICIAR.ps1
```

El inicio solicita la contraseña de PostgreSQL sin guardarla. Abre la dirección que imprime la terminal, normalmente http://127.0.0.1:8081. `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT` y `SERVER_ADDRESS` permiten configurar la ejecución.

En una base nueva, el administrador inicial usa `admin@ironhousegym.local` y la contraseña elegida en la consola; también puede configurarse `GYM_ADMIN_PASSWORD`. Se exige cambiar la contraseña temporal en el primer acceso.

## Organización del código

| Carpeta | Responsabilidad |
|---|---|
| `controller` | Solicitudes HTTP, navegación y modelos de vista. |
| `service` | Reglas de negocio y transacciones. |
| `dao` y `dao/jpa` | Puerto de usuarios y adaptador de autenticación hacia JPA. |
| `repository` | Consultas y persistencia Spring Data JPA. |
| `entity` | Entidades y relaciones de PostgreSQL. |
| `dto` y `validation` | Formularios y validaciones reutilizables. |
| `config` | Autenticación, autorización y configuración inicial. |
| `resources/templates` | Vistas Thymeleaf. |
| `resources/static` | CSS y JavaScript. |
| `src/test/java` | Pruebas de servicios, seguridad, validaciones e integración. |
| `database` | Esquema SQL sin datos personales. |
| `docs/apf3` | Informe del avance y anexos de trazabilidad. |

Los paquetes Java se encuentran bajo `src/main/java/com/ironhousegym`. La separación MVC y de persistencia está implementada; el cumplimiento completo de SOLID sigue siendo una mejora, descrita en `ARQUITECTURA-Y-VALIDACIONES.md`.

## Recorrido por roles

1. Administrador crea personal, entrenadores y tipos de membresía.
2. Recepción registra al cliente con membresía y entrenador.
3. Entrenador prepara y publica la rutina del cliente.
4. Cliente consulta su rutina y registra su sesión de entrenamiento.
5. Entrenador revisa el historial y agrega observaciones.
6. Recepción registra la solicitud de baja y Administrador aprueba o rechaza.

## Pruebas

`mvn test` ejecuta las pruebas que no requieren PostgreSQL. Las pruebas etiquetadas `database` necesitan una base separada `irongym_test` y se habilitan así:

```powershell
$env:GYM_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/irongym_test'
$env:GYM_TEST_DB_USER = 'postgres'
# Configura GYM_TEST_DB_PASSWORD y DB_PASSWORD en tu sesión, sin subirlas a GitHub.
.\mvnw.cmd -Ppostgres-tests test
```

Última ejecución integral registrada: 57 pruebas, 0 fallos y 0 errores. Incluye 8 casos RF01 con DAO falso. Las fichas propuestas de los otros RF no equivalen a casos individualmente ejecutados.

## Alcance pendiente

La revisión clasifica 33 RF funcionales, 15 parciales y 2 pendientes. Aún faltan, entre otros, resultados estructurados por ejercicio, resumen gráfico de progreso y calendario mensual. No se ha certificado paridad completa con Figma. Consulta el informe APF3 y su matriz de alcance.

No se incluyen contraseñas, `.env`, ejecutables JAR, registros de clientes ni anexos confidenciales de hardware.
