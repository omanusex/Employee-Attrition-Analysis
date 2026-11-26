package attrition;

import java.io.IOException;
import java.util.Locale;

import org.apache.hadoop.fs.Path;
import org.apache.hadoop.mapreduce.Counters;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.JobCounter;
import org.apache.hadoop.mapreduce.TaskCounter;

/**
 * Prints one summary line at the end of a job, for example:
 *   SUMMARY,AttritionRate-Department,/user/hadoop/attrition/input,combiner=yes,seconds=21.4,...
 * The run scripts collect these lines into output/job_summary.csv for the performance analysis.
 */
public class JobReport {

    public static void print(Job job, String jobName, Path input, boolean combiner, long millis)
            throws IOException {

        Counters c = job.getCounters();

        String line = "SUMMARY"
                + "," + jobName
                + "," + input
                + "," + (combiner ? "yes" : "no")
                + "," + String.format(Locale.US, "%.1f", millis / 1000.0)
                + "," + c.findCounter(JobCounter.TOTAL_LAUNCHED_MAPS).getValue()
                + "," + c.findCounter(TaskCounter.MAP_INPUT_RECORDS).getValue()
                + "," + c.findCounter(TaskCounter.MAP_OUTPUT_RECORDS).getValue()
                + "," + c.findCounter(TaskCounter.COMBINE_INPUT_RECORDS).getValue()
                + "," + c.findCounter(TaskCounter.COMBINE_OUTPUT_RECORDS).getValue()
                + "," + c.findCounter(TaskCounter.REDUCE_INPUT_RECORDS).getValue()
                + "," + c.findCounter(TaskCounter.REDUCE_SHUFFLE_BYTES).getValue()
                + "," + c.findCounter(TaskCounter.REDUCE_OUTPUT_RECORDS).getValue()
                + "," + c.findCounter(RecordCounter.VALID_RECORDS).getValue()
                + "," + c.findCounter(RecordCounter.MALFORMED_LINES).getValue();

        System.out.println();
        System.out.println("SUMMARY,job,input,combiner,seconds,map_tasks,map_input_records,"
                + "map_output_records,combine_input_records,combine_output_records,"
                + "reduce_input_records,shuffle_bytes,reduce_output_records,valid_records,malformed_lines");
        System.out.println(line);
    }
}
