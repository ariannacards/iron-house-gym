# Revisión técnica de Iron House Gym

La versión activa está en http://127.0.0.1:8081 y el código actualizado está en la carpeta IronGym-primera-entrega abierta en Visual Studio Code.

## Base de datos y recorrido

La aplicación está conectada a PostgreSQL 16, base `irongym_db`. La prueba del recorrido se ejecutó contra una base separada, `irongym_test`, y revierte sus datos al terminar. No es una interfaz con datos simulados: los registros se guardan mediante JPA y PostgreSQL.

El recorrido comprobado comprende cliente con membresía y entrenador asignado, borrador y publicación de rutina, consulta del cliente, borrador y finalización del entrenamiento, historial y comentario del entrenador. Se comprueban roles, propiedad del registro, membresía vigente y CSRF.

## Organización del código

| Carpeta | Responsabilidad |
|---|---|
| `src/main/java/com/ironhousegym/controller` | Solicitudes HTTP, modelos, navegación y manejo central de errores. |
| `service` | Reglas de negocio, transacciones y coordinación de persistencia. |
| `repository` | Acceso a datos mediante interfaces Spring Data JPA. Cumple la función de capa DAO. |
| `entity` | Entidades persistidas y sus relaciones. |
| `dto` | Datos que reciben los formularios. |
| `validation` | Validación de correo reutilizable en DTO y servicios. |
| `config` | Seguridad, autenticación e inicialización. |
| `src/main/resources/templates` | Vistas Thymeleaf. |
| `src/main/resources/static` | CSS y JavaScript de la interfaz. |
| `src/test/java` | Pruebas de servicios, validadores, vistas, permisos e integración. |

MVC corresponde a modelos/entidades/DTO, vistas Thymeleaf y controladores. Los servicios contienen la lógica principal. Los repositorios Spring Data JPA proporcionan persistencia. En autenticación existe además un puerto explícito `dao/UsuarioDAO`, implementado por `dao/jpa/UsuarioJpaDAO`. `UsuarioDetailsService` depende de ese puerto, y las ocho pruebas `RF01AccesoTddTest` utilizan `UsuarioDAOFalso`, sin base de datos. El resto de módulos conserva repositorios JPA.

## SOLID y TDD: alcance real

Se usan inyección por constructor, interfaces de repositorios, separación por capas y validadores compartidos. Eso ayuda a responsabilidad única, inversión de dependencias y a probar servicios de forma aislada.

**No se afirma cumplimiento completo de SOLID.** `ModulosController` reúne varios módulos y algunos controladores consultan repositorios directamente. `EntrenamientoService` coordina rutinas y sesiones y puede dividirse en servicios específicos. Es una mejora de arquitectura pendiente; el recorrido principal ya está probado.

**Tener pruebas no demuestra TDD de todo el proyecto.** Para el validador de correo nuevo se escribieron y ejecutaron primero pruebas que fallaban por falta de implementación, después se implementó y se comprobó que pasaran. No se debe presentar el desarrollo previo como TDD si no se cuenta con ese historial.

## Validaciones y mensajes

- Correo vacío: «Ingresa tu correo electrónico».
- Sin @: explica qué símbolo falta y muestra un ejemplo.
- Sin nombre antes de @ o sin dominio después: indica la parte incompleta.
- Sin punto/extensión del dominio: sugiere `.com`, `.pe` u `.org`. No obliga a usar `.com`; acepta dominios como `.edu.pe` y el dominio local del administrador.
- Espacios, dos arrobas o puntos/guiones mal ubicados: indica el problema de formato.
- Contraseña vacía, longitud mínima de nueva contraseña y confirmación distinta: mensajes por campo y validación del servidor.
- Correo/documento duplicado, enlaces inválidos, acceso ajeno y errores de persistencia: respuestas comprensibles sin mostrar SQL ni trazas al usuario.

Los mensajes por campo tienen etiquetas accesibles y el registro de clientes conserva la validación por pasos. El acceso con formato correcto y credenciales incorrectas conserva un mensaje general; no identifica públicamente si existe la cuenta o cuál credencial es incorrecta. Validar formato de correo no verifica que la casilla exista ni envía un correo.

## Validación realizada

57 pruebas Java correctas, incluidas 3 de integración real con PostgreSQL; adicionalmente, 18 casos de correo comprobados sobre el helper JavaScript. Se verificaron en el navegador vivo los mensajes de @ faltante, extensión ausente y contraseña vacía. Compilación y empaquetado correctos.

Las pruebas de base de datos se habilitan con el perfil `postgres-tests`; las pruebas normales no necesitan PostgreSQL.

## Lo que sigue pendiente frente a un proyecto completo

- Comprobar cada pantalla, transición y estado contra Figma; no hay certificación de paridad completa.
- Evaluación inicial y programa se guardan dentro de cada rutina, no como módulos independientes reutilizables.
- Resultados de entrenamiento se registran en texto por ejercicio; no hay medición estructurada por serie ni gráficas de progreso.
- Revisión visual completa en móvil y simplificación de los controladores/servicios indicados.
- Recuperación automática de contraseña por correo no implementada; se usa restablecimiento por el administrador.

Estos límites deben describirse con honestidad en la presentación del proyecto.
