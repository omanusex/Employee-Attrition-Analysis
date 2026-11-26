"""
scale_dataset.py
----------------
Expands the IBM HR Employee Attrition dataset (1,470 rows) into a larger
dataset (default 100,000 rows) for the Hadoop MapReduce project.

How it works:
  1. Keep all the original employees.
  2. Create new employees by picking a random original employee and changing
     his numeric values a little bit (small random noise).
  3. Apply logic rules so every new employee still makes sense
     (e.g. years at company can not be more than total working years).
  4. Shuffle all rows and give every employee a new unique EmployeeNumber.

The output file has exactly the same 35 columns as the original file.

Usage:
  python data_prep/scale_dataset.py
  python data_prep/scale_dataset.py --rows 100000 --output data/employee_attrition_100k.csv
"""

import argparse
import time

import numpy as np
import pandas as pd


def parse_args():
    parser = argparse.ArgumentParser(description="Expand the IBM HR attrition dataset")
    parser.add_argument("--input", default="data/WA_Fn-UseC_-HR-Employee-Attrition.csv",
                        help="path of the original Kaggle CSV file")
    parser.add_argument("--output", default="data/employee_attrition_100k.csv",
                        help="path of the new (bigger) CSV file")
    parser.add_argument("--rows", type=int, default=100000,
                        help="total number of rows in the new file")
    parser.add_argument("--seed", type=int, default=42,
                        help="random seed so the result is the same every time")
    return parser.parse_args()


def add_noise(new, original, rng):
    """Change the numeric columns of the new employees a little bit."""
    n = len(new)

    # helper: add a random whole number between -k and +k
    def shift(col, k):
        new[col] = new[col] + rng.integers(-k, k + 1, size=n)

    # helper: multiply by a random percentage, e.g. 0.92 to 1.08
    def scale(col, pct):
        new[col] = (new[col] * rng.uniform(1 - pct, 1 + pct, size=n)).round()

    # helper: with a small probability move a 1-4 score up or down by one
    def maybe_shift_score(col, prob=0.10):
        change = rng.choice([-1, 0, 1], size=n, p=[prob / 2, 1 - prob, prob / 2])
        new[col] = new[col] + change

    # personal information
    shift("Age", 3)
    shift("DistanceFromHome", 2)

    # pay information
    scale("MonthlyIncome", 0.08)
    scale("DailyRate", 0.05)
    scale("HourlyRate", 0.05)
    scale("MonthlyRate", 0.05)
    shift("PercentSalaryHike", 1)

    # experience
    shift("TotalWorkingYears", 2)
    shift("YearsAtCompany", 1)
    shift("YearsInCurrentRole", 1)
    shift("YearsWithCurrManager", 1)
    shift("YearsSinceLastPromotion", 1)

    # satisfaction / involvement scores (1 to 4)
    for col in ["EnvironmentSatisfaction", "JobSatisfaction", "RelationshipSatisfaction",
                "WorkLifeBalance", "JobInvolvement"]:
        maybe_shift_score(col)

    return new


def apply_logic_rules(df, original):
    """Make sure every employee is realistic and inside the original ranges."""

    # 1) keep every numeric column inside the min / max of the original data
    for col in original.select_dtypes(include="number").columns:
        df[col] = df[col].clip(original[col].min(), original[col].max())

    # 2) monthly income must match the job level (same range as the original data)
    for level, group in original.groupby("JobLevel"):
        mask = df["JobLevel"] == level
        df.loc[mask, "MonthlyIncome"] = df.loc[mask, "MonthlyIncome"].clip(
            group["MonthlyIncome"].min(), group["MonthlyIncome"].max())

    # 3) an employee starts working at 18 at the earliest
    df["TotalWorkingYears"] = np.minimum(df["TotalWorkingYears"], df["Age"] - 18)

    # 4) years at this company <= total working years
    df["YearsAtCompany"] = np.minimum(df["YearsAtCompany"], df["TotalWorkingYears"])

    # 5) role / manager / promotion years <= years at this company
    for col in ["YearsInCurrentRole", "YearsWithCurrManager", "YearsSinceLastPromotion"]:
        df[col] = np.minimum(df[col], df["YearsAtCompany"])

    # 6) in the original data the rating is 4 only when the salary hike is 20% or more
    df["PerformanceRating"] = np.where(df["PercentSalaryHike"] >= 20, 4, 3)

    return df


def main():
    args = parse_args()
    start = time.time()
    rng = np.random.default_rng(args.seed)

    original = pd.read_csv(args.input, encoding="utf-8-sig")
    print(f"Original dataset : {original.shape[0]:,} rows, {original.shape[1]} columns")

    n_new = args.rows - len(original)
    if n_new < 0:
        raise ValueError("--rows must be bigger than the number of original rows")

    # pick random original employees (with replacement) as the base of the new ones
    picked = rng.integers(0, len(original), size=n_new)
    new = original.iloc[picked].reset_index(drop=True).copy()

    new = add_noise(new, original, rng)
    new = apply_logic_rules(new, original)

    # join original + new, shuffle, and give everyone a new employee number
    full = pd.concat([original, new], ignore_index=True)
    full = full.sample(frac=1, random_state=args.seed).reset_index(drop=True)
    full["EmployeeNumber"] = np.arange(1, len(full) + 1)

    # same column order and integer types as the original file
    full = full[original.columns]
    for col in original.select_dtypes(include="number").columns:
        full[col] = full[col].astype("int64")

    full.to_csv(args.output, index=False)

    # ------------------------------------------------------------ quick check
    print(f"New dataset      : {full.shape[0]:,} rows, {full.shape[1]} columns")
    print(f"Saved to         : {args.output}")
    print(f"Time             : {time.time() - start:.1f} seconds\n")

    def summary(df):
        return pd.Series({
            "Attrition rate (%)": (df["Attrition"] == "Yes").mean() * 100,
            "Attrition | OverTime=Yes (%)": (df.loc[df["OverTime"] == "Yes", "Attrition"] == "Yes").mean() * 100,
            "Attrition | OverTime=No (%)": (df.loc[df["OverTime"] == "No", "Attrition"] == "Yes").mean() * 100,
            "Mean Age": df["Age"].mean(),
            "Mean MonthlyIncome": df["MonthlyIncome"].mean(),
            "Mean TotalWorkingYears": df["TotalWorkingYears"].mean(),
            "Mean YearsAtCompany": df["YearsAtCompany"].mean(),
        })

    check = pd.DataFrame({"Original": summary(original), "New": summary(full)}).round(2)
    print("Comparison (the numbers should be close):")
    print(check)


if __name__ == "__main__":
    main()
