#!/bin/bash
# run_all_jobs.sh - runs the Streaming job once for every column
# Run it from ~/attrition_streaming after Step 9 has worked for Department.
JAR=/usr/lib/hadoop-mapreduce/hadoop-streaming.jar
INPUT=/user/cloudera/attrition_input/employee_attrition_100k.csv
OUTPUT=/user/cloudera/attrition_output
mkdir -p results

for COLUMN in Department JobRole OverTime MaritalStatus BusinessTravel AgeGroup IncomeBand JobSatisfaction Attrition
do
    NAME=$(echo $COLUMN | tr 'A-Z' 'a-z')
    if hdfs dfs -test -d $OUTPUT/$NAME; then
        echo "Output for $COLUMN already exists, skipping the job"
    else
        hadoop jar $JAR \
            -files mapper.py,reducer.py \
            -mapper "python mapper.py $COLUMN" \
            -reducer "python reducer.py" \
            -input $INPUT \
            -output $OUTPUT/$NAME
    fi
    hdfs dfs -cat $OUTPUT/$NAME/part-00000 > results/$NAME.tsv
done

echo
hdfs dfs -ls $OUTPUT
for f in results/*.tsv
do
    echo
    echo "===== $f"
    cat $f
done
