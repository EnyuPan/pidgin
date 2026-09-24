$ErrorActionPreference = "Stop"

$GitLabUrl = "https://git.uwaterloo.ca"
$DefaultImage = "alpine:latest"
$InstallDir = "C:\GitLab-Runner"
$RunnerExe = Join-Path $InstallDir "gitlab-runner.exe"

Write-Host ""
Write-Host "====================================="
Write-Host "      Pidgin GitLab Runner Setup"
Write-Host "====================================="
Write-Host ""

# ------------------------------------------------------------
# Require Administrator
# ------------------------------------------------------------

$CurrentUser = [Security.Principal.WindowsIdentity]::GetCurrent()
$Principal = New-Object Security.Principal.WindowsPrincipal($CurrentUser)

if (-not $Principal.IsInRole(
    [Security.Principal.WindowsBuiltInRole]::Administrator
)) {
    Write-Host "ERROR: Run PowerShell as Administrator."
    exit 1
}

# ------------------------------------------------------------
# Check Docker
# ------------------------------------------------------------

$Docker = Get-Command docker -ErrorAction SilentlyContinue

if (-not $Docker) {
    Write-Host "ERROR: Docker could not be found."
    Write-Host ""
    Write-Host "Install Docker Desktop first:"
    Write-Host "https://www.docker.com/products/docker-desktop/"
    Write-Host ""
    Write-Host "Then start Docker Desktop and run this script again."
    exit 1
}

Write-Host "Checking Docker..."

try {
    docker info | Out-Null
}
catch {
    Write-Host ""
    Write-Host "ERROR: Docker Desktop is installed but Docker is not running."
    Write-Host "Start Docker Desktop and wait for it to finish starting."
    exit 1
}

if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "ERROR: Docker Desktop is not ready."
    Write-Host "Start Docker Desktop and try again."
    exit 1
}

Write-Host "Docker is running."

# ------------------------------------------------------------
# Detect architecture
# ------------------------------------------------------------

$Arch = $env:PROCESSOR_ARCHITECTURE

if ($Arch -eq "ARM64") {
    $RunnerArch = "arm64"
}
else {
    $RunnerArch = "amd64"
}

# ------------------------------------------------------------
# Install GitLab Runner
# ------------------------------------------------------------

if (-not (Test-Path $InstallDir)) {
    Write-Host "Creating $InstallDir..."
    New-Item -ItemType Directory -Path $InstallDir | Out-Null
}

if (-not (Test-Path $RunnerExe)) {
    Write-Host "Downloading GitLab Runner..."

    $RunnerUrl = `
        "https://s3.dualstack.us-east-1.amazonaws.com/gitlab-runner-downloads/latest/binaries/gitlab-runner-windows-$RunnerArch.exe"

    Invoke-WebRequest `
        -Uri $RunnerUrl `
        -OutFile $RunnerExe

    Write-Host "GitLab Runner installed."
}
else {
    Write-Host "GitLab Runner is already installed."
}

# ------------------------------------------------------------
# Ask for authentication token
# ------------------------------------------------------------

Write-Host ""

$SecureToken = Read-Host `
    "Paste the Pidgin runner token (glrt-...)" `
    -AsSecureString

$TokenPtr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($SecureToken)

try {
    $RunnerToken = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($TokenPtr)
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($TokenPtr)
}

if (-not $RunnerToken.StartsWith("glrt-")) {
    Write-Host "ERROR: That does not look like a GitLab runner authentication token."
    exit 1
}

$RunnerName = "pidgin-$env:USERNAME-$env:COMPUTERNAME"

Write-Host ""
Write-Host "Registering:"
Write-Host "  $RunnerName"
Write-Host ""

# ------------------------------------------------------------
# Register
# ------------------------------------------------------------

& $RunnerExe register `
    --non-interactive `
    --url $GitLabUrl `
    --token $RunnerToken `
    --executor "docker" `
    --docker-image $DefaultImage

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: GitLab Runner registration failed."
    exit 1
}

$RunnerToken = $null
$SecureToken = $null

# ------------------------------------------------------------
# Install/start Windows service
# ------------------------------------------------------------

Write-Host ""
Write-Host "Installing GitLab Runner service..."

$Service = Get-Service gitlab-runner -ErrorAction SilentlyContinue

if (-not $Service) {
    & $RunnerExe install

    if ($LASTEXITCODE -ne 0) {
        Write-Host "ERROR: Could not install GitLab Runner service."
        exit 1
    }
}

& $RunnerExe start

Write-Host ""
Write-Host "====================================="
Write-Host "       Pidgin Runner Ready"
Write-Host "====================================="
Write-Host ""

Write-Host "Docker:"
docker --version

Write-Host ""
Write-Host "GitLab Runner:"
& $RunnerExe --version

Write-Host ""
Write-Host "Setup complete."
Write-Host "Your computer can now accept Pidgin CI jobs while Docker Desktop is running."
