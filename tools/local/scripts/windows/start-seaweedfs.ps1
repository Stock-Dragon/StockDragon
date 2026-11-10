$ErrorActionPreference = "Stop"
Set-Location "$PSScriptRoot\..\..\docker\seaweedfs"
docker compose -f seaweedfs-compose.yml up -d