# run-jobs.ps1
# Runs all the MapReduce jobs on the 100k dataset and copies the results to the output folder.
# Hadoop must be running (.\start-hadoop.ps1) and the JAR must be built (.\build-jar.ps1).
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\run-jobs.ps1

Set-Location $PSScriptRoot

$jar      = "/project/mapreduce/target/attrition-mapreduce.jar"
$hdfsInput    = "/user/hadoop/attrition/input"
$hdfsOut  = "/user/hadoop/attrition/output"
$summary  = "/project/output/job_summary.csv"

# columns used by the AttritionRate job (AgeGroup and IncomeBand are calculated by the Mapper)
$columns = @("Department", "JobRole", "OverTime", "MaritalStatus", "BusinessTravel", "AgeGroup", "IncomeBand", "JobSatisfaction")

# ---------------------------------------------------------------- checks
if (-not (Test-Path ".\mapreduce\target\attrition-mapreduce.jar")) {
    Write-Host "The JAR is missing, building it first..." -ForegroundColor Yellow
    & "$PSScriptRoot\build-jar.ps1"
    if ($LASTEXITCODE -ne 0) { exit 1 }
}

Write-Host "`nChecking that the dataset is in HDFS..." -ForegroundColor Cyan
docker exec namenode bash -c "hdfs dfs -test -e $hdfsInput/employee_attrition_100k.csv || (hdfs dfs -mkdir -p $hdfsInput && hdfs dfs -put /project/data/employee_attrition_100k.csv $hdfsInput/)"
docker exec namenode bash -c "hdfs dfs -ls $hdfsInput"

# new summary file with a header line
docker exec namenode bash -c "echo job,input,combiner,seconds,map_tasks,map_input_records,map_output_records,combine_input_records,combine_output_records,reduce_input_records,shuffle_bytes,reduce_output_records,valid_records,malformed_lines > $summary"

# ---------------------------------------------------------------- helper
function Run-Job($title, $class, $outName, $extraArgs) {
    Write-Host "`n==================================================================" -ForegroundColor Cyan
    Write-Host " $title" -ForegroundColor Cyan
    Write-Host "==================================================================" -ForegroundColor Cyan

    # run the job, keep a copy of the log, and save the SUMMARY line
    docker exec resourcemanager bash -c "set -o pipefail; hadoop jar $jar attrition.$class $hdfsInput $hdfsOut/$outName $extraArgs 2>&1 | tee /tmp/job.log; status=`$?; grep '^SUMMARY,[A-Z]' /tmp/job.log | cut -d, -f2- >> $summary; exit `$status"
    if ($LASTEXITCODE -ne 0) {
        Write-Host "The job failed. Send the output above so it can be fixed." -ForegroundColor Red
        exit 1
    }

    # show the result folder and the result, then copy it to output\<name>.tsv
    Write-Host "`nResult in HDFS ($hdfsOut/$outName):" -ForegroundColor Green
    docker exec namenode bash -c "hdfs dfs -ls $hdfsOut/$outName; echo; hdfs dfs -cat $hdfsOut/$outName/part-r-00000 | tee /project/output/$outName.tsv"
}

# ---------------------------------------------------------------- job 1: attrition rate by each column
foreach ($col in $columns) {
    Run-Job "AttritionRate by $col" "AttritionRateDriver" ("attrition_by_" + $col.ToLower()) $col
}

# ---------------------------------------------------------------- job 2: salary statistics
Run-Job "SalaryStats by Attrition" "SalaryStatsDriver" "salary_by_attrition" "Attrition"
Run-Job "SalaryStats by Department" "SalaryStatsDriver" "salary_by_department" "Department"

Write-Host "`n==================================================================" -ForegroundColor Green
Write-Host " All jobs finished." -ForegroundColor Green
Write-Host " Results : output\*.tsv"
Write-Host " Summary : output\job_summary.csv"
Write-Host " Jobs    : http://localhost:8088"
Write-Host " Next    : .\run-scalability.ps1  and then  .\make-charts.ps1"
Write-Host "==================================================================`n" -ForegroundColor Green
