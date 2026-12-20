#!/usr/bin/env python
# reducer.py - Hadoop Streaming Reducer for the Employee Attrition dataset
# Input (sorted by key): group <TAB> left <TAB> MonthlyIncome
# Output: group, employees, left, attrition rate %, average, min and max income
import sys

current_group = None
employees = 0
left_total = 0
income_sum = 0
income_min = 0
income_max = 0


def print_result():
    rate = 100.0 * left_total / employees
    average = float(income_sum) / employees
    print("%s\t%d\t%d\t%.2f\t%.2f\t%d\t%d" % (current_group, employees, left_total,
                                            rate, average, income_min, income_max))


for line in sys.stdin:
    line = line.strip()
    data = line.split("\t")
    if len(data) != 3:
        continue
    group = data[0]
    try:
        left = int(data[1])
        income = int(data[2])
    except ValueError:
        continue
    if group != current_group:
        if current_group is not None:
            print_result()
        current_group = group
        employees = 0
        left_total = 0
        income_sum = 0
        income_min = income
        income_max = income
    employees += 1
    left_total += left
    income_sum += income
    if income < income_min:
        income_min = income
    if income > income_max:
        income_max = income

if current_group is not None:
    print_result()
