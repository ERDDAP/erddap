package gov.noaa.pfel.erddap.dataset;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.cohort.array.DoubleArray;
import com.cohort.array.StringArray;
import com.cohort.util.SimpleException;
import gov.noaa.pfel.coastwatch.pointdata.Table;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import testDataset.Initialization;

class TableWriterOrderByMMLTTBTests {
  private static Table table(double[] x, double[] y) {
    Table table = new Table();
    table.addColumn("x", new DoubleArray(x));
    table.addColumn("y", new DoubleArray(y));
    return table;
  }

  @Test
  void selectsOriginalRowsInXOrder() {
    Table table =
        table(new double[] {8, 7, 6, 5, 4, 3, 2, 1, 0}, new double[] {0, 0, 0, 0, 10, 0, 0, 0, 0});
    table.addColumn(
        "id", new StringArray(new String[] {"8", "7", "6", "5", "4", "3", "2", "1", "0"}));
    TableWriterOrderByMMLTTB.sample(table, "x", "y", 2);
    assertArrayEquals(new double[] {0, 3, 4, 8}, ((DoubleArray) table.getColumn("x")).toArray());
    assertArrayEquals(
        new String[] {"0", "3", "4", "8"}, ((StringArray) table.getColumn("id")).toArray());
  }

  @Test
  void preselectsAndOmitsMissingValues() {
    double[] x = new double[1000];
    double[] y = new double[1000];
    for (int i = 0; i < x.length; i++) {
      x[i] = i;
      y[i] = Math.sin(i * 0.1);
    }
    x[20] = Double.NaN;
    y[30] = Double.POSITIVE_INFINITY;
    Table table = table(x, y);
    TableWriterOrderByMMLTTB.sample(table, "x", "y", 10);
    assertEquals(12, table.nRows());
    double[] result = ((DoubleArray) table.getColumn("x")).toArray();
    assertEquals(0, result[0]);
    assertEquals(999, result[result.length - 1]);
    for (int i = 1; i < result.length; i++) {
      org.junit.jupiter.api.Assertions.assertTrue(result[i] > result[i - 1]);
      org.junit.jupiter.api.Assertions.assertNotEquals(20, result[i]);
      org.junit.jupiter.api.Assertions.assertNotEquals(30, result[i]);
    }
  }

  @Test
  void handlesShortSeriesAndRejectsInvalidArguments() {
    Table table = table(new double[] {2, 1, 0}, new double[] {2, Double.NaN, 0});
    TableWriterOrderByMMLTTB.sample(table, "x", "y", 5);
    assertArrayEquals(new double[] {0, 2}, ((DoubleArray) table.getColumn("x")).toArray());
    assertThrows(SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(table, "x", "y", 0));
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(table, "x", "missing", 1));
    assertThrows(SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(table, "x", "x", 1));
    table.addColumn("text", new StringArray(new String[] {"a", "b"}));
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(table, "x", "text", 1));
  }

  @Test
  void samplesAcrossChunks(@TempDir Path directory) throws Throwable {
    Initialization.edStatic();
    Table[] result = new Table[1];
    TableWriter sink =
        new TableWriter(0, null, null, null) {
          @Override
          public void writeSome(Table table) {
            result[0] = table;
          }

          @Override
          public void finish() {}

          @Override
          public void close() {}
        };
    try (TableWriterOrderByMMLTTB writer =
        new TableWriterOrderByMMLTTB(
            0, null, null, directory.toString(), "sample", sink, "x,y,2")) {
      writer.writeSome(table(new double[] {4, 3, 2}, new double[] {10, 0, 0}));
      writer.writeSome(table(new double[] {0, 1, 5}, new double[] {0, 0, 0}));
      writer.finish();
    }
    assertEquals(4, result[0].nRows());
    assertEquals(0, result[0].getColumn(0).getDouble(0));
    assertEquals(5, result[0].getColumn(0).getDouble(3));
    assertEquals(10, result[0].getColumn(1).getDouble(2));
  }
}
