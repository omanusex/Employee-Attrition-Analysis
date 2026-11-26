# test-hadoop.ps1
# Runs the "pi" example that comes with Hadoop to check that HDFS + YARN + MapReduce work.
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\test-hadoop.ps1

Set-Location $PSScriptRoot

Write-Host "`nRunning the Hadoop pi example (2 maps, 10 samples each)..." -ForegroundColor Cyan
docker exec resourcemanager bash -c 'hadoop jar /opt/hadoop/share/hadoop/mapreduce/hadoop-mapreduce-examples-*.jar pi 2 10'

if ($LASTEXITCODE -eq 0) {
    Write-Host "`nSUCCESS: MapReduce is working. You can see the finished job at http://localhost:8088`n" -ForegroundColor Green
} else {
    Write-Host "`nThe test job failed. Send the output above so it can be fixed.`n" -ForegroundColor Red
}
