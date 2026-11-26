package attrition;

import java.io.IOException;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

/**
 * MAPPER of the AttritionRate job.
 *
 * Input  (key, value) : (byte offset of the line, one CSV line = one employee)
 * Output (key, value) : (group value, (1, left))
 *
 * Example when the group column is Department:
 *   "41,Yes,Travel_Rarely,1102,Sales,..."  ->  ("Sales", (1, 1))
 *   "49,No,Travel_Frequently,279,Research & Development,..."  ->  ("Research & Development", (1, 0))
 */
public class AttritionRateMapper extends Mapper<LongWritable, Text, Text, AttritionCountWritable> {

    private String header;
    private String groupColumn;
    private int groupIndex;       // position of the group column (-1 for AgeGroup / IncomeBand)
    private int attritionIndex;   // position of the Attrition column
    private int ageIndex;         // position of Age (used by AgeGroup)
    private int incomeIndex;      // position of MonthlyIncome (used by IncomeBand)
    private int numberOfColumns;

    // we reuse the same objects for every record instead of creating new ones (faster)
    private final Text outKey = new Text();
    private final AttritionCountWritable outValue = new AttritionCountWritable();

    /** setup() runs once before the first record: we find the column positions here. */
    @Override
    protected void setup(Context context) {
        header = context.getConfiguration().get(CsvHelper.CONF_HEADER);
        groupColumn = context.getConfiguration().get(CsvHelper.CONF_GROUP_COLUMN);

        numberOfColumns = CsvHelper.split(header).length;
        groupIndex = CsvHelper.indexOf(header, groupColumn);
        attritionIndex = CsvHelper.indexOf(header, "Attrition");
        ageIndex = CsvHelper.indexOf(header, "Age");
        incomeIndex = CsvHelper.indexOf(header, "MonthlyIncome");
    }

    /** map() runs once for every line of the input. */
    @Override
    protected void map(LongWritable key, Text value, Context context)
            throws IOException, InterruptedException {

        String line = CsvHelper.cleanLine(value.toString());

        // 1) skip the header line
        if (line.equals(header)) {
            context.getCounter(RecordCounter.HEADER_LINES).increment(1);
            return;
        }

        // 2) skip broken lines
        String[] fields = CsvHelper.split(line);
        if (fields.length != numberOfColumns) {
            context.getCounter(RecordCounter.MALFORMED_LINES).increment(1);
            return;
        }

        try {
            // 3) find the group value of this employee
            String group;
            if (groupColumn.equalsIgnoreCase(CsvHelper.AGE_GROUP)) {
                group = CsvHelper.ageGroup(Integer.parseInt(fields[ageIndex].trim()));
            } else if (groupColumn.equalsIgnoreCase(CsvHelper.INCOME_BAND)) {
                group = CsvHelper.incomeBand(Integer.parseInt(fields[incomeIndex].trim()));
            } else {
                group = fields[groupIndex].trim();
            }

            // 4) did the employee leave? Yes -> 1, No -> 0
            long left = fields[attritionIndex].trim().equalsIgnoreCase("Yes") ? 1 : 0;

            // 5) send (group, (1 employee, left)) to the Reducer
            outKey.set(group);
            outValue.set(1, left);
            context.write(outKey, outValue);
            context.getCounter(RecordCounter.VALID_RECORDS).increment(1);

        } catch (NumberFormatException e) {
            context.getCounter(RecordCounter.MALFORMED_LINES).increment(1);
        }
    }
}
