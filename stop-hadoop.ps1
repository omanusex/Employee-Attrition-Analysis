# stop-hadoop.ps1
# Stops the Hadoop containers. The files in HDFS are kept for next time.
# To delete everything (including HDFS files) use:  docker compose down

Set-Location $PSScriptRoot
docker compose stop
Write-Host "Hadoop stopped." -ForegroundColor Green
