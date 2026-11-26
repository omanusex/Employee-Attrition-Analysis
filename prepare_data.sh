#!/bin/sh
# Prepares the dataset for the Hadoop MapReduce project.
set -e

# 1) install the Python libraries needed by the data preparation script
pip install -r requirements.txt

# 2) check the original Kaggle file is in place
if [ ! -f "data/WA_Fn-UseC_-HR-Employee-Attrition.csv" ]; then
    echo "ERROR: put WA_Fn-UseC_-HR-Employee-Attrition.csv inside the data/ folder first."
    exit 1
fi

# 3) expand the dataset from 1,470 to 100,000 employees
python data_prep/scale_dataset.py \
    --input data/WA_Fn-UseC_-HR-Employee-Attrition.csv \
    --output data/employee_attrition_100k.csv \
    --rows 100000 \
    --seed 42

echo "Done: data/employee_attrition_100k.csv is ready."
