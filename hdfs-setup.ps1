# hdfs-setup.ps1
# Uploads the datasets into HDFS and shows the main HDFS commands (Task 3).
# Hadoop must be running first (.\start-hadoop.ps1).
# Run from the project folder:  powershell -ExecutionPolicy Bypass -File .\hdfs-setup.ps1

Set-Location $PSScriptRoot

function Run-Hdfs($title, $cmd) {
    Write-Host "`n>>> $title" -ForegroundColor Cyan
    Write-Host "    $cmd" -ForegroundColor DarkGray
    docker exec namenode bash -c $cmd
}

Run-Hdfs "Files available inside the container" "ls -lh /project/data"
Run-Hdfs "Create the project folders in HDFS" "hdfs dfs -mkdir -p /user/hadoop/attrition/input /user/hadoop/attrition/original"
Run-Hdfs "Upload the 100k dataset" "hdfs dfs -put -f /project/data/employee_attrition_100k.csv /user/hadoop/attrition/input/"
Run-Hdfs "Upload the original Kaggle dataset" "hdfs dfs -put -f /project/data/WA_Fn-UseC_-HR-Employee-Attrition.csv /user/hadoop/attrition/original/"
Run-Hdfs "List the project folders" "hdfs dfs -ls -R /user/hadoop/attrition"
Run-Hdfs "Size of the files" "hdfs dfs -du -h /user/hadoop/attrition"
Run-Hdfs "First 5 lines of the 100k dataset" "hdfs dfs -cat /user/hadoop/attrition/input/employee_attrition_100k.csv | head -5"
Run-Hdfs "Number of lines in the 100k dataset" "hdfs dfs -cat /user/hadoop/attrition/input/employee_attrition_100k.csv | wc -l"
Run-Hdfs "Blocks and location of the file" "hdfs fsck /user/hadoop/attrition/input/employee_attrition_100k.csv -files -blocks -locations"
Run-Hdfs "Cluster report" "hdfs dfsadmin -report"

Write-Host "`nDone. Browse the files at http://localhost:9870 -> Utilities -> Browse the file system`n" -ForegroundColor Green
