# run-scalability.ps1
# Performance experiments for the critical evaluation (Task 7).
# The same job (AttritionRate by Department) is run with:
#   1) the original 1,470-row dataset
#   2) the 100,000-row dataset (1 HDFS block  -> 1 map task)
#   3) the 100,000-row dataset without the Combiner
#   4) the 100,000-row dataset stored with a 4 MB block size (4 blocks -> 4 map tasks)
#   5) the same as 4 without the Combiner
#   6) SalaryStats with and without the Combiner
# Each experiment is repeated $repeat times. The results go to output\scalability.csv
#
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\run-scalability.ps1

Set-Location $PSScriptRoot

$repeat   = 3
$jar      = "/project/mapreduce/target/attrition-mapreduce.jar"
$base     = "/user/hadoop/attrition"
$results  = "/project/output/scalability.csv"

if (-not (Test-Path ".\mapreduce\target\attrition-mapreduce.jar")) {
    Write-Host "The JAR is missing. Run .\build-jar.ps1 first." -ForegroundColor Red
    exit 1
}

# ---------------------------------------------------------------- prepare the inputs in HDFS
Write-Host "`nPreparing the inputs in HDFS..." -ForegroundColor Cyan
docker exec namenode bash -c "hdfs dfs -mkdir -p $base/input $base/original $base/input_4blocks"
docker exec namenode bash -c "hdfs dfs -test -e $base/input/employee_attrition_100k.csv || hdfs dfs -put /project/data/employee_attrition_100k.csv $base/input/"
docker exec namenode bash -c "hdfs dfs -test -e $base/original/WA_Fn-UseC_-HR-Employee-Attrition.csv || hdfs dfs -put /project/data/WA_Fn-UseC_-HR-Employee-Attrition.csv $base/original/"

# the same 100k file again, but stored in 4 MB blocks so Hadoop starts 4 map tasks
docker exec namenode bash -c "hdfs dfs -test -e $base/input_4blocks/employee_attrition_100k.csv || hdfs dfs -D dfs.blocksize=4194304 -put /project/data/employee_attrition_100k.csv $base/input_4blocks/"
Write-Host "Blocks of the 4 MB copy:" -ForegroundColor DarkGray
docker exec namenode bash -c "hdfs fsck $base/input_4blocks/employee_attrition_100k.csv -files -blocks | grep -E 'blk_|Total blocks'"

docker exec namenode bash -c "echo experiment,run,job,input,combiner,seconds,map_tasks,map_input_records,map_output_records,combine_input_records,combine_output_records,reduce_input_records,shuffle_bytes,reduce_output_records,valid_records,malformed_lines > $results"

# ---------------------------------------------------------------- helper
function Run-Experiment($name, $class, $inputPath, $extraArgs) {
    for ($i = 1; $i -le $repeat; $i++) {
        Write-Host "`n>>> $name  (run $i of $repeat)" -ForegroundColor Cyan
        docker exec resourcemanager bash -c "set -o pipefail; hadoop jar $jar attrition.$class $inputPath $base/output/scalability_tmp $extraArgs > /tmp/exp.log 2>&1; status=`$?; grep -E 'Job .* completed|map 100%|Bytes Read=' /tmp/exp.log | tail -3; grep '^SUMMARY,[A-Z]' /tmp/exp.log | cut -d, -f2- | sed 's/^/$name,$i,/' >> $results; exit `$status"
        if ($LASTEXITCODE -ne 0) {
            Write-Host "The job failed. Last lines of the log:" -ForegroundColor Red
            docker exec resourcemanager bash -c "tail -30 /tmp/exp.log"
            exit 1
        }
    }
}

Run-Experiment "1_original_1470"            "AttritionRateDriver" "$base/original"      "Department"
Run-Experiment "2_100k_1block_combiner"     "AttritionRateDriver" "$base/input"         "Department"
Run-Experiment "3_100k_1block_nocombiner"   "AttritionRateDriver" "$base/input"         "Department nocombiner"
Run-Experiment "4_100k_4blocks_combiner"    "AttritionRateDriver" "$base/input_4blocks" "Department"
Run-Experiment "5_100k_4blocks_nocombiner"  "AttritionRateDriver" "$base/input_4blocks" "Department nocombiner"
Run-Experiment "6_salary_combiner"          "SalaryStatsDriver"   "$base/input"         "Attrition"
Run-Experiment "7_salary_nocombiner"        "SalaryStatsDriver"   "$base/input"         "Attrition nocombiner"

docker exec namenode bash -c "hdfs dfs -rm -r -f $base/output/scalability_tmp > /dev/null"

Write-Host "`nResults (output\scalability.csv):" -ForegroundColor Green
docker exec namenode bash -c "column -s, -t < $results 2>/dev/null || cat $results"
Write-Host "`nNext: .\make-charts.ps1`n" -ForegroundColor Green
