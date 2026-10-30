# Entrenador y Cliente
## Abrir
La actualización usa http://127.0.0.1:8081. Inicia sesión con tus cuentas habituales. No se cambiaron sus contraseñas.
## Recorrido de demostración
1. Recepción registra un cliente con una membresía vigente y asigna un entrenador activo.
2. Entrenador entra a **Mis clientes** y selecciona **Planificar**.
3. Completa título, objetivo, evaluación inicial y programa. Agrega ejercicios con nombre, series, repeticiones y descanso. Puede guardar un borrador y volver a editarlo, o publicarlo.
4. Cliente entra a **Mis rutinas**, consulta sus ejercicios y pulsa **Registrar entrenamiento**.
5. Registra fecha, resultados y observaciones. Puede guardar borrador, continuar desde **Mi historial** y completar la sesión.
6. Entrenador abre **Seguimiento**, consulta las sesiones completadas y guarda un comentario. El cliente lo ve en el detalle de su historial.
7. Cliente consulta **Mi membresía**. Cada rol tiene acceso a **Mi perfil** y cambio de contraseña.
## Reglas
- El entrenador solo planifica para clientes activos con membresías vigentes asignadas a él.
- Cada cliente ve exclusivamente sus rutinas publicadas, sesiones y membresías.
- Rutinas publicadas y entrenamientos completados se conservan sin edición; los borradores pueden continuarse.
- Los borradores del cliente no aparecen en el seguimiento del entrenador.
- Los resultados del entrenamiento se registran como texto por ejercicio; no se añadieron gráficas ni cálculos de progreso.
- Evaluación y programa se guardan dentro de la rutina. No son módulos independientes de evaluaciones o programas reutilizables.
## Pruebas
49 pruebas pasaron, incluidas 3 pruebas de integración reales con PostgreSQL en irongym_test. Las pruebas de integración revierten sus datos al terminar; no utilizan los registros de irongym_db.
Se verificaron borradores, publicación, registro, historial, comentarios, permisos por rol, restricciones por propietario y CSRF.
Las pantallas siguen el estilo existente; no se afirma equivalencia completa con todas las pantallas y estados del Figma.
