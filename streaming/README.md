# Hadoop Streaming version (Python)

These scripts run the employee attrition analysis with Hadoop Streaming on
Cloudera QuickStart (CDH 5.7, Hadoop 2.6.0).

| File | Purpose |
|---|---|
| `mapper.py` | Reads CSV lines and prints `group <TAB> left (1/0) <TAB> MonthlyIncome` for the column given as argument |
| `reducer.py` | Prints employees, leavers, attrition rate %, average, min and max income for each group |
| `run_all_jobs.sh` | Runs the job for nine columns and saves each result in `results/` |

Local test:

```
head -11 employee_attrition_100k.csv | python mapper.py Department
cat employee_attrition_100k.csv | python mapper.py Department | sort | python reducer.py
```

One Hadoop job:

```
hadoop jar /usr/lib/hadoop-mapreduce/hadoop-streaming.jar \
-files mapper.py,reducer.py \
-mapper "python mapper.py Department" \
-reducer "python reducer.py" \
-input /user/cloudera/attrition_input/employee_attrition_100k.csv \
-output /user/cloudera/attrition_output/department
```
