#!/bin/sh
set -eu
modo=interactivo
if [ "$#" -gt 0 ] && [ "$1" = "--no-interactivo" ]; then modo=automatico; shift; fi
if [ "$#" -lt 2 ] || [ "$#" -gt 3 ]; then
 echo "Uso: $0 configuracion.properties salida-privada.txt [aplicacion.jar]" >&2
 exit 2
fi
base=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
if [ "$#" -eq 3 ]; then jar="$3"; else jar="$base/target/iron-house-gym.jar"; fi
if [ "$modo" = automatico ]; then
 export IHG_BOOTSTRAP_SALIDA="$2"
 exec java -Duser.timezone=America/Lima -Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador -cp "$jar" org.springframework.boot.loader.launch.PropertiesLauncher --no-interactivo "$1"
fi
exec java -Duser.timezone=America/Lima -Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador -cp "$jar" org.springframework.boot.loader.launch.PropertiesLauncher "$1" "$2"
