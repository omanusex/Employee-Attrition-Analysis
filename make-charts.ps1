# make-charts.ps1
# Creates the report charts (output\charts\*.png) from the MapReduce results.
# It runs visualize.py inside a temporary Python container, so Python does not need to be installed.
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\make-charts.ps1

Set-Location $PSScriptRoot

if (-not (Test-Path ".\output\attrition_by_department.tsv")) {
    Write-Host "No results found in the output folder. Run .\run-jobs.ps1 first." -ForegroundColor Red
    exit 1
}

Write-Host "`nCreating the charts (the first time it downloads Python, please wait)..." -ForegroundColor Cyan
docker run --rm -v "${PWD}:/app" -w /app python:3.12-slim sh -c "pip install -q --disable-pip-version-check --root-user-action=ignore pandas matplotlib && python visualize.py"

if ($LASTEXITCODE -eq 0) {
    Write-Host "`nSUCCESS: the charts are in output\charts`n" -ForegroundColor Green
    Get-ChildItem .\output\charts\*.png | Select-Object Name
} else {
    Write-Host "`nCreating the charts failed. Send the output above so it can be fixed.`n" -ForegroundColor Red
}
