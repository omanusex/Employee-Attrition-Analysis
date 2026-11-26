package attrition;

import java.io.IOException;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

/**
 * MAPPER of the SalaryStats job.
 *
 * Input  (key, value) : (byte offset of the line, one CSV line = one employee)
 * Output (key, value) : (group value, salary stats of one employee)
 *
 * By default the group is Attrition, so the output looks like:
 *   ("Yes", count=1, sum=2090, min=2090, max=2090)
 *   ("No",  count=1, sum=5130, min=5130, max=5130)
 */
public class SalaryStatsMapper extends Mapper<LongWritable, Text, Text, SalaryStatsWritable> {

    private String header;
    private String groupColumn;
    private int groupIndex;
    private int ageIndex;
    private int incomeIndex;
    private int numberOfColumns;

    private final Text outKey = new Text();
    private final SalaryStatsWritable outValue = new SalaryStatsWritable();

    @Override
    protected void setup(Context context) {
        header = context.getConfiguration().get(CsvHelper.CONF_HEADER);
        groupColumn = context.getConfiguration().get(CsvHelper.CONF_GROUP_COLUMN, "Attrition");

        numberOfColumns = CsvHelper.split(header).length;
        groupIndex = CsvHelper.indexOf(header, groupColumn);
        ageIndex = CsvHelper.indexOf(header, "Age");
        incomeIndex = CsvHelper.indexOf(header, "MonthlyIncome");
    }

    @Override
    protected void map(LongWritable key, Text value, Context context)
            throws IOException, InterruptedException {

        String line = CsvHelper.cleanLine(value.toString());

        if (line.equals(header)) {
            context.getCounter(RecordCounter.HEADER_LINES).increment(1);
            return;
        }

        String[] fields = CsvHelper.split(line);
        if (fields.length != numberOfColumns) {
            context.getCounter(RecordCounter.MALFORMED_LINES).increment(1);
            return;
        }

        try {
            int income = Integer.parseInt(fields[incomeIndex].trim());

            String group;
            if (groupColumn.equalsIgnoreCase(CsvHelper.AGE_GROUP)) {
                group = CsvHelper.ageGroup(Integer.parseInt(fields[ageIndex].trim()));
            } else if (groupColumn.equalsIgnoreCase(CsvHelper.INCOME_BAND)) {
                group = CsvHelper.incomeBand(income);
            } else {
                group = fields[groupIndex].trim();
            }

            outKey.set(group);
            outValue.setSingle(income);
            context.write(outKey, outValue);
            context.getCounter(RecordCounter.VALID_RECORDS).increment(1);

        } catch (NumberFormatException e) {
            context.getCounter(RecordCounter.MALFORMED_LINES).increment(1);
        }
    }
}
