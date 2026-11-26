package attrition;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

import org.apache.hadoop.io.Writable;

/**
 * The value used by the SalaryStats job. It keeps everything needed to
 * calculate the average, minimum and maximum monthly income:
 *   count = number of employees
 *   sum   = total of their monthly incomes
 *   min   = lowest monthly income
 *   max   = highest monthly income
 *
 * Why not send the average directly?
 * Because "average of averages" is wrong when the groups have different sizes.
 * Sum and count can be added safely in the Combiner, and the Reducer divides at the end.
 */
public class SalaryStatsWritable implements Writable {

    private long count;
    private long sum;
    private long min;
    private long max;

    public SalaryStatsWritable() {
    }

    /** Stats for a single employee. */
    public void setSingle(long income) {
        count = 1;
        sum = income;
        min = income;
        max = income;
    }

    /** Adds the stats of another group to this one. */
    public void add(SalaryStatsWritable other) {
        if (count == 0) {
            min = other.min;
            max = other.max;
        } else {
            min = Math.min(min, other.min);
            max = Math.max(max, other.max);
        }
        count += other.count;
        sum += other.sum;
    }

    public void reset() {
        count = 0;
        sum = 0;
        min = 0;
        max = 0;
    }

    public long getCount() {
        return count;
    }

    public long getSum() {
        return sum;
    }

    public long getMin() {
        return min;
    }

    public long getMax() {
        return max;
    }

    @Override
    public void write(DataOutput out) throws IOException {
        out.writeLong(count);
        out.writeLong(sum);
        out.writeLong(min);
        out.writeLong(max);
    }

    @Override
    public void readFields(DataInput in) throws IOException {
        count = in.readLong();
        sum = in.readLong();
        min = in.readLong();
        max = in.readLong();
    }

    @Override
    public String toString() {
        return count + "," + sum + "," + min + "," + max;
    }
}
