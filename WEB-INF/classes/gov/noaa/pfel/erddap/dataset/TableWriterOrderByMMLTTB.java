package gov.noaa.pfel.erddap.dataset;

import com.cohort.array.PrimitiveArray;
import com.cohort.array.StringArray;
import com.cohort.util.SimpleException;
import gov.noaa.pfel.coastwatch.pointdata.Table;
import gov.noaa.pfel.erddap.util.EDMessages.Message;
import gov.noaa.pfel.erddap.util.EDStatic;
import java.util.BitSet;

/** Selects original rows using MinMax preselection followed by LTTB. */
public class TableWriterOrderByMMLTTB extends TableWriterAll {
  private TableWriter otherTableWriter;
  final String xName;
  final String yName;
  private final int buckets;

  public TableWriterOrderByMMLTTB(
      int language,
      EDD edd,
      String history,
      String dir,
      String fileName,
      TableWriter other,
      String csv) {
    super(language, edd, history, dir, fileName);
    StringArray args = StringArray.fromCSV(csv);
    String error =
        EDStatic.simpleBilingual(language, Message.QUERY_ERROR)
            + "orderByMMLTTB requires two numeric variables and a positive bucket count.";
    if (args.size() != 3) throw new SimpleException(error);
    xName = args.get(0);
    yName = args.get(1);
    try {
      buckets = Integer.parseInt(args.get(2));
    } catch (NumberFormatException e) {
      throw new SimpleException(error);
    }
    if (xName.isEmpty()
        || yName.isEmpty()
        || xName.equals(yName)
        || buckets < 1
        || buckets > (Integer.MAX_VALUE - 2) / 4) {
      throw new SimpleException(error);
    }
    otherTableWriter = other;
  }

  // Sampling must use the complete series, so writeSome is inherited unchanged.
  @Override
  public void finish() throws Throwable {
    if (ignoreFinish) return;
    super.finish();
    Table table = cumulativeTable();
    releaseResources();
    sample(language, table, xName, yName, buckets);
    otherTableWriter.writeAllAndFinish(table);
    otherTableWriter = null;
  }

  @Override
  public void writeAllAndFinish(Table table) throws Throwable {
    if (ignoreFinish) {
      writeSome(table);
      table.removeAllRows();
      return;
    }
    sample(language, table, xName, yName, buckets);
    otherTableWriter.writeAllAndFinish(table);
    otherTableWriter = null;
  }

  @Override
  public void close() throws Exception {
    super.close();
    if (otherTableWriter != null) otherTableWriter.close();
  }

  /** Sort by x and keep the endpoints and up to one row per interior bucket. */
  static void sample(int language, Table table, String xName, String yName, int buckets) {
    int xCol = table.findColumnNumber(xName);
    int yCol = table.findColumnNumber(yName);
    String error =
        EDStatic.simpleBilingual(language, Message.QUERY_ERROR)
            + "orderByMMLTTB requires two numeric result variables and a positive bucket count.";
    if (xCol < 0
        || yCol < 0
        || xCol == yCol
        || buckets < 1
        || buckets > (Integer.MAX_VALUE - 2) / 4) throw new SimpleException(error);
    PrimitiveArray x = table.getColumn(xCol);
    PrimitiveArray y = table.getColumn(yCol);
    if (!(x.isIntegerType() || x.isFloatingPointType())
        || !(y.isIntegerType() || y.isFloatingPointType())) throw new SimpleException(error);

    int[] cols = {xCol, yCol};
    boolean converted = table.temporarilyConvertToStandardMissingValues(cols);
    try {
      table.sort(new int[] {xCol, yCol});
      BitSet valid = new BitSet(table.nRows());
      for (int i = 0; i < table.nRows(); i++) {
        if (!x.isMissingValue(i)
            && !y.isMissingValue(i)
            && Double.isFinite(x.getDouble(i))
            && Double.isFinite(y.getDouble(i))) valid.set(i);
      }
      table.justKeep(valid);
      int n = table.nRows();
      if (n <= buckets + 2) return;

      // Preselect up to four points per output bucket, in original row order.
      int[] candidates;
      if (n <= 4L * buckets + 2) {
        candidates = new int[n];
        for (int i = 0; i < n; i++) candidates[i] = i;
      } else {
        int bins = 2 * buckets;
        candidates = new int[2 * bins + 2];
        int count = 0;
        candidates[count++] = 0;
        for (int b = 0; b < bins; b++) {
          int start = 1 + (int) ((long) b * (n - 2) / bins);
          int end = 1 + (int) ((long) (b + 1) * (n - 2) / bins);
          int min = start, max = start;
          for (int i = start + 1; i < end; i++) {
            if (y.getDouble(i) < y.getDouble(min)) min = i;
            if (y.getDouble(i) > y.getDouble(max)) max = i;
          }
          candidates[count++] = Math.min(min, max);
          if (min != max) candidates[count++] = Math.max(min, max);
        }
        candidates[count++] = n - 1;
        candidates = java.util.Arrays.copyOf(candidates, count);
      }

      int m = candidates.length;
      if (m <= buckets + 2) {
        BitSet keep = new BitSet(n);
        for (int row : candidates) keep.set(row);
        table.justKeep(keep);
        return;
      }
      BitSet keep = new BitSet(n);
      int a = 0;
      keep.set(candidates[a]);
      double xScale = Math.max(Math.abs(x.getDouble(0)), Math.abs(x.getDouble(n - 1)));
      double yScale = 0;
      for (int row : candidates) yScale = Math.max(yScale, Math.abs(y.getDouble(row)));
      if (xScale == 0) xScale = 1;
      if (yScale == 0) yScale = 1;
      for (int b = 0; b < buckets; b++) {
        int start = 1 + (int) ((long) b * (m - 2) / buckets);
        int end = 1 + (int) ((long) (b + 1) * (m - 2) / buckets);
        int nextEnd = b + 1 == buckets ? m : 1 + (int) ((long) (b + 2) * (m - 2) / buckets);
        double avgX = 0, avgY = 0;
        for (int i = end; i < nextEnd; i++) {
          avgX += x.getDouble(candidates[i]) / xScale;
          avgY += y.getDouble(candidates[i]) / yScale;
        }
        avgX /= nextEnd - end;
        avgY /= nextEnd - end;
        double ax = x.getDouble(candidates[a]) / xScale, ay = y.getDouble(candidates[a]) / yScale;
        double largest = -1;
        int selected = start;
        for (int i = start; i < end; i++) {
          double area =
              Math.abs(
                  (ax - avgX) * (y.getDouble(candidates[i]) / yScale - ay)
                      - (ax - x.getDouble(candidates[i]) / xScale) * (avgY - ay));
          if (area > largest) {
            largest = area;
            selected = i;
          }
        }
        a = selected;
        keep.set(candidates[a]);
      }
      keep.set(n - 1);
      table.justKeep(keep);
    } finally {
      if (converted) table.temporarilySwitchNaNToFakeMissingValues(cols);
    }
  }
}
