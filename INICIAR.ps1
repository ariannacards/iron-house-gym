$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw 'Instala Java 21 y vuelve a ejecutar este archivo.'
}
$gymOriginalPassword = $env:DB_PASSWORD
$gymOriginalAdmin = $env:GYM_ADMIN_PASSWORD
try {
    if (-not $env:DB_URL) { $env:DB_URL = 'jdbc:postgresql://localhost:5432/irongym_db' }
    if (-not $env:DB_USER) { $env:DB_USER = 'postgres' }
    Write-Host "Base de datos: $env:DB_URL | Usuario: $env:DB_USER"
    if (-not $env:DB_PASSWORD) {
        $gymSecure = Read-Host 'Contraseña de PostgreSQL (no se guardará en archivos)' -AsSecureString
        $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $gymSecure).Password
    }
    $gymJar = Join-Path $PSScriptRoot 'target\iron-house-gym-0.0.1-SNAPSHOT.jar'
    if (-not (Test-Path -LiteralPath $gymJar)) {
        $gymMaven = if (Get-Command mvn -ErrorAction SilentlyContinue) { 'mvn' } else { Join-Path $PSScriptRoot 'mvnw.cmd' }
        & $gymMaven -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo compilar el proyecto.' }
        $gymJar = Join-Path $PSScriptRoot 'target\iron-house-gym-0.0.1-SNAPSHOT.jar'
    }
    if (-not $env:PORT) { $env:PORT='8081' }
    Write-Host "Abre http://127.0.0.1:$env:PORT cuando aparezca Started IronHouseGymApplication."
    Write-Host 'Si la base es nueva, Java solicitará la contraseña inicial del administrador.'
    & java -jar $gymJar
} finally {
    $env:DB_PASSWORD = $gymOriginalPassword
    $env:GYM_ADMIN_PASSWORD = $gymOriginalAdmin
}
