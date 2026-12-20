#!/usr/bin/env python
# mapper.py - Hadoop Streaming Mapper for the Employee Attrition dataset
# Usage: python mapper.py <GroupColumn>
# Output: group <TAB> left (1 or 0) <TAB> MonthlyIncome
import sys

HEADER = ("Age,Attrition,BusinessTravel,DailyRate,Department,DistanceFromHome,"
          "Education,EducationField,EmployeeCount,EmployeeNumber,"
          "EnvironmentSatisfaction,Gender,HourlyRate,JobInvolvement,JobLevel,"
          "JobRole,JobSatisfaction,MaritalStatus,MonthlyIncome,MonthlyRate,"
          "NumCompaniesWorked,Over18,OverTime,PercentSalaryHike,"
          "PerformanceRating,RelationshipSatisfaction,StandardHours,"
          "StockOptionLevel,TotalWorkingYears,TrainingTimesLastYear,"
          "WorkLifeBalance,YearsAtCompany,YearsInCurrentRole,"
          "YearsSinceLastPromotion,YearsWithCurrManager").split(",")

AGE = HEADER.index("Age")
ATTRITION = HEADER.index("Attrition")
INCOME = HEADER.index("MonthlyIncome")


def age_group(age):
    if age <= 25:
        return "18-25"
    if age <= 35:
        return "26-35"
    if age <= 45:
        return "36-45"
    return "46-60"


def income_band(income):
    if income < 3000:
        return "A: <3000"
    if income < 6000:
        return "B: 3000-5999"
    if income < 10000:
        return "C: 6000-9999"
    return "D: 10000+"


group_column = "Department"
if len(sys.argv) > 1:
    group_column = sys.argv[1]

if group_column not in ("AgeGroup", "IncomeBand") and group_column not in HEADER:
    sys.stderr.write("Unknown column: %s\n" % group_column)
    sys.exit(1)

GROUP = -1
if group_column in HEADER:
    GROUP = HEADER.index(group_column)

for line in sys.stdin:
    line = line.strip()
    data = line.split(",")
    if len(data) != len(HEADER):           # skip empty or broken lines
        continue
    if data[0] == "Age":                   # skip the header line
        continue
    try:
        age = int(data[AGE])
        income = int(data[INCOME])
    except ValueError:
        continue
    if group_column == "AgeGroup":
        group = age_group(age)
    elif group_column == "IncomeBand":
        group = income_band(income)
    else:
        group = data[GROUP].strip()
    left = 0
    if data[ATTRITION].strip() == "Yes":
        left = 1
    print("%s\t%d\t%d" % (group, left, income))
