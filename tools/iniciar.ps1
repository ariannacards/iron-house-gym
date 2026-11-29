param([Parameter(Mandatory=$true)][string]$Url,[Parameter(Mandatory=$true)][string]$Usuario,[ValidateSet('instalacion','produccion')][string]$Perfil='instalacion',[int]$Puerto=8080)
$ErrorActionPreference='Stop'
$jar=Join-Path (Split-Path $PSScriptRoot -Parent) 'target\iron-house-gym.jar'
if (!(Test-Path -LiteralPath $jar)) { throw 'Compila primero con Maven Wrapper.' }
$secreto=Read-Host 'Contraseña PostgreSQL del rol limitado (oculta)' -AsSecureString
$ptr=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($secreto)
try {
 $env:DB_JDBC_URL=$Url; $env:DB_USERNAME=$Usuario; $env:DB_PASSWORD=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
 $env:SPRING_PROFILES_ACTIVE=$Perfil; $env:PORT=$Puerto.ToString()
 & java '-Duser.timezone=America/Lima' '-jar' $jar
 if ($LASTEXITCODE -ne 0) { throw 'El proceso terminó con error; revisar configuración privada.' }
} finally { Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue; [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $secreto.Dispose() }
