package attrition;

import java.io.IOException;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

/**
 * COMBINER of the SalaryStats job.
 * It merges count, sum, min and max on the Mapper side.
 * It does NOT calculate the average, because an average can not be combined again later.
 */
public class SalaryStatsCombiner extends Reducer<Text, SalaryStatsWritable, Text, SalaryStatsWritable> {

    private final SalaryStatsWritable result = new SalaryStatsWritable();

    @Override
    protected void reduce(Text key, Iterable<SalaryStatsWritable> values, Context context)
            throws IOException, InterruptedException {

        result.reset();
        for (SalaryStatsWritable value : values) {
            result.add(value);
        }
        context.write(key, result);
    }
}
