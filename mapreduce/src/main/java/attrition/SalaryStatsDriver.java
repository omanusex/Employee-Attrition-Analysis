package attrition;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.conf.Configured;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;

/**
 * DRIVER of the SalaryStats job (average, minimum and maximum monthly income per group).
 *
 * Usage:
 *   hadoop jar attrition-mapreduce.jar attrition.SalaryStatsDriver <input> <output> [column] [nocombiner]
 *
 * [column] is optional, the default is Attrition (compare employees who left with those who stayed).
 *
 * Example:
 *   hadoop jar attrition-mapreduce.jar attrition.SalaryStatsDriver \
 *       /user/hadoop/attrition/input /user/hadoop/attrition/output/salary_by_attrition
 */
public class SalaryStatsDriver extends Configured implements Tool {

    @Override
    public int run(String[] args) throws Exception {

        if (args.length < 2) {
            System.err.println("Usage: SalaryStatsDriver <input> <output> [column] [nocombiner]");
            return 2;
        }
        Path input = new Path(args[0]);
        Path output = new Path(args[1]);
        String column = (args.length > 2) ? args[2] : "Attrition";
        boolean useCombiner = !(args.length > 3 && args[3].equalsIgnoreCase("nocombiner"));

        Configuration conf = getConf();

        String header = CsvHelper.readHeader(conf, input);
        if (!CsvHelper.isValidColumn(header, column)) {
            System.err.println("Unknown column: " + column);
            return 2;
        }
        conf.set(CsvHelper.CONF_HEADER, header);
        conf.set(CsvHelper.CONF_GROUP_COLUMN, column);

        FileSystem fs = output.getFileSystem(conf);
        if (fs.exists(output)) {
            fs.delete(output, true);
        }

        Job job = Job.getInstance(conf, "Salary stats by " + column);
        job.setJarByClass(SalaryStatsDriver.class);

        job.setMapperClass(SalaryStatsMapper.class);
        if (useCombiner) {
            job.setCombinerClass(SalaryStatsCombiner.class);
        }
        job.setReducerClass(SalaryStatsReducer.class);
        job.setNumReduceTasks(1);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(SalaryStatsWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        FileInputFormat.addInputPath(job, input);
        FileOutputFormat.setOutputPath(job, output);

        long start = System.currentTimeMillis();
        boolean success = job.waitForCompletion(true);
        long millis = System.currentTimeMillis() - start;

        JobReport.print(job, "SalaryStats-" + column, input, useCombiner, millis);
        return success ? 0 : 1;
    }

    public static void main(String[] args) throws Exception {
        int exitCode = ToolRunner.run(new Configuration(), new SalaryStatsDriver(), args);
        System.exit(exitCode);
    }
}
