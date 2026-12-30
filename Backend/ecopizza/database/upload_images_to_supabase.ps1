param(
    [string]$SupabaseUrl = $env:SUPABASE_URL,
    [string]$ServiceRoleKey = $env:SUPABASE_SERVICE_ROLE_KEY,
    [string]$Bucket = $(if ($env:SUPABASE_STORAGE_BUCKET) { $env:SUPABASE_STORAGE_BUCKET } else { "ecopizza-uploads" }),
    [string]$UploadsDir = ""
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Resolve-Path (Join-Path $scriptDir "..")
if ([string]::IsNullOrWhiteSpace($UploadsDir)) {
    $UploadsDir = Join-Path $backendDir "uploads"
}

if ([string]::IsNullOrWhiteSpace($SupabaseUrl) -or [string]::IsNullOrWhiteSpace($ServiceRoleKey)) {
    throw "Define -SupabaseUrl y -ServiceRoleKey (o las variables SUPABASE_URL y SUPABASE_SERVICE_ROLE_KEY) antes de ejecutar."
}

$baseUrl = $SupabaseUrl.Trim().TrimEnd('/')
$bucketName = $Bucket.Trim()

function Get-MimeType([string]$ext) {
    switch ($ext.ToLowerInvariant()) {
        ".png"  { return "image/png" }
        ".webp" { return "image/webp" }
        ".gif"  { return "image/gif" }
        default { return "image/jpeg" }
    }
}

$trimmedKey = $ServiceRoleKey.Trim()
$authHeaders = @{ apikey = $trimmedKey }
if (-not $trimmedKey.StartsWith("sb_secret_")) {
    $authHeaders["Authorization"] = "Bearer $trimmedKey"
}

# Intentar crear el bucket como público (ignorar si ya existe)
try {
    $createBody = @{ id = $bucketName; name = $bucketName; public = $true } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$baseUrl/storage/v1/bucket" `
        -Headers $authHeaders `
        -ContentType "application/json" -Body $createBody | Out-Null
    Write-Output "Bucket público '$bucketName' creado."
} catch {
    Write-Output "Bucket '$bucketName' ya existe o se usará el existente."
}

$files = Get-ChildItem -Path $UploadsDir -Recurse -File
$uploaded = 0
foreach ($file in $files) {
    $relativePath = $file.FullName.Substring($UploadsDir.Length).TrimStart('\', '/').Replace('\', '/')
    $mime = Get-MimeType $file.Extension
    $targetUrl = "$baseUrl/storage/v1/object/$bucketName/$relativePath"

    $uploadHeaders = $authHeaders.Clone()
    $uploadHeaders["x-upsert"] = "true"

    $bytes = [System.IO.File]::ReadAllBytes($file.FullName)
    Invoke-RestMethod -Method Post -Uri $targetUrl `
        -Headers $uploadHeaders `
        -ContentType $mime -Body $bytes | Out-Null

    $uploaded++
}

$publicPrefix = "$baseUrl/storage/v1/object/public/$bucketName/"
Write-Output "Subidos $uploaded archivos a '$bucketName'."
Write-Output ""
Write-Output "-- Ejecuta estas 2 sentencias en Supabase SQL Editor para actualizar rutas en BD:"
Write-Output "UPDATE public.pizzas SET imageUrl = REPLACE(imageUrl, '/uploads/', '$publicPrefix') WHERE imageUrl LIKE '/uploads/%';"
Write-Output "UPDATE public.extras SET imageUrl = REPLACE(imageUrl, '/uploads/', '$publicPrefix') WHERE imageUrl LIKE '/uploads/%';"
