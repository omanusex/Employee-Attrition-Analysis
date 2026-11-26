package attrition;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

/**
 * Small helper methods shared by all the jobs:
 *  - reading the header line of the CSV file from HDFS
 *  - finding the position (index) of a column
 *  - the two extra columns we calculate ourselves: AgeGroup and IncomeBand
 */
public class CsvHelper {

    // names used to pass information from the Driver to the Mapper (through the Configuration)
    public static final String CONF_HEADER = "attrition.header";
    public static final String CONF_GROUP_COLUMN = "attrition.group.column";

    // extra columns that are not in the CSV file, the Mapper calculates them
    public static final String AGE_GROUP = "AgeGroup";
    public static final String INCOME_BAND = "IncomeBand";

    /** Removes the hidden BOM character that some CSV files have at the start. */
    public static String cleanLine(String line) {
        if (line.startsWith("﻿")) {
            return line.substring(1);
        }
        return line;
    }

    /** Splits one CSV line. The dataset has no commas inside the values, so split(",") is enough. */
    public static String[] split(String line) {
        return line.split(",", -1);
    }

    /** Returns the position of a column in the header, or -1 if it does not exist. */
    public static int indexOf(String header, String column) {
        String[] names = split(header);
        for (int i = 0; i < names.length; i++) {
            if (names[i].trim().equalsIgnoreCase(column)) {
                return i;
            }
        }
        return -1;
    }

    /** True if the column is in the file or is one of our calculated columns. */
    public static boolean isValidColumn(String header, String column) {
        return column.equalsIgnoreCase(AGE_GROUP)
                || column.equalsIgnoreCase(INCOME_BAND)
                || indexOf(header, column) >= 0;
    }

    /** Puts an age into a group, for example 29 -> "26-35". */
    public static String ageGroup(int age) {
        if (age <= 25) return "18-25";
        if (age <= 35) return "26-35";
        if (age <= 45) return "36-45";
        return "46-60";
    }

    /** Puts a monthly income into a band. The letter at the start keeps the bands in order. */
    public static String incomeBand(int income) {
        if (income < 3000) return "A: <3000";
        if (income < 6000) return "B: 3000-5999";
        if (income < 10000) return "C: 6000-9999";
        return "D: 10000+";
    }

    /**
     * Reads the first line (the header) of the input.
     * The input can be one CSV file or a folder that contains CSV files.
     */
    public static String readHeader(Configuration conf, Path input) throws IOException {
        FileSystem fs = input.getFileSystem(conf);
        Path file = input;

        // if the input is a folder, use the first normal file inside it
        if (fs.getFileStatus(input).isDirectory()) {
            file = null;
            for (FileStatus status : fs.listStatus(input)) {
                String name = status.getPath().getName();
                if (status.isFile() && !name.startsWith("_") && !name.startsWith(".")) {
                    file = status.getPath();
                    break;
                }
            }
            if (file == null) {
                throw new IOException("No input file found in " + input);
            }
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(fs.open(file), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) {
                throw new IOException("The input file is empty: " + file);
            }
            return cleanLine(header);
        }
    }
}
