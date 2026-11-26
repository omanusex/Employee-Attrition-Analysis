# build-jar.ps1
# Compiles the Java MapReduce code into mapreduce/target/attrition-mapreduce.jar
# Hadoop must be running first (.\start-hadoop.ps1).
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\build-jar.ps1

Set-Location $PSScriptRoot

Write-Host "`nCompiling the MapReduce code..." -ForegroundColor Cyan

# Option 1: compile inside the Hadoop container (it already has Java and the Hadoop libraries)
$hasJavac = (docker exec resourcemanager bash -c "command -v javac >/dev/null && echo yes" 2>$null) | Out-String

if ($hasJavac -match "yes") {
    Write-Host "Using javac inside the resourcemanager container" -ForegroundColor DarkGray
    docker exec resourcemanager bash -c "set -e; cd /project/mapreduce; rm -rf build; mkdir -p build/classes target; javac -version; export CLASSPATH=`$(hadoop classpath); javac -proc:none -encoding UTF-8 -d build/classes src/main/java/attrition/*.java; jar cf target/attrition-mapreduce.jar -C build/classes .; rm -rf build; echo; echo Classes in the JAR:; jar tf target/attrition-mapreduce.jar | grep '.class'"
}
else {
    # Option 2: compile with Maven in a temporary Docker container
    Write-Host "javac not found in the Hadoop container, using Maven in Docker instead" -ForegroundColor DarkGray
    docker run --rm -v "${PWD}\mapreduce:/app" -v attrition-maven-repo:/root/.m2 -w /app maven:3.9-eclipse-temurin-8 mvn -B package
}

if ($LASTEXITCODE -eq 0 -and (Test-Path ".\mapreduce\target\attrition-mapreduce.jar")) {
    Write-Host "`nSUCCESS: mapreduce\target\attrition-mapreduce.jar is ready." -ForegroundColor Green
    Write-Host "Next: run .\run-jobs.ps1`n"
} else {
    Write-Host "`nBuild failed. Send the output above so it can be fixed.`n" -ForegroundColor Red
    exit 1
}