package gov.noaa.pfel.erddap.dataset;

import com.cohort.util.File2;
import com.cohort.util.MustBe;
import com.cohort.util.String2;
import com.cohort.util.Test;
import gov.noaa.pfel.erddap.util.EDStatic;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import tags.TagExternal;
import testDataset.EDDTestDataset;
import testDataset.Initialization;

class EDDTableFromDuckDBTests {

  @BeforeAll
  static void init() {
    Initialization.edStatic();
  }

  private static final String SF6_QUERY =
      "Flowable,Location,Year,FlowAmount,Unit&Year=2015&Location=%2200000%22"
          + "&Flowable=%22Sulfur%20hexafluoride%22&orderBy(%22FlowAmount%22)";

  private static String csv(EDDTable tedd, String query, String name) throws Throwable {
    String dir = EDStatic.config.fullTestCacheDirectory;
    String tName = tedd.makeNewFileForDapQuery(0, null, null, query, dir, name, ".csv");
    return File2.directReadFrom88591File(dir + tName);
  }

  /** The data rows of a .csv response (without the column names and units lines). */
  private static String dataRows(String csv) {
    int po = csv.indexOf('\n');
    po = csv.indexOf('\n', po + 1);
    return csv.substring(po + 1);
  }

  /** The same queries must give the same data as EDDTableFromParquetFiles for the same files. */
  @org.junit.jupiter.api.Test
  void testMatchesParquetFiles() throws Throwable {
    EDDTable duck = (EDDTable) EDDTestDataset.gettestDuckDB();
    EDDTable parquet = (EDDTable) EDDTestDataset.gettestParquet();
    String[] queries = {
      SF6_QUERY,
      // numeric constraint
      SF6_QUERY + "&FlowAmount>=3000",
      // regex constraint (applied by ERDDAP) and distinct()
      "Flowable&Year=2015&Location=%2200000%22&Flowable=~%22Perfluoro.*%22&distinct()",
      // range on a short variable and a multi-variable orderBy
      "Flowable,Class,Year,FlowAmount&Year>=2019&Year<=2020&Location=%2200000%22"
          + "&Flowable=%22Nitrogen%20trifluoride%22&orderBy(%22Year,FlowAmount%22)",
    };
    for (int q = 0; q < queries.length; q++) {
      String duckRows = dataRows(csv(duck, queries[q], "duckDB" + q));
      String parquetRows = dataRows(csv(parquet, queries[q], "duckDBParquet" + q));
      Test.ensureTrue(duckRows.length() > 0, "query=" + queries[q]);
      Test.ensureEqual(duckRows, parquetRows, "query=" + queries[q]);
    }

    // some specific results
    String results = csv(duck, SF6_QUERY, "duckDBSF6");
    Test.ensureEqual(
        String2.countAll(results, "\n"), 18, "16 rows + 2 header lines. results=\n" + results);
    Test.ensureTrue(
        results.startsWith(
            "Flowable,Location,Year,FlowAmount,Unit\n"
                + ",,,,\n"
                + "Sulfur hexafluoride,00000,2015,1109.0816946555474,kg\n"),
        "results=\n" + results);
    results = csv(duck, queries[2], "duckDBRegex");
    Test.ensureEqual(
        dataRows(results), "Perfluorocyclobutane\nPerfluoropropane\n", "results=\n" + results);
  }

  /** A query that matches nothing gives the standard "no data" error. */
  @org.junit.jupiter.api.Test
  void testNoData() throws Throwable {
    EDDTable duck = (EDDTable) EDDTestDataset.gettestDuckDB();
    Throwable t =
        Assertions.assertThrows(Throwable.class, () -> csv(duck, "Year&Year=1900", "duckDBNoData"));
    Test.ensureTrue(
        MustBe.throwableToString(t).indexOf(MustBe.THERE_IS_NO_DATA) >= 0,
        MustBe.throwableToString(t));
  }

  /** initSql statements run before the view is created, so the source can use what they make. */
  @org.junit.jupiter.api.Test
  void testInitSql() throws Throwable {
    String dir =
        Path.of(EDDTableFromDuckDBTests.class.getResource("/data/parquet/").toURI())
            .toString()
            .replace('\\', '/');
    String initSql =
        "    <initSql>CREATE MACRO one_year(y) AS TABLE SELECT * FROM read_parquet('"
            + dir
            + "/*.parquet', union_by_name = true) WHERE Year = y</initSql>\n";
    EDDTable duck =
        (EDDTable)
            EDD.oneFromXmlFragment(
                null, EDDTestDataset.xmlFragment_testDuckDB("one_year(2017)", initSql));
    String results = csv(duck, "Year&distinct()", "duckDBInitSql");
    Test.ensureEqual(results, "Year\n\n2017\n", "results=\n" + results);
  }

  /** DuckDB's spill files go in the dataset's cache directory unless initSql changes that. */
  @org.junit.jupiter.api.Test
  void testTempDirectory() throws Throwable {
    EDDTableFromDuckDB duck = (EDDTableFromDuckDB) EDDTestDataset.gettestDuckDB();
    String tempDir = tempDirectory(duck);
    Test.ensureTrue(
        tempDir.startsWith(duck.cacheDirectory() + "duckdb_tmp_"), "tempDir=" + tempDir);

    String otherDir = EDStatic.config.fullTestCacheDirectory + "duckDBOtherTmp/";
    EDDTableFromDuckDB other =
        (EDDTableFromDuckDB)
            EDD.oneFromXmlFragment(
                null,
                EDDTestDataset.xmlFragment_testDuckDB(
                    null, "    <initSql>SET temp_directory = '" + otherDir + "'</initSql>\n"));
    Test.ensureEqual(tempDirectory(other), otherDir, "");
  }

  private static String tempDirectory(EDDTableFromDuckDB duck) throws Throwable {
    try (java.sql.Connection con = duck.makeDataConnection();
        java.sql.Statement statement = con.createStatement();
        java.sql.ResultSet rs =
            statement.executeQuery("SELECT current_setting('temp_directory')")) {
      rs.next();
      return rs.getString(1);
    }
  }

  /** Requests on different threads each get their own connection to the same database. */
  @org.junit.jupiter.api.Test
  void testConcurrentRequests() throws Throwable {
    EDDTable duck = (EDDTable) EDDTestDataset.gettestDuckDB();
    String expected = csv(duck, SF6_QUERY, "duckDBSerial");
    ExecutorService pool = Executors.newFixedThreadPool(4);
    try {
      Future<?>[] futures = new Future<?>[8];
      for (int i = 0; i < futures.length; i++) {
        int ti = i;
        futures[i] =
            pool.submit(() -> {
              try {
                String results = csv(duck, SF6_QUERY, "duckDBConcurrent" + ti);
                Test.ensureEqual(results, expected, "thread #" + ti);
              } catch (Throwable t) {
                throw new Exception(t);
              }
              return null;
            });
      }
      for (Future<?> f : futures) f.get();
    } finally {
      pool.shutdown();
    }
  }

  /** Configuration errors are reported when the dataset is loaded. */
  @org.junit.jupiter.api.Test
  void testErrors() throws Throwable {
    String[][] cases = {
      // source, extraXml, part of the expected error message
      {"read_parquet('/no/such/dir/*.parquet')", "", "No files found"},
      {
        null,
        "    <dataVariable>\n"
            + "        <sourceName>NoSuchColumn</sourceName>\n"
            + "        <dataType>String</dataType>\n"
            + "        <addAttributes>\n"
            + "            <att name=\"ioos_category\">Unknown</att>\n"
            + "        </addAttributes>\n"
            + "    </dataVariable>\n",
        "NoSuchColumn"
      },
      {"", "", "'source' wasn't defined"},
    };
    boolean oUseSaxParser = EDStatic.config.useSaxParser;
    for (String[] c : cases) {
      String xml = EDDTestDataset.xmlFragment_testDuckDB(c[0], c[1]);
      if (c[0] != null && c[0].isEmpty()) xml = xml.replace("    <source></source>\n", "");

      // The SAX parser logs the error and doesn't load the dataset.
      Test.ensureTrue(EDD.oneFromXmlFragment(null, xml) == null, "case=" + c[2]);

      // The original parser throws the error.
      try {
        EDStatic.config.useSaxParser = false;
        String fXml = xml;
        Throwable t =
            Assertions.assertThrows(Throwable.class, () -> EDD.oneFromXmlFragment(null, fXml));
        String msg = MustBe.throwableToString(t);
        Test.ensureTrue(msg.indexOf(c[2]) >= 0, "case=" + c[2] + " msg=\n" + msg);
      } finally {
        EDStatic.config.useSaxParser = oUseSaxParser;
      }
    }
  }

  /** The original (non-SAX) datasets.xml parser makes an equivalent dataset. */
  @org.junit.jupiter.api.Test
  void testNonSaxParser() throws Throwable {
    String expected = csv((EDDTable) EDDTestDataset.gettestDuckDB(), SF6_QUERY, "duckDBSax");
    boolean oUseSaxParser = EDStatic.config.useSaxParser;
    try {
      EDStatic.config.useSaxParser = false;
      EDDTable duck = (EDDTable) EDDTestDataset.gettestDuckDB();
      Test.ensureEqual(csv(duck, SF6_QUERY, "duckDBNoSax"), expected, "");
    } finally {
      EDStatic.config.useSaxParser = oUseSaxParser;
    }
  }

  /** Read public Parquet files on S3 (needs internet access, and DuckDB's httpfs extension). */
  @org.junit.jupiter.api.Test
  @TagExternal
  void testS3() throws Throwable {
    String xml =
        EDDTestDataset.xmlFragment_testDuckDB(
                "read_parquet('s3://noaa-ghcn-pds/parquet/by_year/YEAR=2023/ELEMENT=TMAX/*.parquet',"
                    + " hive_partitioning = true)",
                "    <initSql>SET s3_region = 'us-east-1'</initSql>\n")
            .replaceAll("(?s)    <dataVariable>.*</dataVariable>\n", "")
            .replace(
                "</addAttributes>\n",
                "</addAttributes>\n"
                    + "    <dataVariable>\n"
                    + "        <sourceName>ID</sourceName>\n"
                    + "        <dataType>String</dataType>\n"
                    + "        <addAttributes>\n"
                    + "            <att name=\"ioos_category\">Unknown</att>\n"
                    + "        </addAttributes>\n"
                    + "    </dataVariable>\n"
                    + "    <dataVariable>\n"
                    + "        <sourceName>DATE</sourceName>\n"
                    + "        <dataType>String</dataType>\n"
                    + "        <addAttributes>\n"
                    + "            <att name=\"ioos_category\">Unknown</att>\n"
                    + "        </addAttributes>\n"
                    + "    </dataVariable>\n"
                    + "    <dataVariable>\n"
                    + "        <sourceName>DATA_VALUE</sourceName>\n"
                    + "        <dataType>int</dataType>\n"
                    + "        <addAttributes>\n"
                    + "            <att name=\"ioos_category\">Unknown</att>\n"
                    + "        </addAttributes>\n"
                    + "    </dataVariable>\n");
    EDDTable duck = (EDDTable) EDD.oneFromXmlFragment(null, xml);
    String results =
        csv(duck, "ID,DATE,DATA_VALUE&ID=%22USW00094728%22&DATE=%2220230105%22", "duckDBS3");
    Test.ensureTrue(results.indexOf("USW00094728,20230105,") >= 0, "results=\n" + results);
  }
}
