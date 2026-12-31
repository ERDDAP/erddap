package gov.noaa.pfel.erddap.dataset;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cohort.array.DoubleArray;
import com.cohort.array.StringArray;
import com.cohort.util.SimpleException;
import gov.noaa.pfel.coastwatch.pointdata.Table;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import testDataset.Initialization;

class TableWriterOrderByMMLTTBTests {
  @BeforeAll
  static void initialize() {
    Initialization.edStatic();
  }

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
    TableWriterOrderByMMLTTB.sample(0, table, "x", "y", 2);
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
    TableWriterOrderByMMLTTB.sample(0, table, "x", "y", 10);
    assertEquals(12, table.nRows());
    double[] result = ((DoubleArray) table.getColumn("x")).toArray();
    assertEquals(0, result[0]);
    assertEquals(999, result[result.length - 1]);
    for (int i = 1; i < result.length; i++) {
      assertTrue(result[i] > result[i - 1]);
      org.junit.jupiter.api.Assertions.assertNotEquals(20, result[i]);
      org.junit.jupiter.api.Assertions.assertNotEquals(30, result[i]);
    }
  }

  @Test
  void handlesShortSeriesAndRejectsInvalidArguments() {
    Table table = table(new double[] {2, 1, 0}, new double[] {2, Double.NaN, 0});
    TableWriterOrderByMMLTTB.sample(0, table, "x", "y", 5);
    assertArrayEquals(new double[] {0, 2}, ((DoubleArray) table.getColumn("x")).toArray());
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(0, table, "x", "y", 0));
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(0, table, "x", "missing", 1));
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(0, table, "x", "x", 1));
    table.addColumn("text", new StringArray(new String[] {"a", "b"}));
    assertThrows(
        SimpleException.class, () -> TableWriterOrderByMMLTTB.sample(0, table, "x", "text", 1));
  }

  @Test
  void handlesNonFiniteAndLargeCoordinates() {
    Table missing = table(new double[] {Double.NaN, 1}, new double[] {0, Double.POSITIVE_INFINITY});
    TableWriterOrderByMMLTTB.sample(0, missing, "x", "y", 2);
    assertEquals(0, missing.nRows());

    Table large = table(new double[] {0, 1, 2, 3, 4, 5}, new double[] {0, 0, 1e308, 0, 0, 0});
    TableWriterOrderByMMLTTB.sample(0, large, "x", "y", 2);
    assertArrayEquals(new double[] {0, 2, 3, 5}, ((DoubleArray) large.getColumn("x")).toArray());
  }

  @Test
  void validatesCsvArguments(@TempDir Path directory) throws Exception {
    for (String csv : new String[] {"x,y,-1", "x,y,abc", "x,y,0", "x,,2", "x,y,2,extra"}) {
      assertThrows(
          SimpleException.class,
          () ->
              new TableWriterOrderByMMLTTB(0, null, "", directory.toString(), "sample", null, csv));
    }
    try (TableWriterOrderByMMLTTB writer =
        new TableWriterOrderByMMLTTB(
            0, null, "", directory.toString(), "sample", null, " \"x\", \"y\", 2 ")) {
      assertEquals("x", writer.xName);
      assertEquals("y", writer.yName);
    }
  }

  @Test
  void samplesAcrossChunks(@TempDir Path directory) throws Throwable {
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

  @Test
  void queriesLocalDataset(@TempDir Path directory) throws Throwable {
    Files.writeString(
        directory.resolve("data.csv"), "x,y,id\n0,0,a\n1,0,b\n2,9,c\n3,0,d\n4,0,e\n5,0,f\n");
    String xml =
        """
        <dataset type="EDDTableFromAsciiFiles" datasetID="testMMLTTB%s">
          <fileDir>%s</fileDir><fileNameRegex>data.csv</fileNameRegex>
          <columnNamesRow>1</columnNamesRow><firstDataRow>2</firstDataRow>
          <addAttributes><att name="title">Sampling test</att>
            <att name="summary">Sampling test</att><att name="institution">Test</att>
            <att name="infoUrl">https://example.com/</att>
            <att name="sourceUrl">(local files)</att>
            <att name="cdm_data_type">Other</att>
          </addAttributes>
          <dataVariable><sourceName>x</sourceName><dataType>double</dataType>
            <addAttributes><att name="ioos_category">Unknown</att></addAttributes></dataVariable>
          <dataVariable><sourceName>y</sourceName><dataType>double</dataType>
            <addAttributes><att name="ioos_category">Unknown</att></addAttributes></dataVariable>
          <dataVariable><sourceName>id</sourceName><dataType>String</dataType>
            <addAttributes><att name="ioos_category">Identifier</att></addAttributes></dataVariable>
        </dataset>
        """
            .formatted(
                UUID.randomUUID().toString().replace("-", ""),
                directory.toString().replace('\\', '/').replace("&", "&amp;"));
    EDDTable dataset = (EDDTable) EDD.oneFromXmlFragment(null, xml);
    try (TableWriterAllWithMetadata writer =
        dataset.getTwawmForDapQuery(0, null, "", "x,y,id&orderByMMLTTB(\"x,y,2\")")) {
      Table result = writer.cumulativeTable();
      assertEquals(4, result.nRows());
      assertArrayEquals(new double[] {0, 2, 3, 5}, ((DoubleArray) result.getColumn("x")).toArray());
      assertArrayEquals(new double[] {0, 9, 0, 0}, ((DoubleArray) result.getColumn("y")).toArray());
      assertArrayEquals(
          new String[] {"a", "c", "d", "f"}, ((StringArray) result.getColumn("id")).toArray());
    }
    assertThrows(
        SimpleException.class,
        () -> dataset.getTwawmForDapQuery(0, null, "", "x,y&orderByMMLTTB(\"x,y,0\")"));
    for (String args : new String[] {"missing,y,2", "x,missing,2"}) {
      String query = "x,y&orderByMMLTTB(\"" + args + "\")";
      dataset.parseUserDapQuery(
          0,
          query,
          new StringArray(),
          new StringArray(),
          new StringArray(),
          new StringArray(),
          true);
      SimpleException error =
          assertThrows(
              SimpleException.class,
              () ->
                  dataset.encloseTableWriter(
                      0, true, directory.toString(), "invalid", null, "", query));
      assertTrue(error.getMessage().contains("missing"));
    }
  }
}
