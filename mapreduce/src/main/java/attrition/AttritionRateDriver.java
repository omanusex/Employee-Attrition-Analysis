package attrition;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.conf.Configured;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;

/**
 * DRIVER of the AttritionRate job: it configures the job and submits it to Hadoop (YARN).
 *
 * Usage:
 *   hadoop jar attrition-mapreduce.jar attrition.AttritionRateDriver <input> <output> <column> [nocombiner]
 *
 * <column> can be any column of the CSV (Department, JobRole, OverTime, MaritalStatus, ...)
 *          or one of the calculated columns AgeGroup and IncomeBand.
 *
 * Example:
 *   hadoop jar attrition-mapreduce.jar attrition.AttritionRateDriver \
 *       /user/hadoop/attrition/input /user/hadoop/attrition/output/department Department
 */
public class AttritionRateDriver extends Configured implements Tool {

    @Override
    public int run(String[] args) throws Exception {

        // 1) read the command line arguments
        if (args.length < 3) {
            System.err.println("Usage: AttritionRateDriver <input> <output> <column> [nocombiner]");
            return 2;
        }
        Path input = new Path(args[0]);
        Path output = new Path(args[1]);
        String column = args[2];
        boolean useCombiner = !(args.length > 3 && args[3].equalsIgnoreCase("nocombiner"));

        Configuration conf = getConf();

        // 2) read the header from HDFS and check that the column exists
        String header = CsvHelper.readHeader(conf, input);
        if (!CsvHelper.isValidColumn(header, column)) {
            System.err.println("Unknown column: " + column);
            System.err.println("Available columns: " + header + "," + CsvHelper.AGE_GROUP + "," + CsvHelper.INCOME_BAND);
            return 2;
        }

        // pass the header and the column to the Mappers
        conf.set(CsvHelper.CONF_HEADER, header);
        conf.set(CsvHelper.CONF_GROUP_COLUMN, column);

        // 3) delete the old output folder, otherwise Hadoop refuses to run the job
        FileSystem fs = output.getFileSystem(conf);
        if (fs.exists(output)) {
            fs.delete(output, true);
        }

        // 4) configure the job
        Job job = Job.getInstance(conf, "Attrition rate by " + column);
        job.setJarByClass(AttritionRateDriver.class);

        job.setMapperClass(AttritionRateMapper.class);
        if (useCombiner) {
            job.setCombinerClass(AttritionRateCombiner.class);
        }
        job.setReducerClass(AttritionRateReducer.class);
        job.setNumReduceTasks(1);   // one reducer -> one sorted result file (part-r-00000)

        // types of the Mapper output (key, value)
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(AttritionCountWritable.class);

        // types of the final output (key, value)
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        // input and output formats and paths
        job.setInputFormatClass(TextInputFormat.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        FileInputFormat.addInputPath(job, input);
        FileOutputFormat.setOutputPath(job, output);

        // 5) run the job and wait until it finishes
        long start = System.currentTimeMillis();
        boolean success = job.waitForCompletion(true);
        long millis = System.currentTimeMillis() - start;

        JobReport.print(job, "AttritionRate-" + column, input, useCombiner, millis);
        return success ? 0 : 1;
    }

    public static void main(String[] args) throws Exception {
        int exitCode = ToolRunner.run(new Configuration(), new AttritionRateDriver(), args);
        System.exit(exitCode);
    }
}
