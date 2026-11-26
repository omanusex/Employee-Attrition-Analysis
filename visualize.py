"""
visualize.py
------------
Creates the charts for the report from the MapReduce results in the output folder.

Input files (created by run-jobs.ps1 and run-scalability.ps1):
  output/attrition_by_<column>.tsv   group, employees, left, attrition rate %
  output/salary_by_<column>.tsv      group, employees, average, min, max
  output/scalability.csv             performance experiments

Charts are saved in output/charts/
Run:  python visualize.py
"""

import glob
import os

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import pandas as pd

OUTPUT = "output"
CHARTS = os.path.join(OUTPUT, "charts")
os.makedirs(CHARTS, exist_ok=True)

# colours and style
BLUE = "#257de0"      # main bar colour
ORANGE = "#f47230"    # second colour (used for "no combiner")
GREY = "#666666"      # axis text and reference lines
TEXT = "#191919"

plt.rcParams.update({
    "font.family": "DejaVu Sans",
    "font.size": 10,
    "axes.edgecolor": "#cccccc",
    "axes.labelcolor": GREY,
    "xtick.color": GREY,
    "ytick.color": GREY,
    "axes.spines.top": False,
    "axes.spines.right": False,
    "axes.titleweight": "bold",
    "axes.titlesize": 12,
    "axes.titlecolor": TEXT,
})

# columns with a natural order are kept in that order, the others are sorted by attrition rate
ORDERED_COLUMNS = {"agegroup", "incomeband", "jobsatisfaction"}
NICE_NAMES = {
    "department": "Department", "jobrole": "Job Role", "overtime": "OverTime",
    "maritalstatus": "Marital Status", "businesstravel": "Business Travel",
    "agegroup": "Age Group", "incomeband": "Monthly Income Band",
    "jobsatisfaction": "Job Satisfaction (1 = Low, 4 = Very High)",
}


def save(fig, name):
    path = os.path.join(CHARTS, name)
    fig.savefig(path, dpi=200, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    print("saved", path)


# ------------------------------------------------------------------ 1) attrition rate charts
overall_rate = None
attrition_files = sorted(glob.glob(os.path.join(OUTPUT, "attrition_by_*.tsv")))

for path in attrition_files:
    column = os.path.basename(path).replace("attrition_by_", "").replace(".tsv", "")
    df = pd.read_csv(path, sep="\t", header=None, names=["group", "employees", "left", "rate"],
                     dtype={"group": str})

    # overall attrition rate (the same for every column, so calculate it once)
    if overall_rate is None:
        overall_rate = df["left"].sum() / df["employees"].sum() * 100

    if column in ORDERED_COLUMNS:
        df = df.sort_values("group", ascending=False)   # first group at the top
    else:
        df = df.sort_values("rate")                     # highest rate at the top

    labels = df["group"].str.replace(r"^[A-D]: ", "", regex=True)   # remove the A:/B: sort prefix

    fig, ax = plt.subplots(figsize=(8, 0.55 * len(df) + 1.4))
    ax.barh(labels, df["rate"], color=BLUE, height=0.6)
    ax.axvline(overall_rate, color=GREY, linestyle="--", linewidth=1)
    ax.set_ylim(-1.0, len(df) - 0.5)
    ax.text(overall_rate, -0.85, f" overall {overall_rate:.1f}%", color=GREY, fontsize=9, va="bottom")

    for y, (rate, n) in enumerate(zip(df["rate"], df["employees"])):
        ax.text(rate + 0.4, y, f"{rate:.1f}%  (n={n:,})", va="center", fontsize=9, color=TEXT,
                bbox={"facecolor": "white", "edgecolor": "none", "pad": 1})

    ax.set_xlim(0, df["rate"].max() * 1.35)
    ax.set_xlabel("Attrition rate (%)")
    ax.set_title(f"Attrition rate by {NICE_NAMES.get(column, column)}", loc="left")
    ax.grid(axis="x", color="#eeeeee")
    ax.set_axisbelow(True)
    save(fig, f"attrition_by_{column}.png")


# ------------------------------------------------------------------ 2) salary charts
for path in sorted(glob.glob(os.path.join(OUTPUT, "salary_by_*.tsv"))):
    column = os.path.basename(path).replace("salary_by_", "").replace(".tsv", "")
    df = pd.read_csv(path, sep="\t", header=None, names=["group", "employees", "average", "min", "max"],
                     dtype={"group": str}).sort_values("average")

    if column == "attrition":
        df["group"] = df["group"].map({"Yes": "Left (Yes)", "No": "Stayed (No)"})

    fig, ax = plt.subplots(figsize=(8, 0.6 * len(df) + 1.4))
    ax.barh(df["group"], df["average"], color=BLUE, height=0.55)
    for y, row in enumerate(df.itertuples()):
        ax.text(row.average + 100, y,
                f"avg {row.average:,.0f}   (min {row.min:,} / max {row.max:,}, n={row.employees:,})",
                va="center", fontsize=9, color=TEXT)
    ax.set_xlim(0, df["average"].max() * 1.9)
    ax.set_xlabel("Average monthly income")
    ax.set_title(f"Average monthly income by {column.capitalize()}", loc="left")
    ax.grid(axis="x", color="#eeeeee")
    ax.set_axisbelow(True)
    save(fig, f"salary_by_{column}.png")


# ------------------------------------------------------------------ 3) scalability charts
scal_path = os.path.join(OUTPUT, "scalability.csv")
if os.path.exists(scal_path):
    s = pd.read_csv(scal_path)
    s.to_csv(os.path.join(CHARTS, "scalability_raw.csv"), index=False)

    # average of the repeated runs for each experiment
    summary = s.groupby("experiment").agg(
        seconds_mean=("seconds", "mean"),
        seconds_min=("seconds", "min"),
        seconds_max=("seconds", "max"),
        map_tasks=("map_tasks", "first"),
        map_output_records=("map_output_records", "first"),
        reduce_input_records=("reduce_input_records", "first"),
        shuffle_bytes=("shuffle_bytes", "first"),
        combiner=("combiner", "first"),
    ).reset_index()
    summary.to_csv(os.path.join(CHARTS, "scalability_summary.csv"), index=False)
    print(summary.to_string(index=False))

    names = summary["experiment"].str.replace(r"^\d+_", "", regex=True).str.replace("_", " ")
    colors = [BLUE if c == "yes" else ORANGE for c in summary["combiner"]]

    # chart A: running time
    fig, ax = plt.subplots(figsize=(8, 0.55 * len(summary) + 1.6))
    err = [summary["seconds_mean"] - summary["seconds_min"], summary["seconds_max"] - summary["seconds_mean"]]
    ax.barh(names, summary["seconds_mean"], xerr=err, color=colors, height=0.6,
            error_kw={"ecolor": GREY, "capsize": 3, "linewidth": 1})
    for y, (sec, maps) in enumerate(zip(summary["seconds_mean"], summary["map_tasks"])):
        ax.text(summary["seconds_max"].max() * 1.03, y, f"{sec:.1f} s   ({maps} map task{'s' if maps != 1 else ''})",
                va="center", fontsize=9, color=TEXT)
    ax.invert_yaxis()
    ax.set_xlim(0, summary["seconds_max"].max() * 1.6)
    ax.set_xlabel(f"Job time in seconds (average of {s['run'].max()} runs, bars show min-max)")
    ax.set_title("Job running time per experiment", loc="left", pad=28)
    ax.legend(handles=[plt.Rectangle((0, 0), 1, 1, color=BLUE), plt.Rectangle((0, 0), 1, 1, color=ORANGE)],
              labels=["with Combiner", "without Combiner"], frameon=False, ncol=2,
              loc="lower left", bbox_to_anchor=(0, 1.0))
    ax.grid(axis="x", color="#eeeeee")
    ax.set_axisbelow(True)
    save(fig, "scalability_time.png")

    # chart B: data sent from the Mappers to the Reducer (shuffle), log scale
    fig, ax = plt.subplots(figsize=(8, 0.55 * len(summary) + 1.6))
    ax.barh(names, summary["shuffle_bytes"], color=colors, height=0.6)
    for y, (b, r) in enumerate(zip(summary["shuffle_bytes"], summary["reduce_input_records"])):
        ax.text(b * 1.3, y, f"{b:,} bytes  ({r:,} records)", va="center", fontsize=9, color=TEXT)
    ax.set_xscale("log")
    ax.invert_yaxis()
    ax.set_xlim(10, summary["shuffle_bytes"].max() * 200)
    ax.set_xlabel("Shuffle bytes (log scale)")
    ax.set_title("Data shuffled from Mappers to the Reducer", loc="left", pad=28)
    ax.legend(handles=[plt.Rectangle((0, 0), 1, 1, color=BLUE), plt.Rectangle((0, 0), 1, 1, color=ORANGE)],
              labels=["with Combiner", "without Combiner"], frameon=False, ncol=2,
              loc="lower left", bbox_to_anchor=(0, 1.0))
    ax.grid(axis="x", color="#eeeeee")
    ax.set_axisbelow(True)
    save(fig, "scalability_shuffle.png")
else:
    print("output/scalability.csv not found - run run-scalability.ps1 to create the performance charts")

print("\nDone. Charts are in", CHARTS)
