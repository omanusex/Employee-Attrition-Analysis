# start-hadoop.ps1
# Starts the Hadoop cluster (HDFS + YARN) in Docker and checks that it is ready.
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\start-hadoop.ps1

Set-Location $PSScriptRoot

Write-Host "`n[1/4] Starting the Hadoop containers..." -ForegroundColor Cyan
docker compose up -d
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: docker compose failed. Make sure Docker Desktop is running." -ForegroundColor Red
    exit 1
}

Write-Host "`n[2/4] Waiting for HDFS (NameNode) to leave safe mode..." -ForegroundColor Cyan
$hdfsReady = $false
for ($i = 1; $i -le 40; $i++) {
    $state = (docker exec namenode hdfs dfsadmin -safemode get 2>&1) | Out-String
    if ($state -match "Safe mode is OFF") { $hdfsReady = $true; break }
    Start-Sleep -Seconds 5
}
if (-not $hdfsReady) {
    Write-Host "ERROR: HDFS is not ready. Check the logs with: docker logs namenode" -ForegroundColor Red
    exit 1
}
Write-Host "HDFS is ready." -ForegroundColor Green

Write-Host "`n[3/4] Waiting for YARN (NodeManager) to register..." -ForegroundColor Cyan
$yarnReady = $false
for ($i = 1; $i -le 40; $i++) {
    $nodes = (docker exec resourcemanager yarn node -list 2>&1) | Out-String
    if ($nodes -match "RUNNING") { $yarnReady = $true; break }
    Start-Sleep -Seconds 5
}
if (-not $yarnReady) {
    Write-Host "ERROR: YARN is not ready. Check the logs with: docker logs nodemanager" -ForegroundColor Red
    exit 1
}
Write-Host "YARN is ready." -ForegroundColor Green

Write-Host "`n[4/4] Creating the home folder in HDFS..." -ForegroundColor Cyan
docker exec namenode hdfs dfs -mkdir -p /user/hadoop
docker exec namenode hdfs dfs -ls /

Write-Host "`nHadoop is running:" -ForegroundColor Green
Write-Host "  HDFS NameNode UI : http://localhost:9870"
Write-Host "  YARN UI          : http://localhost:8088"
Write-Host "  DataNode UI      : http://localhost:9864"
Write-Host "`nNext: run .\test-hadoop.ps1 to check that MapReduce works.`n"
