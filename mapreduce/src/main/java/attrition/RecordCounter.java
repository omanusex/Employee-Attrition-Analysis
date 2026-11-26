package attrition;

/**
 * Our own Hadoop counters. Hadoop prints them at the end of the job,
 * so we can check how many lines were used and how many were skipped.
 */
public enum RecordCounter {
    VALID_RECORDS,     // employee lines that were processed
    HEADER_LINES,      // header lines that were skipped
    MALFORMED_LINES    // broken lines that were skipped (wrong number of columns or bad numbers)
}
