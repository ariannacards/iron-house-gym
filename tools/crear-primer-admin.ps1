param(
 [Parameter(Mandatory=$true)][string]$Configuracion,
 [Parameter(Mandatory=$true)][string]$Salida,
 [string]$Jar,
 [switch]$NoInteractivo
)
$ErrorActionPreference='Stop'
if (!$Jar) { $Jar=Join-Path (Split-Path $PSScriptRoot -Parent) 'target/iron-house-gym.jar' }
$jarActual=(Resolve-Path -LiteralPath $Jar).Path
$config=(Resolve-Path -LiteralPath $Configuracion).Path
if ($NoInteractivo) {
 $salidaAnterior=$env:IHG_BOOTSTRAP_SALIDA
 try {
  $env:IHG_BOOTSTRAP_SALIDA=$Salida
  & java '-Duser.timezone=America/Lima' '-Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador' '-cp' $jarActual 'org.springframework.boot.loader.launch.PropertiesLauncher' '--no-interactivo' $config
 } finally { $env:IHG_BOOTSTRAP_SALIDA=$salidaAnterior }
} else {
 & java '-Duser.timezone=America/Lima' '-Dloader.main=com.ironhousegym.instalacion.BootstrapAdministrador' '-cp' $jarActual 'org.springframework.boot.loader.launch.PropertiesLauncher' $config $Salida
}
if ($LASTEXITCODE -ne 0) { throw 'No se completó el alta inicial. No se restablecen cuentas existentes.' }
