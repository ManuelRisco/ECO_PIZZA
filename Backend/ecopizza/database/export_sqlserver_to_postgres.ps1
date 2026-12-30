param(
    [string]$Server = "localhost,1433",
    [string]$Database = "ecopizza_bd",
    [string]$Username = "",
    [string]$Password = "",
    [string]$OutputPath = ""
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptDir "..\..\..")
if ([string]::IsNullOrWhiteSpace($OutputPath)) {
    $OutputPath = Join-Path $scriptDir "02_data_export_supabase.sql"
}

function Read-DotEnvMap([string]$path) {
    $map = @{}
    if (Test-Path $path) {
        Get-Content -LiteralPath $path -Encoding UTF8 | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
            $parts = $_ -split '=', 2
            $map[$parts[0].Trim()] = $parts[1].Trim()
        }
    }
    return $map
}

$rootEnv = Read-DotEnvMap (Join-Path $repoRoot ".env")
$backendEnv = Read-DotEnvMap (Join-Path $repoRoot "Backend\ecopizza\.env")

if ([string]::IsNullOrWhiteSpace($Username)) {
    $Username = if ($env:SQLSERVER_USER) { $env:SQLSERVER_USER }
                elseif ($rootEnv['DB_URL'] -match 'sqlserver' -and $rootEnv['DB_USERNAME']) { $rootEnv['DB_USERNAME'] }
                elseif ($backendEnv['DB_URL'] -match 'sqlserver' -and $backendEnv['DB_USERNAME']) { $backendEnv['DB_USERNAME'] }
                else { "pizzahut_user" }
}

if ([string]::IsNullOrWhiteSpace($Password)) {
    $Password = if ($env:SQLSERVER_PASSWORD) { $env:SQLSERVER_PASSWORD }
                elseif ($rootEnv['DB_URL'] -match 'sqlserver' -and $rootEnv['DB_PASSWORD']) { $rootEnv['DB_PASSWORD'] }
                elseif ($backendEnv['DB_URL'] -match 'sqlserver' -and $backendEnv['DB_PASSWORD']) { $backendEnv['DB_PASSWORD'] }
                else { "" }
}

if ([string]::IsNullOrWhiteSpace($Password)) {
    throw "No se encontró password de SQL Server. Pásalo con -Password o define SQLSERVER_PASSWORD."
}

$connStr = "Server=$Server;Database=$Database;User Id=$Username;Password=$Password;Encrypt=True;TrustServerCertificate=True;"

$tablesInOrder = @(
    "app_settings",
    "reniec_dni_cache",
    "sunat_ruc_cache",
    "users",
    "categories",
    "ingredients",
    "sizes",
    "extras",
    "payment_methods",
    "promotions",
    "addresses",
    "pizzas",
    "pizza_ingredients",
    "favorites",
    "promotion_pizzas",
    "promotion_extras",
    "orders",
    "order_items",
    "order_item_extras",
    "order_tracking",
    "payments",
    "reviews",
    "stock_movements",
    "product_losses",
    "stock_alerts",
    "stock_trigger_events",
    "audit_logs",
    "session_logs",
    "password_reset_tokens"
)

$tablesWithTriggers = @("ingredients", "extras", "sizes", "stock_movements", "orders", "users")

$identityTables = @(
    @{ Table = "addresses"; Column = "id" },
    @{ Table = "audit_logs"; Column = "id" },
    @{ Table = "categories"; Column = "id" },
    @{ Table = "extras"; Column = "id" },
    @{ Table = "ingredients"; Column = "id" },
    @{ Table = "order_item_extras"; Column = "id" },
    @{ Table = "order_items"; Column = "id" },
    @{ Table = "order_tracking"; Column = "id" },
    @{ Table = "orders"; Column = "id" },
    @{ Table = "password_reset_tokens"; Column = "id" },
    @{ Table = "payment_methods"; Column = "id" },
    @{ Table = "payments"; Column = "id" },
    @{ Table = "pizzas"; Column = "id" },
    @{ Table = "product_losses"; Column = "id" },
    @{ Table = "promotions"; Column = "id" },
    @{ Table = "reviews"; Column = "id" },
    @{ Table = "session_logs"; Column = "id" },
    @{ Table = "sizes"; Column = "id" },
    @{ Table = "stock_alerts"; Column = "id" },
    @{ Table = "stock_movements"; Column = "id" },
    @{ Table = "stock_trigger_events"; Column = "id" },
    @{ Table = "users"; Column = "id" }
)

function Format-PgLiteral([object]$val, [string]$dataTypeName) {
    if ($null -eq $val -or $val -is [System.DBNull]) {
        return "NULL"
    }
    if ($val -is [bool]) {
        return $(if ($val) { "TRUE" } else { "FALSE" })
    }
    if ($val -is [byte] -or $val -is [int16] -or $val -is [int32] -or $val -is [int64] -or
        $val -is [decimal] -or $val -is [double] -or $val -is [single]) {
        return [Convert]::ToString($val, [System.Globalization.CultureInfo]::InvariantCulture)
    }
    if ($val -is [datetime]) {
        return "TIMESTAMP '" + $val.ToString("yyyy-MM-dd HH:mm:ss.ffffff", [System.Globalization.CultureInfo]::InvariantCulture) + "'"
    }
    if ($val -is [datetimeoffset]) {
        return "TIMESTAMP '" + $val.LocalDateTime.ToString("yyyy-MM-dd HH:mm:ss.ffffff", [System.Globalization.CultureInfo]::InvariantCulture) + "'"
    }
    $s = [string]$val
    $s = $s.Replace([string][char]0, "")
    $needsEscape = $s.IndexOf("`n") -ge 0 -or $s.IndexOf("`r") -ge 0 -or $s.IndexOf("`t") -ge 0 -or $s.IndexOf("\") -ge 0
    if ($needsEscape) {
        $escaped = $s.Replace("\", "\\").Replace("'", "''").Replace("`r", "\r").Replace("`n", "\n").Replace("`t", "\t")
        return "E'" + $escaped + "'"
    }
    return "'" + $s.Replace("'", "''") + "'"
}

$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("-- =============================================================================")
[void]$sb.AppendLine("-- Exportación automática de datos desde SQL Server ($Database) hacia Supabase PostgreSQL")
[void]$sb.AppendLine("-- Generado: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')")
[void]$sb.AppendLine("-- IMPORTANTE: Archivo generado localmente (ignorado por .gitignore).")
[void]$sb.AppendLine("-- =============================================================================")
[void]$sb.AppendLine("")
[void]$sb.AppendLine("BEGIN;")
[void]$sb.AppendLine("")

foreach ($trigTable in $tablesWithTriggers) {
    [void]$sb.AppendLine("ALTER TABLE public.$trigTable DISABLE TRIGGER USER;")
}
[void]$sb.AppendLine("")

$conn = New-Object System.Data.SqlClient.SqlConnection $connStr
$totalRows = 0
$tableSummaries = New-Object System.Collections.Generic.List[string]

try {
    $conn.Open()

    foreach ($table in $tablesInOrder) {
        $cmd = $conn.CreateCommand()
        $cmd.CommandText = "SELECT * FROM [dbo].[$table]"
        $reader = $cmd.ExecuteReader()

        $fieldCount = $reader.FieldCount
        $colNames = New-Object string[] $fieldCount
        $colTypes = New-Object string[] $fieldCount
        for ($i = 0; $i -lt $fieldCount; $i++) {
            $colNames[$i] = $reader.GetName($i)
            $colTypes[$i] = $reader.GetDataTypeName($i)
        }
        $colList = ($colNames -join ", ")

        $rowCount = 0
        $conflictClause = if ($table -eq "app_settings") {
            "ON CONFLICT (setting_key) DO UPDATE SET setting_value = EXCLUDED.setting_value, description = EXCLUDED.description, updated_at = EXCLUDED.updated_at"
        } else {
            "ON CONFLICT DO NOTHING"
        }

        [void]$sb.AppendLine("-- Tabla: $table")
        while ($reader.Read()) {
            $vals = New-Object string[] $fieldCount
            for ($i = 0; $i -lt $fieldCount; $i++) {
                $raw = $reader.GetValue($i)
                $vals[$i] = Format-PgLiteral $raw $colTypes[$i]
            }
            $valList = ($vals -join ", ")
            [void]$sb.AppendLine("INSERT INTO public.$table ($colList) VALUES ($valList) $conflictClause;")
            $rowCount++
            $totalRows++
        }
        $reader.Close()
        [void]$sb.AppendLine("")
        $tableSummaries.Add("$table`: $rowCount filas")
    }
}
finally {
    if ($conn.State -eq [System.Data.ConnectionState]::Open) {
        $conn.Close()
    }
}

foreach ($trigTable in $tablesWithTriggers) {
    [void]$sb.AppendLine("ALTER TABLE public.$trigTable ENABLE TRIGGER USER;")
}
[void]$sb.AppendLine("")
[void]$sb.AppendLine("-- Sincronizar secuencias IDENTITY con el MAX(id) real")
foreach ($entry in $identityTables) {
    $t = $entry.Table
    $c = $entry.Column
    [void]$sb.AppendLine("SELECT setval(pg_get_serial_sequence('public.$t', '$c'), COALESCE((SELECT MAX($c) FROM public.$t), 1), EXISTS (SELECT 1 FROM public.$t));")
}
[void]$sb.AppendLine("")
[void]$sb.AppendLine("COMMIT;")

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($OutputPath, $sb.ToString(), $utf8NoBom)

Write-Output "Exportación completada: $totalRows filas totales en $($tablesInOrder.Count) tablas."
Write-Output "Archivo generado: $OutputPath"
