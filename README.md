# Iron House Gym

Sistema Java 21 y PostgreSQL 16 con cuatro roles. No incluye cuentas, contraseñas ni datos preinstalados.

Este repositorio contiene el sistema completo: backend Spring Boot/Spring Security, servicios, repositorios JPA, entidades, vistas Thymeleaf, CSS, JavaScript y pruebas. Las pantallas utilizan PostgreSQL; no es una maqueta HTML.

Para empezar: instala las herramientas, compila, crea una base vacía, ejecuta el alta segura del primer Administrador y abre el sistema. Después, Administración crea el personal y los planes; Recepción registra a los clientes. Sigue los pasos en ese orden.

## Instalación rápida

Realiza estos pasos solo en una **base nueva y vacía**. No uses la base del gimnasio ni una base de pruebas que ya tenga datos.

### 1. Instalar las herramientas

- Instala [Java JDK 21](https://adoptium.net/temurin/releases/?version=21). Se necesita el JDK para compilar; después, el servidor y la herramienta de Administrador funcionan con un JRE 21.
- Instala [PostgreSQL 16](https://www.postgresql.org/download/) y agrega sus herramientas a PATH. En Windows, incluye psql, createuser y createdb; en Linux, instala también el cliente PostgreSQL.
- Comprueba: java -version, javac -version y psql --version.

### 2. Compilar el proyecto

Abre una terminal dentro de esta carpeta:

| Windows PowerShell | Linux |
|---|---|
| .\mvnw.cmd clean package | sh ./mvnw clean package |

El resultado es target/iron-house-gym.jar. Maven descarga sus dependencias; necesita Internet.

### 3. Crear la base vacía

Ejecuta estos comandos en una terminal con las herramientas PostgreSQL disponibles. Solicitan las claves de forma interactiva; elige claves nuevas y guárdalas de forma privada.

~~~text
createuser -h 127.0.0.1 -U postgres -W -P --no-superuser --no-createdb --no-createrole ihg_owner
createuser -h 127.0.0.1 -U postgres -W -P --no-superuser --no-createdb --no-createrole ihg_app
createdb -h 127.0.0.1 -U postgres -W --owner=ihg_owner --template=template0 ihg_gym
psql -X -h 127.0.0.1 -U ihg_owner -W -d ihg_gym -v ON_ERROR_STOP=1 -f database/01_estructura.sql
~~~

Son nombres de ejemplo, no cuentas preinstaladas. Si existen, detente: no los borres ni reconstruyas la base. En Linux, si tu instalación solo permite autenticar al DBA por socket, pide al responsable que cree los dos roles y la base con estos mismos privilegios.

Genera una marca única y aplica permisos:

Windows PowerShell:
~~~powershell
$marca = 'IRON_GYM_INSTALL_' + [guid]::NewGuid().ToString('N')
psql -X -h 127.0.0.1 -U ihg_owner -W -d ihg_gym -v ON_ERROR_STOP=1 -v app_role=ihg_app -v "marca=$marca" -f database/02_permisos.sql
~~~

Linux:
~~~sh
marca="IRON_GYM_INSTALL_$(od -An -N16 -tx1 /dev/urandom | tr -d ' \n')"
psql -X -h 127.0.0.1 -U ihg_owner -W -d ihg_gym -v ON_ERROR_STOP=1 -v app_role=ihg_app -v "marca=$marca" -f database/02_permisos.sql
~~~

Conserva esa marca en la configuración del siguiente paso. El esquema contiene 14 tablas y cero cuentas.

### 4. Crear el primer Administrador

Copia config/bootstrap.properties.example **fuera del repositorio**, a una carpeta privada. Completa jdbc.url, jdbc.user e instalacion.marca con la base nueva, ihg_app y la marca anterior. El archivo no debe contener contraseñas.

Ejecuta una sola vez desde una terminal interactiva:

Windows:
~~~powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\crear-primer-admin.ps1 -Configuracion "C:\ConfiguracionPrivada\bootstrap.properties" -Salida "C:\ConfiguracionPrivada\admin-temporal.txt"
~~~

Linux:
~~~sh
sh tools/crear-primer-admin.sh /ruta/privada/bootstrap.properties /ruta/privada/admin-temporal.txt
~~~

La carpeta de salida debe existir. La herramienta pide nombre, correo y clave de ihg_app, sin mostrar esa clave. Genera una contraseña temporal aleatoria y la guarda en un **archivo nuevo, con acceso solo para el usuario que ejecuta el comando**. No la imprime en los logs. Abre ese archivo de forma privada y entrégala por un canal seguro; retíralo cuando se haya completado el cambio.

La herramienta está compilada dentro del JAR: no ejecuta archivos fuente ni necesita javac en el servidor. Comprueba la base y su marca, exige un rol limitado y rechaza bases con cualquier cuenta existente. No es una ruta web ni se ejecuta al iniciar Spring.

La temporal se escribe, sincroniza y cierra antes de confirmar el alta. Si falla la escritura, se revierte la creación del Administrador y su auditoría. Si se pierde la conexión durante el commit, se conserva el archivo privado completo: consulta el estado de la cuenta antes de reintentar; no se restablecen claves ni se sobrescribe la salida.

### 5. Iniciar el servidor

Windows:
~~~powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\iniciar.ps1 -Url jdbc:postgresql://127.0.0.1:5432/ihg_gym -Usuario ihg_app
~~~

Linux, desde Bash:
~~~sh
export SPRING_PROFILES_ACTIVE=instalacion
export DB_JDBC_URL=jdbc:postgresql://127.0.0.1:5432/ihg_gym
export DB_USERNAME=ihg_app
export PORT=8080
read -r -s -p 'Clave de ihg_app: ' DB_PASSWORD; printf '\n'
export DB_PASSWORD
java -Duser.timezone=America/Lima -jar target/iron-house-gym.jar
unset DB_PASSWORD
~~~

Abre http://127.0.0.1:8080/login. Para cerrar el servidor de esa terminal, pulsa Ctrl+C. No detengas otros procesos ni PostgreSQL compartido.

### 6. Utilizar los cuatro roles

1. **Administrador:** entra con la temporal y cámbiala obligatoriamente. En Usuarios, crea Recepción y Entrenador y entrega sus temporales de forma privada.
2. **Administrador:** crea un tipo de membresía válido.
3. **Recepción:** cambia su temporal; registra al Cliente con DNI de ocho dígitos, nacimiento no futuro, celular de nueve dígitos que comience con 9, correo único, plan, entrenador activo y fecha de inicio hoy o posterior. La edad se muestra automáticamente.
4. **Cliente:** cambia su temporal; consulta sus datos y su membresía.
5. **Entrenador:** cambia su temporal; consulta al Cliente asignado y prepara su evaluación y rutina.
6. Comprueba cerrar sesión y los permisos de cada rol. No reutilices las credenciales temporales después del cambio.

## Primer Administrador en contenedor o hosting

Usa el mismo JAR compilado, con **JRE 21**, mediante una operación de instalación separada. No cambies el ENTRYPOINT normal del servicio web ni habilites una ruta HTTP.

Comando interactivo dentro del contenedor (con terminal TTY y archivos privados montados):
~~~sh
java -Duser.timezone=America/Lima -Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador -cp /app/iron-house-gym.jar org.springframework.boot.loader.launch.PropertiesLauncher /run/private/bootstrap.properties /run/private/admin-temporal.txt
~~~

No requiere bash, javac, jar, extracción de bibliotecas ni el archivo fuente. Si se ejecuta como usuario 10001 del Dockerfile, la carpeta privada debe permitirle crear el archivo; no la hagas pública. Recupera el archivo mediante un canal privado y no lo incluyas en la imagen.

Si el hosting no ofrece TTY, ejecuta un **job manual de una sola vez**, con estos secretos y valores externos:
- DB_PASSWORD: clave del rol limitado, mediante el gestor de secretos.
- IHG_BOOTSTRAP_NOMBRE e IHG_BOOTSTRAP_CORREO: datos autorizados del primer Administrador.
- IHG_BOOTSTRAP_SALIDA: ruta nueva en un volumen privado accesible solo al job/operador.
- Configuración de base y marca en un archivo privado montado; nunca en la imagen.

~~~sh
java -Duser.timezone=America/Lima -Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador -cp /app/iron-house-gym.jar org.springframework.boot.loader.launch.PropertiesLauncher --no-interactivo /run/private/bootstrap.properties
~~~

No escribas secretos en el comando, logs o Git. El archivo de salida se crea con POSIX 0600 o ACL exclusiva en Windows; si el sistema no admite permisos privados, la operación se rechaza. No se sobrescribe un archivo existente. Retira los secretos y el job tras el primer acceso. Si el proveedor no permite recuperar una salida privada, **no uses logs como alternativa**: realiza esta operación desde una terminal administrativa autorizada con acceso TLS a la base.

La ruta de conexión de producción exige TLS de PostgreSQL. No uses una base de laboratorio ni el usuario propietario. La repetición de este comando rechaza crear o restablecer cuentas.

## Referencia avanzada


Claves nuevas: mínimo 10 caracteres, sin espacios; rechazo de claves débiles, sin composición obligatoria. Temporales de 20 caracteres, BCrypt y bloqueo de tres intentos por cinco minutos. Las claves anteriores no se modifican.

Por defecto se ejecutan las pruebas Java que no requieren PostgreSQL. El grupo `database` escribe fixtures y **no se ejecuta sobre la base del aplicativo**. Para repetirlo se necesita una base desechable `ihg_test_*`, usuario limitado `ihg_test_*`, esquema y fixture histórico definido por `BajasIntegracionTest`, además de las variables `TEST_DB_JDBC_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`. No se salta esa precondición ni se incluye un volcado de datos del equipo de desarrollo. Preparar la suite con el procedimiento opcional de `tools/preparar-suite.py`; después: `mvnw.cmd -Dgroups=database -Dtest.excludedGroups=none test`. No publicar salidas de pruebas: pueden contener tokens o datos de fixtures.

Para esa preparación opcional se requiere Python 3 estándar, JDK 21 y `psql` en PATH. El DBA crea previamente una base **vacía** como `ihg_test_gym`, un propietario sin superusuario y un rol de ejecución distinto `ihg_test_app`, ambos con claves nuevas solicitadas de forma interactiva. Configurar `TEST_DB_NAME=ihg_test_gym`, `TEST_DB_HOST=127.0.0.1`, `TEST_DB_PORT=5432`, `TEST_DBA_USER=<propietario>` y `TEST_DB_USERNAME=ihg_test_app`; ejecutar `python tools/preparar-suite.py`. El script solicita oculta la clave del propietario, rechaza bases que ya tengan tablas, instala el esquema y únicamente las siete filas históricas inactivas necesarias antes de colocar los disparadores exactos. No restablece ni elimina datos. Luego configurar `TEST_DB_JDBC_URL=jdbc:postgresql://127.0.0.1:5432/ihg_test_gym` y `TEST_DB_PASSWORD` con la clave del rol de ejecución fuera de Git. Usar una carpeta temporal de trabajo con `src/main/resources` y `docs/etapa2` a `docs/etapa10` para las salidas de los casos HTTP, pasando `-Dgym.test.workingDirectory=<carpeta temporal>` a Maven. La base de pruebas nunca se utiliza como instalación del gimnasio.


## Docker y hosting

El Dockerfile compila con Java 21 y ejecuta el JAR con usuario sin privilegios. El build ejecuta Java; ejecutar también las pruebas JavaScript antes. Ejemplo: `docker build -t iron-house-gym .`. La ejecución del contenedor requiere PostgreSQL y los secretos externos; no se inicia una base ni se inserta un Administrador al arrancar.

En Railway o Render configurar `SPRING_PROFILES_ACTIVE=produccion`, `DB_JDBC_URL`, `DB_USERNAME`, `DB_PASSWORD` y el puerto del servicio. El perfil escucha en `0.0.0.0` y lee `PORT`, requiere cookies Secure, HttpOnly, SameSite=Lax, HTTPS y `sslmode=require` o `verify-full` en JDBC. Preferir verificación completa con el certificado CA oficial del proveedor; suministrar `sslrootcert` como archivo de configuración autorizado, sin incrustar claves. No pegar una URL con usuario/contraseña ni un `DATABASE_URL` sin convertirla a JDBC y separar credenciales.

Usar el proxy HTTPS administrado, que debe sobrescribir los encabezados Forwarded. No exponer directamente el puerto de la aplicación a tráfico no confiable: la estrategia de encabezados presupone ese proxy. Crear explícitamente una base vacía y ejecutar SQL/alta inicial antes del primer uso. Los inicializadores heredados están desactivados y su perfil no está autorizado por la guardia.

Referencias oficiales: [Railway, Spring Boot](https://railway.com/guides/java), [Render, Java](https://render.com/hosting/java), [Render, Docker](https://render.com/docs/docker). La configuración está preparada; el Dockerfile y los servicios remotos requieren validación en un motor y cuentas autorizadas. No se presenta una compilación local como un despliegue comprobado.

Para respaldos, usar `pg_dump -Fc --no-owner --no-privileges` con clave solicitada y guardar el archivo en almacenamiento privado, nunca en Git. Verificar `pg_restore --list` y restaurar exclusivamente en otro destino vacío autorizado, sin `--clean`. No usar una restauración para modificar cuentas existentes.


## Datos administrativos del Cliente

Recepción registra fecha de nacimiento y celular en el paso 01 y los revisa en el paso 03. Ambos son obligatorios para altas nuevas. La edad se calcula con America/Lima y no se almacena. No se recopila Dirección.

En registros anteriores, los datos no informados quedan NULL y se muestran como «No registrado». Recepción puede completarlos desde Editar datos. Omitirlos o dejarlos vacíos conserva los valores existentes; no se inventan fechas ni teléfonos. No se cambia la contraseña ni las relaciones del Cliente. La auditoría identifica los campos modificados sin guardar sus valores privados. El Cliente ve sus propios datos; el Entrenador no recibe celular ni fecha de nacimiento.

### Instalación nueva y actualización controlada
- Una instalación vacía usa database/01_estructura.sql, que incluye las dos columnas, y después database/02_permisos.sql.
- Para una base existente, detener nuevas escrituras de esa instalación, generar/verificar un respaldo y comprobar su identidad. Aplicar manualmente database/03_datos_cliente.sql con el propietario sobre la **copia autorizada**; no se ejecuta automáticamente al arrancar.
- La migración agrega usuarios.fecha_nacimiento DATE y usuarios.celular VARCHAR(9), ambos nullable y sin valores por defecto. Agrega un CHECK de formato del celular, sin índice de unicidad: no se exigió un celular distinto por cuenta.
- No se altera ninguna fila ni se crea una edad almacenada. La fecha no futura depende de validación Java y del formulario; no de un CHECK dependiente del reloj.
- El script incremental rechaza los nombres de bases protegidas del laboratorio. No lo adaptes para ejecutarlo en una base original. Después del SQL, iniciar este JAR con ddl-auto=validate y sql.init.mode=never.
- La nueva entidad requiere ambas columnas. No sustituir el JAR de una instalación sin preparar antes su esquema; nunca usar ddl-auto=update para resolverlo.

Trazabilidad de este cambio: RF14/CU14 (alta), RF16/CU16 (edición autorizada), RF17/CU17 (ficha), RF03/CU03 (perfil propio) y RF28/CU28 (privacidad). La decisión actual elimina Dirección del alcance de estos datos, sin renumerar los requisitos ni modificar otras reglas.
