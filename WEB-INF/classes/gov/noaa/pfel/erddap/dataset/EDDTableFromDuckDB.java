/*
 * EDDTableFromDuckDB Copyright 2026, NOAA.
 * See the LICENSE.txt file in this file's directory.
 */
package gov.noaa.pfel.erddap.dataset;

import com.cohort.array.StringArray;
import com.cohort.util.MustBe;
import com.cohort.util.SimpleException;
import com.cohort.util.String2;
import com.cohort.util.Test;
import gov.noaa.pfel.coastwatch.util.SimpleXMLReader;
import gov.noaa.pfel.erddap.Erddap;
import gov.noaa.pfel.erddap.dataset.metadata.LocalizedAttributes;
import gov.noaa.pfel.erddap.handlers.EDDTableFromDuckDBHandler;
import gov.noaa.pfel.erddap.handlers.SaxHandlerClass;
import gov.noaa.pfel.erddap.util.EDStatic;
import gov.noaa.pfel.erddap.variable.DataVariableInfo;
import gov.noaa.pfel.erddap.variable.EDV;
import gov.noaa.pfel.erddap.variable.EDVAlt;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.duckdb.DuckDBConnection;

/**
 * This class represents a table of data that DuckDB reads, e.g., local or remote (S3) Parquet
 * files. DuckDB runs inside ERDDAP (via the DuckDB Java library), so nothing else needs to be
 * installed.
 *
 * <p>The admin specifies a DuckDB table expression in &lt;source&gt;, e.g.,
 * <tt>read_parquet('s3://bucket/path/*.parquet', hive_partitioning = true)</tt>. When the dataset
 * is loaded, ERDDAP opens an in-memory DuckDB database, runs any &lt;initSql&gt; statements (e.g.,
 * to set up S3 credentials), and creates a view of the source. Each data request then gets its own
 * connection to that database. Constraints are turned into SQL (as in EDDTableFromDatabase), so
 * DuckDB can push them down to the files and only matching rows are returned.
 *
 * <p>The in-memory database is closed when the dataset is no longer used (e.g., after it is
 * reloaded).
 */
@SaxHandlerClass(EDDTableFromDuckDBHandler.class)
public class EDDTableFromDuckDB extends EDDTableFromDatabase {

  /** The name of the view which ERDDAP creates for the source. */
  public static final String VIEW_NAME = "erddap_source";

  private static final String DRIVER_NAME = "org.duckdb.DuckDBDriver";
  private static final String IN_MEMORY_URL = "jdbc:duckdb:";

  private final DuckDBConnection baseConnection;

  /**
   * This constructs an EDDTableFromDuckDB based on the information in an .xml file.
   *
   * @param erddap if known in this context, else null
   * @param xmlReader with the &lt;erddapDatasets&gt;&lt;dataset type="EDDTableFromDuckDB"&gt;
   *     having just been read.
   * @return an EDDTableFromDuckDB. When this returns, xmlReader will have just read
   *     &lt;erddapDatasets&gt;&lt;/dataset&gt; .
   * @throws Throwable if trouble
   */
  @EDDFromXmlMethod
  public static EDDTableFromDuckDB fromXml(Erddap erddap, SimpleXMLReader xmlReader)
      throws Throwable {

    if (verbose) String2.log("\n*** constructing EDDTableFromDuckDB(xmlReader)...");
    String tDatasetID = xmlReader.attributeValue("datasetID");
    LocalizedAttributes tGlobalAttributes = null;
    ArrayList<DataVariableInfo> tDataVariables = new ArrayList<>();
    int tReloadEveryNMinutes = Integer.MAX_VALUE;
    String tAccessibleTo = null;
    String tGraphsAccessibleTo = null;
    StringArray tOnChange = new StringArray();
    String tFgdcFile = null;
    String tIso19115File = null;
    String tSosOfferingPrefix = null;
    String tSource = null;
    StringArray tInitSql = new StringArray();
    String tOrderBy[] = new String[0];
    boolean tSourceNeedsExpandedFP_EQ = true;
    String tSourceCanOrderBy = "yes";
    String tSourceCanDoDistinct = "yes";
    String tDefaultDataQuery = null;
    String tDefaultGraphQuery = null;
    String tAddVariablesWhere = null;

    // process the tags
    String startOfTags = xmlReader.allTags();
    int startOfTagsN = xmlReader.stackSize();
    int startOfTagsLength = startOfTags.length();
    while (true) {
      xmlReader.nextTag();
      String tags = xmlReader.allTags();
      String content = xmlReader.content();
      if (xmlReader.stackSize() == startOfTagsN) break; // the </dataset> tag
      String localTags = tags.substring(startOfTagsLength);

      switch (localTags) {
        case "<addAttributes>" -> tGlobalAttributes = getAttributesFromXml(xmlReader);
        case "<altitudeMetersPerSourceUnit>" ->
            throw new SimpleException(EDVAlt.stopUsingAltitudeMetersPerSourceUnit);
        case "<dataVariable>" -> tDataVariables.add(getSDADVariableFromXml(xmlReader));
        case "<accessibleTo>",
            "<addVariablesWhere>",
            "<defaultGraphQuery>",
            "<defaultDataQuery>",
            "<sosOfferingPrefix>",
            "<iso19115File>",
            "<fgdcFile>",
            "<onChange>",
            "<source>",
            "<initSql>",
            "<sourceCanDoDistinct>",
            "<sourceCanOrderBy>",
            "<sourceNeedsExpandedFP_EQ>",
            "<orderBy>",
            "<reloadEveryNMinutes>",
            "<graphsAccessibleTo>" -> {}
        case "</accessibleTo>" -> tAccessibleTo = content;
        case "</graphsAccessibleTo>" -> tGraphsAccessibleTo = content;
        case "</reloadEveryNMinutes>" -> tReloadEveryNMinutes = String2.parseInt(content);
        case "</source>" -> tSource = content;
        case "</initSql>" -> tInitSql.add(content);
        case "</orderBy>" -> {
          if (content != null && content.length() > 0) tOrderBy = String2.split(content, ',');
        }
        case "</sourceNeedsExpandedFP_EQ>" ->
            tSourceNeedsExpandedFP_EQ = String2.parseBoolean(content);
        case "</sourceCanOrderBy>" -> tSourceCanOrderBy = content;
        case "</sourceCanDoDistinct>" -> tSourceCanDoDistinct = content;
        case "</onChange>" -> tOnChange.add(content);
        case "</fgdcFile>" -> tFgdcFile = content;
        case "</iso19115File>" -> tIso19115File = content;
        case "</sosOfferingPrefix>" -> tSosOfferingPrefix = content;
        case "</defaultDataQuery>" -> tDefaultDataQuery = content;
        case "</defaultGraphQuery>" -> tDefaultGraphQuery = content;
        case "</addVariablesWhere>" -> tAddVariablesWhere = content;
        default -> xmlReader.unexpectedTagException();
      }
    }

    return new EDDTableFromDuckDB(
        tDatasetID,
        tAccessibleTo,
        tGraphsAccessibleTo,
        tOnChange,
        tFgdcFile,
        tIso19115File,
        tSosOfferingPrefix,
        tDefaultDataQuery,
        tDefaultGraphQuery,
        tAddVariablesWhere,
        tGlobalAttributes,
        tDataVariables,
        tReloadEveryNMinutes,
        tSource,
        tInitSql.toArray(),
        tOrderBy,
        tSourceNeedsExpandedFP_EQ,
        tSourceCanOrderBy,
        tSourceCanDoDistinct);
  }

  /**
   * The constructor.
   *
   * @param tSource a DuckDB table expression, e.g., <tt>read_parquet('/data/*.parquet')</tt>. The
   *     view is created with <tt>CREATE VIEW erddap_source AS SELECT * FROM [tSource]</tt>.
   * @param tInitSql SQL statements to run (in order) when the database is opened, before the view
   *     is created, e.g., to configure S3 access. May be null.
   * @see EDDTableFromDatabase#EDDTableFromDatabase for the other parameters
   * @throws Throwable if trouble
   */
  public EDDTableFromDuckDB(
      String tDatasetID,
      String tAccessibleTo,
      String tGraphsAccessibleTo,
      StringArray tOnChange,
      String tFgdcFile,
      String tIso19115File,
      String tSosOfferingPrefix,
      String tDefaultDataQuery,
      String tDefaultGraphQuery,
      String tAddVariablesWhere,
      LocalizedAttributes tAddGlobalAttributes,
      List<DataVariableInfo> tDataVariables,
      int tReloadEveryNMinutes,
      String tSource,
      String tInitSql[],
      String tOrderBy[],
      boolean tSourceNeedsExpandedFP_EQ,
      String tSourceCanOrderBy,
      String tSourceCanDoDistinct)
      throws Throwable {

    // EDDTableFromDatabase sets up the variables and makes the SQL for each request.
    // Its own connection (to an empty in-memory database) is only used to test the driver.
    super(
        tDatasetID,
        tAccessibleTo,
        tGraphsAccessibleTo,
        tOnChange,
        tFgdcFile,
        tIso19115File,
        tSosOfferingPrefix,
        tDefaultDataQuery,
        tDefaultGraphQuery,
        tAddVariablesWhere,
        tAddGlobalAttributes,
        tDataVariables,
        tReloadEveryNMinutes,
        null, // dataSourceName
        IN_MEMORY_URL,
        DRIVER_NAME,
        new String[0], // connectionProperties
        "", // catalogName
        "", // schemaName
        VIEW_NAME,
        "\"", // columnNameQuotes
        tOrderBy,
        tSourceNeedsExpandedFP_EQ,
        tSourceCanOrderBy,
        tSourceCanDoDistinct);

    className = "EDDTableFromDuckDB";
    Test.ensureNotNothing(tSource, "'source' wasn't defined.");

    // DuckDB writes spill files (for queries that need more than its memory limit) to
    // temp_directory, which otherwise is .tmp in Tomcat's working directory. Each database gets
    // its own directory in this dataset's cache directory, so an old and a new database don't
    // share one while a dataset is reloaded. DuckDB creates the directory only if a query spills,
    // and deletes it when the database is closed. initSql can still change temp_directory.
    Properties properties = new Properties();
    properties.setProperty(
        "temp_directory",
        cacheDirectory() + "duckdb_tmp_" + Long.toString(System.nanoTime(), 36) + "/");
    DuckDBConnection con =
        (DuckDBConnection) DriverManager.getConnection(IN_MEMORY_URL, properties);
    try (Statement statement = con.createStatement()) {
      if (tInitSql != null) {
        for (String sql : tInitSql) {
          if (String2.isSomething(sql)) statement.execute(sql);
        }
      }
      statement.execute("CREATE VIEW " + VIEW_NAME + " AS SELECT * FROM " + tSource);

      // Make sure the source has the columns in the dataVariables (no rows are read).
      StringBuilder sb = new StringBuilder();
      for (EDV edv : dataVariables) {
        String sourceName = edv.sourceName();
        if (sourceName.startsWith("=") || edv.isFixedValue()) continue;
        sb.append(sb.isEmpty() ? "" : ", ").append('"').append(sourceName).append('"');
      }
      if (!sb.isEmpty())
        statement.executeQuery("SELECT " + sb + " FROM " + VIEW_NAME + " LIMIT 0").close();
    } catch (Throwable t) {
      con.close();
      throw new SimpleException(
          "Error in EDDTableFromDuckDB(" + datasetID + ") constructor:\n" + t.getMessage(), t);
    }
    baseConnection = con;
    if (EDStatic.cleaner != null)
      EDStatic.cleaner.register(this, new CloseConnection(baseConnection));
  }

  /** Each data request gets its own connection to this dataset's in-memory database. */
  @Override
  protected Connection makeDataConnection() throws Throwable {
    synchronized (baseConnection) {
      return baseConnection.duplicate();
    }
  }

  /**
   * This closes the in-memory database when the dataset is garbage collected. It must not refer to
   * the dataset, or the dataset would never be collected.
   */
  private record CloseConnection(Connection connection) implements Runnable {
    @Override
    public void run() {
      try {
        connection.close();
      } catch (Throwable t) {
        String2.log(
            "Caught ERROR while closing EDDTableFromDuckDB connection:\n"
                + MustBe.throwableToString(t));
      }
    }
  }
}
