package attrition;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

import org.apache.hadoop.io.Writable;

/**
 * The value sent from the Mapper to the Reducer in the AttritionRate job.
 * It holds two numbers:
 *   total = number of employees
 *   left  = number of employees who left the company (Attrition = Yes)
 *
 * It implements Writable so Hadoop can send it over the network
 * (write() turns it into bytes, readFields() reads it back).
 */
public class AttritionCountWritable implements Writable {

    private long total;
    private long left;

    // Hadoop needs an empty constructor
    public AttritionCountWritable() {
    }

    public AttritionCountWritable(long total, long left) {
        this.total = total;
        this.left = left;
    }

    public void set(long total, long left) {
        this.total = total;
        this.left = left;
    }

    public long getTotal() {
        return total;
    }

    public long getLeft() {
        return left;
    }

    @Override
    public void write(DataOutput out) throws IOException {
        out.writeLong(total);
        out.writeLong(left);
    }

    @Override
    public void readFields(DataInput in) throws IOException {
        total = in.readLong();
        left = in.readLong();
    }

    @Override
    public String toString() {
        return total + "," + left;
    }
}
