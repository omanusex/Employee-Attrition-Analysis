# Employee Attrition Analysis (Hadoop MapReduce)

Mini project for Programming for Big Data (COMP 30037).
The project analyses the IBM HR Employee Attrition dataset (expanded to 100,000 employees)
with Hadoop MapReduce jobs written in Java.

## Folder structure

```
data/                         original Kaggle CSV + expanded 100,000-row CSV
data_prep/scale_dataset.py    expands the dataset from 1,470 to 100,000 rows
hadoop/hadoop.env             Hadoop configuration (HDFS + YARN)
mapreduce/                    Java MapReduce code (Maven project)
  src/main/java/attrition/
    AttritionRateMapper.java     map(): (group value, (1, left))
    AttritionRateCombiner.java   adds the counts on the Mapper side
    AttritionRateReducer.java    reduce(): employees, left, attrition rate %
    AttritionRateDriver.java     job configuration (input, output, column)
    AttritionCountWritable.java  custom Writable (total, left)
    SalaryStatsMapper.java       map(): (group value, salary stats of one employee)
    SalaryStatsCombiner.java     merges count / sum / min / max
    SalaryStatsReducer.java      reduce(): employees, average, min, max income
    SalaryStatsDriver.java       job configuration
    SalaryStatsWritable.java     custom Writable (count, sum, min, max)
    CsvHelper.java               header, column index, AgeGroup / IncomeBand
    RecordCounter.java           custom counters (valid / header / malformed lines)
    JobReport.java               prints a SUMMARY line with the job counters
output/                       results (*.tsv), job_summary.csv, scalability.csv, charts/
visualize.py                  creates the charts from the results
docker-compose.yml            Hadoop cluster (NameNode, DataNode, ResourceManager, NodeManager)
*.ps1                         Windows PowerShell scripts (see below)
```

## How to run (Windows PowerShell, inside this folder)

Run each script with:  `powershell -ExecutionPolicy Bypass -File .\<script>.ps1`

| Step | Script | What it does |
|---|---|---|
| 1 | `start-hadoop.ps1` | starts Hadoop in Docker and waits until HDFS and YARN are ready |
| 2 | `test-hadoop.ps1` | runs the Hadoop "pi" example to check MapReduce works |
| 3 | `hdfs-setup.ps1` | uploads the datasets into HDFS and shows the main HDFS commands |
| 4 | `build-jar.ps1` | compiles the Java code into `mapreduce/target/attrition-mapreduce.jar` |
| 5 | `run-jobs.ps1` | runs all MapReduce jobs and copies the results to `output/` |
| 6 | `run-scalability.ps1` | performance experiments (data size, Combiner, number of map tasks) |
| 7 | `make-charts.ps1` | creates the charts in `output/charts/` |
| - | `stop-hadoop.ps1` | stops Hadoop (HDFS files are kept) |

Web interfaces: HDFS http://localhost:9870 , YARN http://localhost:8088

## Running a single job by hand

```bash
docker exec -it resourcemanager bash
hadoop jar /project/mapreduce/target/attrition-mapreduce.jar attrition.AttritionRateDriver \
    /user/hadoop/attrition/input /user/hadoop/attrition/output/attrition_by_department Department
hdfs dfs -cat /user/hadoop/attrition/output/attrition_by_department/part-r-00000
```

Columns for AttritionRateDriver: any CSV column (Department, JobRole, OverTime, MaritalStatus,
BusinessTravel, JobSatisfaction, ...) or the calculated columns `AgeGroup` and `IncomeBand`.
Add `nocombiner` as the last argument to run without the Combiner.

## Regenerate the dataset (optional)

```bash
pip install -r requirements.txt
python data_prep/scale_dataset.py --rows 100000 --output data/employee_attrition_100k.csv
```
