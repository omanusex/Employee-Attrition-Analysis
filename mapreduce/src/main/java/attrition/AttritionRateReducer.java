package attrition;

import java.io.IOException;
import java.util.Locale;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

/**
 * REDUCER of the AttritionRate job.
 *
 * Input  (key, values) : (group value, list of (total, left) from all Mappers / Combiners)
 * Output (key, value)  : (group value, "employees <TAB> left <TAB> attrition rate %")
 *
 * Example:  ("Sales", [(1,1), (1,0), (1,0), ...])  ->  "Sales   30000   6200   20.67"
 */
public class AttritionRateReducer extends Reducer<Text, AttritionCountWritable, Text, Text> {

    private final Text result = new Text();

    @Override
    protected void reduce(Text key, Iterable<AttritionCountWritable> values, Context context)
            throws IOException, InterruptedException {

        long total = 0;
        long left = 0;

        // add up all the counts of this group
        for (AttritionCountWritable value : values) {
            total += value.getTotal();
            left += value.getLeft();
        }

        // attrition rate = employees who left / all employees * 100
        double rate = (total == 0) ? 0.0 : (left * 100.0) / total;

        result.set(total + "\t" + left + "\t" + String.format(Locale.US, "%.2f", rate));
        context.write(key, result);
    }
}
