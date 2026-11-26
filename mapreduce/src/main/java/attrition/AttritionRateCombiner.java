package attrition;

import java.io.IOException;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

/**
 * COMBINER of the AttritionRate job (a "mini reducer" that runs on the Mapper side).
 *
 * Instead of sending one record per employee, it adds the counts of each group
 * inside the same Mapper first. For example 30,000 records ("Sales", (1, x))
 * become a single record ("Sales", (30000, 6200)).
 * This makes the data sent over the network (the shuffle) much smaller.
 *
 * Input and output have the same types, because the Reducer must still receive
 * (group, AttritionCountWritable).
 */
public class AttritionRateCombiner extends Reducer<Text, AttritionCountWritable, Text, AttritionCountWritable> {

    private final AttritionCountWritable result = new AttritionCountWritable();

    @Override
    protected void reduce(Text key, Iterable<AttritionCountWritable> values, Context context)
            throws IOException, InterruptedException {

        long total = 0;
        long left = 0;
        for (AttritionCountWritable value : values) {
            total += value.getTotal();
            left += value.getLeft();
        }

        result.set(total, left);
        context.write(key, result);
    }
}
