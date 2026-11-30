# Simula o DNS do domínio pedal-de-bairro.test apontando para 127.0.0.1.
# Execute em um PowerShell aberto como Administrador:
#   powershell -ExecutionPolicy Bypass -File scripts\configurar-hosts.ps1
# Para desfazer:
#   powershell -ExecutionPolicy Bypass -File scripts\configurar-hosts.ps1 -Remover

param([switch]$Remover)

$hosts = "$env:SystemRoot\System32\drivers\etc\hosts"
$linhas = @(
    "127.0.0.1 pedal-de-bairro.test # Projeto 2 - Pedal de Bairro",
    "127.0.0.1 www.pedal-de-bairro.test # Projeto 2 - Pedal de Bairro"
)

$principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    Write-Error "Abra o PowerShell como Administrador para editar $hosts."
    exit 1
}

$atual = Get-Content $hosts
if ($Remover) {
    $atual | Where-Object { $_ -notmatch "Projeto 2 - Pedal de Bairro" } | Set-Content $hosts -Encoding ascii
    Write-Output "Entradas removidas de $hosts."
} else {
    foreach ($l in $linhas) {
        if ($atual -notcontains $l) { Add-Content $hosts $l -Encoding ascii }
    }
    Write-Output "Entradas adicionadas em ${hosts}:"
    $linhas | ForEach-Object { Write-Output "  $_" }
}

ipconfig /flushdns | Out-Null
