$ErrorActionPreference = "Stop"

$ProjectRoot = Resolve-Path (Join-Path $PSScriptRoot "..")

if (-not $env:SPRING_PROFILES_ACTIVE) {
    $env:SPRING_PROFILES_ACTIVE = "local"
}
if (-not $env:DB_HOST) {
    $env:DB_HOST = "localhost"
}
if (-not $env:DB_PORT) {
    $env:DB_PORT = "5432"
}
if (-not $env:DB_NAME) {
    $env:DB_NAME = "ikal_ops"
}
if (-not $env:DB_USER) {
    $env:DB_USER = "ikal"
}
if (-not $env:DB_PASSWORD) {
    $env:DB_PASSWORD = "ikal_dev_password"
}
if (-not $env:OIDC_ISSUER_URI) {
    $env:OIDC_ISSUER_URI = "http://localhost:18080/realms/ikal-local"
}
if (-not $env:OIDC_AUDIENCE) {
    $env:OIDC_AUDIENCE = "ikal-ops-api"
}
if (-not $env:REDIS_HOST) {
    $env:REDIS_HOST = "localhost"
}
if (-not $env:REDIS_PORT) {
    $env:REDIS_PORT = "6379"
}

function Invoke-FromProjectRoot {
    param(
        [Parameter(Mandatory = $true)]
        [scriptblock] $Command
    )

    Push-Location $ProjectRoot
    try {
        & $Command
    } finally {
        Pop-Location
    }
}

function Assert-DockerAvailable {
    $previousErrorActionPreference = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        docker info *> $null
        if ($LASTEXITCODE -ne 0) {
            throw "Docker is not available. Start Docker Desktop or Docker Engine, then rerun the local pipeline."
        }
    } finally {
        $ErrorActionPreference = $previousErrorActionPreference
    }
}

function Assert-RedisAvailable {
    param(
        [string] $ContainerName = "ikal-ops-redis",
        [int] $TimeoutMinutes = 2
    )

    $deadline = (Get-Date).AddMinutes($TimeoutMinutes)
    do {
        docker exec $ContainerName redis-cli ping 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) {
            return
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    throw "Redis did not become ready before the timeout. Expected PONG from $ContainerName on $env:REDIS_HOST`:$env:REDIS_PORT."
}

function Assert-LastCommandSucceeded {
    param(
        [Parameter(Mandatory = $true)]
        [string] $Message
    )

    if ($LASTEXITCODE -ne 0) {
        throw $Message
    }
}

function Start-LocalContainerOrComposeService {
    param(
        [Parameter(Mandatory = $true)]
        [string] $ContainerName,
        [Parameter(Mandatory = $true)]
        [string] $ServiceName
    )

    $existingContainer = docker ps -a --format "{{.Names}}" | Where-Object { $_ -eq $ContainerName } | Select-Object -First 1
    if ($existingContainer) {
        docker start $ContainerName | Out-Null
        Assert-LastCommandSucceeded "Failed to start existing local container '$ContainerName'."
        return
    }

    docker compose up -d $ServiceName
    Assert-LastCommandSucceeded "Failed to start Docker Compose service '$ServiceName'."
}

function Start-LocalPostgresAndRedis {
    Assert-DockerAvailable
    Start-LocalContainerOrComposeService -ContainerName "ikal-ops-postgres" -ServiceName "postgres"
    Start-LocalContainerOrComposeService -ContainerName "ikal-ops-redis" -ServiceName "redis"
}

function Assert-SpringBootStarts {
    param(
        [int] $Port = 18081,
        [int] $TimeoutMinutes = 2
    )

    $projectPath = $ProjectRoot.ToString()
    $jar = Get-ChildItem (Join-Path $projectPath "target\ikal-ops-backend-*.jar") |
        Where-Object { $_.Name -notlike "*-original*" } |
        Select-Object -First 1
    if (-not $jar) {
        throw "Spring Boot jar was not found. Run '.\mvnw.cmd package' before verifying local startup."
    }

    $javaExe = if ($env:JAVA_HOME) {
        Join-Path $env:JAVA_HOME "bin\java.exe"
    } else {
        (Get-Command java -ErrorAction Stop).Source
    }

    $startInfo = New-Object System.Diagnostics.ProcessStartInfo
    $startInfo.FileName = $javaExe
    $startInfo.WorkingDirectory = $projectPath
    $startInfo.UseShellExecute = $false
    $startInfo.CreateNoWindow = $true
    if ($env:SPRING_PROFILES_ACTIVE) {
        $startInfo.EnvironmentVariables["SPRING_PROFILES_ACTIVE"] = $env:SPRING_PROFILES_ACTIVE
    }
    $startInfo.Arguments = "-jar `"$($jar.FullName)`" --server.port=$Port"

    $process = [System.Diagnostics.Process]::Start($startInfo)

    try {
        $deadline = (Get-Date).AddMinutes($TimeoutMinutes)
        do {
            $client = New-Object System.Net.Sockets.TcpClient
            try {
                $client.Connect("127.0.0.1", $Port)
                if ($client.Connected) {
                    $client.Close()
                    return
                }
            } catch {
                # Server is still starting.
            }

            if ($process.HasExited) {
                throw "Spring Boot exited before becoming ready on port $Port (exit code $($process.ExitCode))."
            }

            Start-Sleep -Seconds 2
        } while ((Get-Date) -lt $deadline)

        throw "Spring Boot did not become ready on port $Port before the timeout."
    } finally {
        if (-not $process.HasExited) {
            Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
        }
    }
}
