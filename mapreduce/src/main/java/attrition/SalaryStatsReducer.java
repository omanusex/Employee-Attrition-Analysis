package attrition;

import java.io.IOException;
import java.util.Locale;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

/**
 * REDUCER of the SalaryStats job.
 *
 * Output (key, value): (group, "employees <TAB> average <TAB> min <TAB> max")
 * Example:  "Yes   16210   4787.12   1009   19999"
 */
public class SalaryStatsReducer extends Reducer<Text, SalaryStatsWritable, Text, Text> {

    private final SalaryStatsWritable total = new SalaryStatsWritable();
    private final Text result = new Text();

    @Override
    protected void reduce(Text key, Iterable<SalaryStatsWritable> values, Context context)
            throws IOException, InterruptedException {

        total.reset();
        for (SalaryStatsWritable value : values) {
            total.add(value);
        }

        // the average is calculated only here, at the very end
        double average = (total.getCount() == 0) ? 0.0 : (double) total.getSum() / total.getCount();

        result.set(total.getCount() + "\t"
                + String.format(Locale.US, "%.2f", average) + "\t"
                + total.getMin() + "\t"
                + total.getMax());
        context.write(key, result);
    }
}
