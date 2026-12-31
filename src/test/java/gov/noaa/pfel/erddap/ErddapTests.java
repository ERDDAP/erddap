package gov.noaa.pfel.erddap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cohort.util.String2;
import com.cohort.util.Test;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.output.WriterOutput;
import gov.noaa.pfel.coastwatch.pointdata.Table;
import gov.noaa.pfel.erddap.dataset.EDDGrid;
import gov.noaa.pfel.erddap.dataset.EDDTable;
import gov.noaa.pfel.erddap.jte.TabledapVariable;
import gov.noaa.pfel.erddap.jte.YouAreHere;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeAll;
import tags.TagDisabledIncompleteTest;
import testDataset.EDDTestDataset;
import testDataset.Initialization;

class ErddapTests {
  @BeforeAll
  static void init() {
    Initialization.edStatic();
  }

  @org.junit.jupiter.api.Test
  void testSitemap() throws Throwable {
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    ServletOutputStream outStream = mock(ServletOutputStream.class);
    when(response.getOutputStream()).thenReturn(outStream);
    erddap.doSitemap(request, response);
    verify(response, times(1)).getOutputStream();
  }

  @org.junit.jupiter.api.Test
  void testDoFilesManifest() throws Throwable {
    String2.log("\n*** ErddapTests.testDoFilesManifest()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    // use a real ByteArrayOutputStream to capture output
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);

    String datasetID = "testDataset";
    when(request.getRequestURI()).thenReturn("/erddap/files/" + datasetID + ".manifest");

    EDDTable edd = mock(EDDTable.class);
    when(edd.datasetID()).thenReturn(datasetID);
    when(edd.accessibleViaFiles()).thenReturn(true);
    when(edd.isAccessibleTo(null)).thenReturn(true);

    Table manifestTable = new Table();
    manifestTable.addColumn("Name", new com.cohort.array.StringArray(new String[] {"file1.nc"}));
    manifestTable.addColumn(
        "URL", new com.cohort.array.StringArray(new String[] {"http://example.com/file1.nc"}));

    when(edd.getFilesUrlList(request, null, 0)).thenReturn(manifestTable);

    erddap.tableDatasetHashMap.put(datasetID, edd);
    try {
      erddap.doFiles(
          0, 1, request, response, null, "/erddap/files/".length(), "testDataset.manifest", "");
      String result = baos.toString();
      Test.ensureTrue(result.contains("file1.nc"), "Result should contain file1.nc");
      Test.ensureTrue(
          result.contains("http://example.com/file1.nc"), "Result should contain the URL");
    } finally {
      erddap.tableDatasetHashMap.remove(datasetID);
    }
  }

  /** Test Convert Nearest Data. */
  @org.junit.jupiter.api.Test
  void testConvertInterpolate() throws Throwable {
    String2.log("\n*** Erddap.testConvertInterpolate");
    Table table;
    String results, expected;
    int language = 0;
    long time;
    ConcurrentHashMap<String, EDDGrid> tGridDatasetHashMap = new ConcurrentHashMap<>();
    tGridDatasetHashMap.put("testGriddedNcFiles", (EDDGrid) EDDTestDataset.gettestGriddedNcFiles());
    // boolean oDebugMode = debugMode;
    // debugMode = true;

    // test error: no TLL table
    try {
      table =
          Erddap.interpolate(
              language, tGridDatasetHashMap, "", "testGriddedNcFiles/x_wind/Nearest/1");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(results, "Query error: TimeLatLonTable (nothing) is invalid.", "");

    // test error: no TLL rows
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n",
              "testGriddedNcFiles/x_wind/Nearest/1");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(results, "Query error: TimeLatLonTable is invalid.", "");

    // test error: no specification
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(results, "Query error: requestCSV (nothing) is invalid.", "");

    // test error: incomplete specification
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "testGriddedNcFiles");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(
        results,
        "Query error: datasetID/variable/algorithm/nearby value=\"testGriddedNcFiles\" is invalid.",
        "");

    // test error: unknown dataset
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "junk/x_wind/Nearest/1");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(results, "Error: datasetID=junk wasn't found.", "");

    // test error: unknown var
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "testGriddedNcFiles/junk/Nearest/1");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(
        results,
        "Error: destinationVariableName=junk wasn't found in datasetID=testGriddedNcFiles.",
        "");

    // test error: unknown algorithm
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "testGriddedNcFiles/x_wind/junk/1");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(
        results,
        "Query error: algorithm in testGriddedNcFiles/x_wind/junk/1 is invalid. "
            + "(must be one of Nearest, Bilinear, Mean, SD, Median, Scaled, InverseDistance, InverseDistance2, InverseDistance4, InverseDistance6)",
        "");

    // test error: unsupported nearby
    try {
      table =
          Erddap.interpolate(
              language,
              tGridDatasetHashMap,
              "ID,latitude,longitude,time\n"
                  + "TC1,33.125,176.875,2008-01-10T12Z\n"
                  + "TC1,33.125,176.900,2008-01-10T12Z\n"
                  + "TC1,33.125,177.100,2008-01-10T12Z\n"
                  + "TC1,33.125,177.125,2008-01-10T12Z\n",
              "testGriddedNcFiles/x_wind/Nearest/3");
      results = "shouldn't get here";
    } catch (Exception e) {
      results = e.getMessage();
    }
    Test.ensureEqual(
        results,
        "Query error: 'nearby' value in testGriddedNcFiles/x_wind/Nearest/3 is invalid.",
        "");

    /*
     * http://localhost:8080/cwexperimental/griddap/testGriddedNcFiles.htmlTable?
     * x_wind[(2008-01-09T12:00:00Z):1:(2008-01-10T12:00:00Z)]
     * [(0.0):1:(0.0)][(32.875):1:(33.625)][(176.625):1:(177.375)]
     * time altitude latitude longitude x_wind
     * UTC m d_north d_east m s-1
     * 2008-01-09T12:00:00Z 0.0 32.625 176.625 12.452795
     * 2008-01-09T12:00:00Z 0.0 32.625 176.875 12.282755
     * 2008-01-09T12:00:00Z 0.0 32.625 177.125 11.99785
     * 2008-01-09T12:00:00Z 0.0 32.625 177.375 12.354391
     * 2008-01-09T12:00:00Z 0.0 32.875 176.625 12.689985
     * 2008-01-09T12:00:00Z 0.0 32.875 176.875 12.002501
     * 2008-01-09T12:00:00Z 0.0 32.875 177.125 11.9996195
     * 2008-01-09T12:00:00Z 0.0 32.875 177.375 12.855539
     * 2008-01-09T12:00:00Z 0.0 33.125 176.625 13.6933
     * 2008-01-09T12:00:00Z 0.0 33.125 176.875 11.938499
     * 2008-01-09T12:00:00Z 0.0 33.125 177.125 11.453595
     * 2008-01-09T12:00:00Z 0.0 33.125 177.375 11.90157
     * 2008-01-09T12:00:00Z 0.0 33.375 176.625 13.9815
     * 2008-01-09T12:00:00Z 0.0 33.375 176.875 12.8286495
     * 2008-01-09T12:00:00Z 0.0 33.375 177.125 13.00185
     * 2008-01-09T12:00:00Z 0.0 33.375 177.375 11.661514
     * 2008-01-10T12:00:00Z 0.0 32.625 176.625 17.5809
     * 2008-01-10T12:00:00Z 0.0 32.625 176.875 20.372
     * 2008-01-10T12:00:00Z 0.0 32.625 177.125 13.870621
     * 2008-01-10T12:00:00Z 0.0 32.625 177.375 12.935455
     * 2008-01-10T12:00:00Z 0.0 32.875 176.625 15.3107
     * 2008-01-10T12:00:00Z 0.0 32.875 176.875 16.7248
     * 2008-01-10T12:00:00Z 0.0 32.875 177.125
     * 2008-01-10T12:00:00Z 0.0 32.875 177.375 6.22317
     * 2008-01-10T12:00:00Z 0.0 33.125 176.625 14.7641
     * 2008-01-10T12:00:00Z 0.0 33.125 176.875
     * 2008-01-10T12:00:00Z 0.0 33.125 177.125 5.72859
     * 2008-01-10T12:00:00Z 0.0 33.125 177.375 5.2508
     * 2008-01-10T12:00:00Z 0.0 33.375 176.625 9.068385
     * 2008-01-10T12:00:00Z 0.0 33.375 176.875 9.7424
     * 2008-01-10T12:00:00Z 0.0 33.375 177.125 4.60233
     * 2008-01-10T12:00:00Z 0.0 33.375 177.375 4.44326
     */
    // Nearest/1
    time = System.currentTimeMillis();
    table =
        Erddap.interpolate(
            language,
            tGridDatasetHashMap,
            "ID,latitude,longitude,time\n"
                + "TC1,33.125,176.875,2008-01-10T10Z\n"
                + // right on NaN
                "TC1,33.100,176.9,2008-01-10T11Z\n"
                + "TC1,33.100,177.1,2008-01-10T12Z\n"
                + "TC1,33.125,177.125,2008-01-10T13Z\n",
            "testGriddedNcFiles/x_wind/Nearest/1,testGriddedNcFiles/x_wind/Nearest/4,testGriddedNcFiles/x_wind/Bilinear/4,"
                + "testGriddedNcFiles/x_wind/Mean/4,testGriddedNcFiles/x_wind/SD,"
                + "testGriddedNcFiles/x_wind/Median/4,testGriddedNcFiles/x_wind/Scaled/4,"
                + "testGriddedNcFiles/x_wind/InverseDistance/4,testGriddedNcFiles/x_wind/InverseDistance2/4,"
                + "testGriddedNcFiles/x_wind/InverseDistance4/4,testGriddedNcFiles/x_wind/InverseDistance6/4");
    time = System.currentTimeMillis() - time;
    String2.log("elapsedTime=" + time);
    results = table.dataToString();
    expected =
        // for me, it is essential to see this layout when validating results below by
        // hand
        //
        // time [9] 2008-01-10T12Z
        // 176.625 176.875 177.125 177.375
        // ---------------------------------------
        // [493] 33.375 9.068385 9.7424 4.60233 4.44326
        // [492] 33.125 14.7641 x 5.72859 5.2508
        // [491] 32.875 15.3107 16.7248 6.22317
        // [490] 32.625 17.5809 20.372 13.870621 12.935455

        // time [8] 2008-01-09T12Z (approx data)
        // 176.625 176.875 177.125 177.375
        // ---------------------------------------
        // [493] 33.375 ... 12.82865 13.00185 11.6615
        // [492] 33.125 ... 11.9385 11.453595 11.90157
        // [491] 32.875 ... 12.0025 11.9916 12.8555
        // [490] 32.625 ...

        // nearest 4, first point: if equally close points, it picks nearby lon value
        // (since closer on globe)
        // ! all these tested with calculator
        "ID,latitude,longitude,time,testGriddedNcFiles_x_wind_Nearest_1,testGriddedNcFiles_x_wind_Nearest_4,testGriddedNcFiles_x_wind_Bilinear_4,"
            + "testGriddedNcFiles_x_wind_Mean_4,testGriddedNcFiles_x_wind_SD,testGriddedNcFiles_x_wind_Median_4,testGriddedNcFiles_x_wind_Scaled_4,"
            + "testGriddedNcFiles_x_wind_InverseDistance_4,testGriddedNcFiles_x_wind_InverseDistance2_4,testGriddedNcFiles_x_wind_InverseDistance4_4,testGriddedNcFiles_x_wind_InverseDistance6_4\n"
            + "TC1,33.125,176.875,2008-01-10T10Z,,5.72859,"
            + // right on NaN // nearest1, nearest4,
            "5.72859,"
            + // bilinear4
            "6.691106666666667,7.299908651433333,5.72859,7.735494999999999,"
            + // mean4, sd4, median4, scaled4
            "6.9171001610992295,7.108862,7.387365555555555,7.551191176470589\n"
            + // invDist, invDist2, invDist4,
            // invDist6,
            "TC1,33.1,176.9,2008-01-10T11Z,,5.72859,"
            + // close to NaN
            "6.82821100000025,"
            + "11.226695,60.458317182049974,11.226695,11.226695,"
            + // scaled4 is test of both valid nearby dataset points
            // are equidistant
            "11.226695,11.226695,11.226694999999998,11.226695\n"
            + // all invDist are same because both valid nearby
            // dataset points are equidistant, so get equal wt
            "TC1,33.1,177.1,2008-01-10T12Z,5.72859,5.72859,"
            + // close to 5.72859
            "6.82821100000025,"
            + "11.226695,60.458317182049974,11.226695,5.72859,"
            + "6.828211000000249,5.862690121951286,5.730265740627859,5.728610691270167\n"
            + // increasing wt to closest
            // dataset point: 5.72859
            "TC1,33.125,177.125,2008-01-10T13Z,5.72859,5.72859,"
            + // right on 5.72859
            "5.72859,"
            + "5.006245,0.35389629483333246,4.926565,5.72859,"
            + "5.72859,5.72859,5.72859,5.72859\n"; // all same because atm point is right on dataset
    // point
    // ok: nearest1, nearest4, mean,
    Test.ensureEqual(results, expected, "results=\n" + results);

    /*
     * http://localhost:8080/cwexperimental/griddap/testGriddedNcFiles.htmlTable?
     * x_wind[(2008-01-09T12:00:00Z)][(0.0)][(33.125):1:(33.375)][(176.875):1:(177.
     * 125)]
     * time alt lat longitude x_wind
     * UTC m deg_n deg_east m s-1
     * 2008-01-09T12:00:00Z 0.0 33.125 176.875 11.938499
     * 2008-01-09T12:00:00Z 0.0 33.125 177.125 11.453595
     * 2008-01-09T12:00:00Z 0.0 33.375 176.875 12.8286495
     * 2008-01-09T12:00:00Z 0.0 33.375 177.125 13.00185
     */

    // Nearest/8, Mean/8 (3D)
    time = System.currentTimeMillis();
    table =
        Erddap.interpolate(
            language,
            tGridDatasetHashMap,
            "ID,latitude,longitude,time\n"
                + "TC1,33.125,176.875,2008-01-10T10Z\n"
                + "TC1,33.1,176.900,2008-01-10T10Z\n"
                + "TC1,33.1,177.100,2008-01-10T10Z\n"
                + "TC1,33.125,177.125,2008-01-10T10Z\n"
                + "TC1,33.125,176.875,2008-01-10T06Z\n"
                + "TC1,33.125,176.875,2008-01-09T18Z\n"
                + "TC1,33.125,176.875,2008-01-09T12Z\n",
            "testGriddedNcFiles/x_wind/Nearest/8,testGriddedNcFiles/x_wind/Mean/8");
    time = System.currentTimeMillis() - time;
    String2.log("elapsedTime=" + time);
    results = table.dataToString();
    expected = // verified by hand
        "ID,latitude,longitude,time,testGriddedNcFiles_x_wind_Nearest_8,testGriddedNcFiles_x_wind_Mean_8\n"
            + "TC1,33.125,176.875,2008-01-10T10Z,11.938499,9.899416214285715\n"
            + "TC1,33.1,176.9,2008-01-10T10Z,5.72859,11.641267416666665\n"
            + "TC1,33.1,177.1,2008-01-10T10Z,5.72859,11.641267416666665\n"
            + "TC1,33.125,177.125,2008-01-10T10Z,5.72859,8.505438625\n"
            + // nearest: mv->next lon
            "TC1,33.125,176.875,2008-01-10T06Z,11.938499,9.899416214285715\n"
            + // nearest: mv->prev time
            "TC1,33.125,176.875,2008-01-09T18Z,11.938499,9.899416214285715\n"
            + "TC1,33.125,176.875,2008-01-09T12Z,11.938499,9.899416214285715\n";
    Test.ensureEqual(results, expected, "results=\n" + results);

    // Nearest/16, Mean/16 (2D)
    time = System.currentTimeMillis();
    table =
        Erddap.interpolate(
            language,
            tGridDatasetHashMap,
            "ID,latitude,longitude,time\n" + "TC1,33.1,176.900,2008-01-10T10Z\n",
            "testGriddedNcFiles/x_wind/Nearest/16,"
                + "testGriddedNcFiles/x_wind/Mean/4,testGriddedNcFiles/x_wind/Mean/16,testGriddedNcFiles/x_wind/Mean/36,"
                + "testGriddedNcFiles/x_wind/Mean/8,testGriddedNcFiles/x_wind/Mean/64,testGriddedNcFiles/x_wind/Mean/216");
    time = System.currentTimeMillis() - time;
    String2.log("elapsedTime=" + time);
    results = table.dataToString();
    expected = // verified by hand
        "ID,latitude,longitude,time,testGriddedNcFiles_x_wind_Nearest_16,"
            + "testGriddedNcFiles_x_wind_Mean_4,testGriddedNcFiles_x_wind_Mean_16,testGriddedNcFiles_x_wind_Mean_36,"
            + "testGriddedNcFiles_x_wind_Mean_8,testGriddedNcFiles_x_wind_Mean_64,testGriddedNcFiles_x_wind_Mean_216\n"
            + "TC1,33.1,176.9,2008-01-10T10Z,5.72859,"
            + "11.226695,11.18696507142857,9.728878844117647,"
            + // /4 /16 by hand, /36 looks good
            "11.641267416666665,11.813308039215682,14.658405367015714\n"; // look good
    Test.ensureEqual(results, expected, "results=\n" + results);

    // Scaled/x
    time = System.currentTimeMillis();
    table =
        Erddap.interpolate(
            language,
            tGridDatasetHashMap,
            "ID,latitude,longitude,time\n" + "TC1,33.1,176.900,2008-01-10T10Z\n",
            "testGriddedNcFiles/x_wind/Scaled/4,testGriddedNcFiles/x_wind/Scaled/16,testGriddedNcFiles/x_wind/Scaled/36,"
                + "testGriddedNcFiles/x_wind/Scaled/8,testGriddedNcFiles/x_wind/Scaled/64,testGriddedNcFiles/x_wind/Scaled/216");
    time = System.currentTimeMillis() - time;
    String2.log("elapsedTime=" + time);
    results = table.dataToString();
    expected = // verified by hand
        "ID,latitude,longitude,time,"
            + "testGriddedNcFiles_x_wind_Scaled_4,testGriddedNcFiles_x_wind_Scaled_16,testGriddedNcFiles_x_wind_Scaled_36,"
            + "testGriddedNcFiles_x_wind_Scaled_8,testGriddedNcFiles_x_wind_Scaled_64,testGriddedNcFiles_x_wind_Scaled_216\n"
            + "TC1,33.1,176.9,2008-01-10T10Z,"
            + "11.226695,11.26523262746242,10.791734445086393,"
            + // looks good (based on the debug msg showing pts
            // involved)
            "11.474244755147355,11.67703618746455"; // looks good (test of duplicating values
    // beyond dataset's time values)
    Test.ensureEqual(results.substring(0, expected.length()), expected, "results=\n" + results);

    // debugMode = oDebugMode;

  }

  /**
   * This is used by Bob to do simple tests of Categorize.
   *
   * @throws exception if trouble.
   */
  @org.junit.jupiter.api.Test
  void testCategorize() throws Throwable {
    /*
     * THIS IS NOT YET IMPLEMENTED
     * Erddap.verbose = true;
     * Erddap.reallyVerbose = true;
     * EDD.testVerboseOn();
     * String baseUrl = EDStatic.erddapUrl + "/categorize/";
     * String expected = "cwwcNDBCMet";
     * String expected2, query, results;
     * String2.log("\n*** Erddap.testCategorize\n" +
     * "This assumes localhost ERDDAP is running with at least cwwcNDBCMet.");
     * int po;
     *
     * //test valid search string, values are case-insensitive
     * query = "";
     * String goodQueries[] = {
     * "&searchFor=CWWCndbc",
     * "&protocol=TAbleDAp",
     * "&standard_name=sea_surface_WAVE_significant_height",
     * "&minLat=0&maxLat=45",
     * "&minLon=-135&maxLon=-120",
     * "&minTime=now-20years&maxTime=now-19years"};
     * for (int i = 0; i < goodQueries.length; i++) {
     * query += goodQueries[i];
     * results = SSR.getUrlResponseStringUnchanged(htmlUrl + query);
     * Test.ensureTrue(results.indexOf(expected) >= 0, "i=" + i + " results=\n" +
     * results);
     * results = SSR.getUrlResponseStringUnchanged(csvUrl + query);
     * Test.ensureTrue(results.indexOf(expected) >= 0, "i=" + i + " results=\n" +
     * results);
     * }
     *
     * //valid for .html but error for .csv: protocol
     * query = "&searchFor=CWWCndbc&protocol=gibberish";
     * results = SSR.getUrlResponseStringUnchanged(htmlUrl + query);
     * Test.ensureTrue(results.indexOf(expected) >= 0, "results=\n" + results);
     * try {
     * results = SSR.getUrlResponseStringUnchanged(csvUrl + query);
     * } catch (Throwable t) {
     * results = t.toString();
     * }
     * expected2 =
     * "(Error {\n" +
     * "    code=404;\n" +
     * "    message=\"Not Found: Your query produced no matching results. (protocol=gibberish)\";\n"
     * +
     * "})";
     * Test.ensureTrue(results.indexOf(expected2) >= 0, "results=\n" +
     * String2.annotatedString(results));
     */ }

  /**
   * This asks you to try accessing media files in public and private AWS S3 buckets. It was a
   * project to get this to work.
   */
  @org.junit.jupiter.api.Test
  @TagDisabledIncompleteTest
  void testAwsS3MediaFiles() {
    // String2.pressEnterToContinue("\n*** Erddap.testAwsS3MediaFiles()\n" +
    // "Try to view (and restart in the middle) the small.mp4 and other video,
    // audio, and image files in\n" +
    // "testMediaFiles, testPrivateAwsS3MediaFiles and testPublicAwsS3MediaFiles.\n"
    // +
    // "It was hard to get the public and private AWS S3 datasets working
    // correctly.\n");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertIndexJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertIndexJte()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);
    when(request.getRequestURI()).thenReturn("/erddap/convert/index.html");
    when(request.getParameter("jte")).thenReturn("true");

    java.util.Map<String, Object> attributes = new java.util.HashMap<>();
    doAnswer(
            invocation -> {
              String key = invocation.getArgument(0);
              Object val = invocation.getArgument(1);
              attributes.put(key, val);
              return null;
            })
        .when(request)
        .setAttribute(anyString(), any());
    when(request.getAttribute(anyString()))
        .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));

    erddap.doConvert(
        0, 1, request, response, null, "convert/index.html", "/erddap/convert/".length(), "");
    String result = baos.toString(java.nio.charset.StandardCharsets.UTF_8);
    Test.ensureTrue(
        result.contains("ERDDAP has some simple forms to help you do some common conversions."),
        "Missing convertHtml text");
    Test.ensureTrue(
        result.contains("/convert/oceanicAtmosphericAcronyms.html"), "Missing acronyms link");
    Test.ensureTrue(result.contains("/convert/fipscounty.html"), "Missing fips county link");
    Test.ensureTrue(result.contains("/convert/interpolate.html"), "Missing interpolate link");
    Test.ensureTrue(result.contains("/convert/keywords.html"), "Missing keywords link");
    Test.ensureTrue(result.contains("/convert/time.html"), "Missing time link");
    Test.ensureTrue(result.contains("/convert/units.html"), "Missing units link");
    Test.ensureTrue(result.contains("/convert/color.html"), "Missing color link");
    Test.ensureTrue(result.contains("/convert/urls.html"), "Missing urls link");
    Test.ensureTrue(
        result.contains("/convert/oceanicAtmosphericVariableNames.html"),
        "Missing variable names link");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertIndexLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertIndexLegacy()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);
    when(request.getRequestURI()).thenReturn("/erddap/convert/index.html");
    when(request.getParameter("jte")).thenReturn("false");

    erddap.doConvert(
        0, 1, request, response, null, "convert/index.html", "/erddap/convert/".length(), "");
    String result = baos.toString(java.nio.charset.StandardCharsets.UTF_8);
    Test.ensureTrue(
        result.contains("ERDDAP has some simple forms to help you do some common conversions."),
        "Missing convertHtml text in legacy");
    Test.ensureTrue(
        result.contains("/convert/oceanicAtmosphericAcronyms.html"),
        "Missing acronyms link in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag in legacy");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertIndexJteMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertIndexJteMultiLanguage()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);
    when(request.getRequestURI()).thenReturn("/erddap/fr/convert/index.html");
    when(request.getParameter("jte")).thenReturn("true");

    java.util.Map<String, Object> attributes = new java.util.HashMap<>();
    doAnswer(
            invocation -> {
              String key = invocation.getArgument(0);
              Object val = invocation.getArgument(1);
              attributes.put(key, val);
              return null;
            })
        .when(request)
        .setAttribute(anyString(), any());
    when(request.getAttribute(anyString()))
        .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        request,
        response,
        null,
        "convert/index.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = baos.toString(java.nio.charset.StandardCharsets.UTF_8);
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_HTML, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French convertHtml text");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertIndexJteAuthenticated() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertIndexJteAuthenticated()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);
    when(request.getRequestURI()).thenReturn("/erddap/convert/index.html");
    when(request.getParameter("jte")).thenReturn("true");

    java.util.Map<String, Object> attributes = new java.util.HashMap<>();
    doAnswer(
            invocation -> {
              String key = invocation.getArgument(0);
              Object val = invocation.getArgument(1);
              attributes.put(key, val);
              return null;
            })
        .when(request)
        .setAttribute(anyString(), any());
    when(request.getAttribute(anyString()))
        .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));

    String prevAuth = gov.noaa.pfel.erddap.util.EDStatic.config.authentication;
    gov.noaa.pfel.erddap.util.EDStatic.config.authentication = "custom";
    try {
      erddap.doConvert(
          0,
          1,
          request,
          response,
          "tester@noaa.gov",
          "convert/index.html",
          "/erddap/convert/".length(),
          "");
      String result = baos.toString(java.nio.charset.StandardCharsets.UTF_8);
      Test.ensureTrue(
          result.contains("ERDDAP has some simple forms to help you do some common conversions."),
          "Missing convertHtml text");
      Test.ensureTrue(result.contains("tester@noaa.gov"), "Missing user in header");
      Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
    } finally {
      gov.noaa.pfel.erddap.util.EDStatic.config.authentication = prevAuth;
    }
  }

  @org.junit.jupiter.api.Test
  void testDoConvertRedirect() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertRedirect()");
    Erddap erddap = new Erddap();
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    when(request.getRequestURI()).thenReturn("/erddap/convert");

    erddap.doConvert(0, 1, request, response, null, "convert", "/erddap/convert".length(), "");
    verify(response, times(1))
        .sendRedirect(org.mockito.ArgumentMatchers.contains("/convert/index.html"));
  }

  @org.junit.jupiter.api.Test
  void testConvertLinksModel() {
    String2.log("\n*** ErddapTests.testConvertLinksModel()");
    var links =
        gov.noaa.pfel.erddap.jte.Convert.getConverterLinks("http://localhost:8080/erddap", 0);
    Test.ensureEqual(links.size(), 9, "Should have exactly 9 converter links");
    for (var link : links) {
      Test.ensureTrue(
          link.url.startsWith("http://localhost:8080/erddap/convert/"),
          "URL must start with convert/");
      Test.ensureTrue(String2.isSomething(link.text), "Link text must not be empty");
      Test.ensureTrue(String2.isSomething(link.description), "Link description must not be empty");
    }
  }

  private record MockWebContext(
      HttpServletRequest request,
      HttpServletResponse response,
      java.io.ByteArrayOutputStream baos) {
    public String getOutput() {
      return baos.toString(java.nio.charset.StandardCharsets.UTF_8);
    }
  }

  private MockWebContext createMockWebContext(String uri, boolean jte) throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    ServletOutputStream outStream =
        new ServletOutputStream() {
          @Override
          public boolean isReady() {
            return true;
          }

          @Override
          public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}

          @Override
          public void write(int b) throws java.io.IOException {
            baos.write(b);
          }
        };
    when(response.getOutputStream()).thenReturn(outStream);
    when(request.getRequestURI()).thenReturn(uri);
    when(request.getParameter("jte")).thenReturn(String.valueOf(jte));

    java.util.Map<String, Object> attributes = new java.util.HashMap<>();
    doAnswer(
            invocation -> {
              String key = invocation.getArgument(0);
              Object val = invocation.getArgument(1);
              attributes.put(key, val);
              return null;
            })
        .when(request)
        .setAttribute(anyString(), any());
    when(request.getAttribute(anyString()))
        .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));

    return new MockWebContext(request, response, baos);
  }

  @org.junit.jupiter.api.Test
  void testDoConvertURLsJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertURLsJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/urls.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/urls.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Out-of-Date URLs into Up-to-Date URLs"),
        "Missing Convert URLs title");
    Test.ensureTrue(result.contains("convert/urls.html"), "Missing form action");
    Test.ensureTrue(result.contains("<textarea name=\"text\""), "Missing text textarea");
    Test.ensureTrue(result.contains("Convert"), "Missing convert button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertURLsWithQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertURLsWithQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/urls.html", true);

    String query = "text=Check+ftp%3A%2F%2Feclipse.ncdc.noaa.gov%2Fpub%2FOI-daily%2Fdaily-sst.pdf";
    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/urls.html",
        "/erddap/convert/".length(),
        query);
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Out-of-Date URLs into Up-to-Date URLs"),
        "Missing Convert URLs title");
    Test.ensureTrue(
        result.contains("https://journals.ametsoc.org/doi/full/10.1175/2007JCLI1824.1"),
        "Missing converted URL result");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertURLsLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertURLsLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/urls.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/urls.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Out-of-Date URLs into Up-to-Date URLs"),
        "Missing Convert URLs title in legacy");
    Test.ensureTrue(result.contains("<textarea name=\"text\""), "Missing textarea in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertColorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertColorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/color.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/color.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert value to color from colorbar"), "Missing Color converter title");
    Test.ensureTrue(result.contains("Define the Colorbar:"), "Missing define colorbar section");
    Test.ensureTrue(result.contains("Rainbow"), "Missing Rainbow palette option");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertColorWithQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertColorWithQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/color.html", true);

    String query = "value=10&p=Rainbow&pc=C&ps=linear&pMin=0&pMax=20&pSec=10";
    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/color.html",
        "/erddap/convert/".length(),
        query);
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert value to color from colorbar"), "Missing Color converter title");
    Test.ensureTrue(result.contains("Value color:"), "Missing Value color section");
    Test.ensureTrue(result.contains("Hex:"), "Missing Hex color label");
    Test.ensureTrue(result.contains("RGB:"), "Missing RGB color label");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertColorLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertColorLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/color.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/color.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert value to color from colorbar"),
        "Missing Color converter title in legacy");
    Test.ensureTrue(
        result.contains("Define the Colorbar:"), "Missing define colorbar section in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertURLsJteMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertURLsJteMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/urls.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/urls.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_URLS, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French convert URLs title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertColorJteMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertColorJteMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/color.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/color.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_COLORS_MESSAGE, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French color converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertColorErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertColorErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/color.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/color.html",
        "/erddap/convert/".length(),
        "value=not_a_number");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Invalid Input or Parameters"), "Missing warning for invalid parameters");
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/time.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("Convert a String Time"), "Missing Convert Time title");
    Test.ensureTrue(result.contains("convert/time.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"toNumeric\""), "Missing toNumeric form");
    Test.ensureTrue(result.contains("name=\"toString\""), "Missing toString form");
    Test.ensureTrue(result.contains("name=\"cleanString\""), "Missing cleanString form");
    Test.ensureTrue(result.contains("name=\"cleanUnits\""), "Missing cleanUnits form");
    Test.ensureTrue(result.contains("value=\"Convert\""), "Missing Convert button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeWithQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeWithQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/time.html", true);

    String query = "stringTime=2020-01-01T00%3A00%3A00Z&units=seconds+since+1970-01-01";
    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/convert/".length(),
        query);
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("Convert a String Time"), "Missing Convert Time title");
    Test.ensureTrue(result.contains("1577836800"), "Missing converted time numeric value");
    Test.ensureTrue(result.contains("class=\"N successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/time.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert a String Time"), "Missing Convert Time title in legacy");
    Test.ensureTrue(result.contains("convert/time.html"), "Missing form action in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/time.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_TIME, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French time converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/time.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/convert/".length(),
        "stringTime=invalid_time_format&units=seconds+since+1970-01-01");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertTimeXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertTimeXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/time.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/time.html",
        "/erddap/convert/".length(),
        "stringTime=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E&units=%22%3E%3Cscript%3Ealert(2)%3C%2Fscript%3E");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in stringTime input value");
    Test.ensureTrue(
        !result.contains("<script>alert(2)</script>"), "Reflected XSS in units input value");
    Test.ensureTrue(
        result.contains(com.cohort.util.XML.encodeAsHTMLAttribute("\"><script>alert(1)</script>")),
        "Attribute not escaped with XML.encodeAsHTMLAttribute");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertUnitsJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertUnitsJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/units.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/units.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("Convert UDUNITS"), "Missing Convert Units title");
    Test.ensureTrue(result.contains("convert/units.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"getUcum\""), "Missing getUcum form");
    Test.ensureTrue(result.contains("name=\"getUdunits\""), "Missing getUdunits form");
    Test.ensureTrue(
        result.contains("name=\"standarizeUdunits\""), "Missing standarizeUdunits form");
    Test.ensureTrue(result.contains("value=\"Convert to UCUM\""), "Missing Convert to UCUM button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertUnitsWithQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertUnitsWithQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/units.html", true);

    String query = "UDUNITS=degC%2Fmeter";
    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/units.html",
        "/erddap/convert/".length(),
        query);
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("Convert UDUNITS"), "Missing Convert Units title");
    Test.ensureTrue(
        result.contains("UDUNITS \"degC/meter\" &rarr; UCUM \"Cel.m-1\""),
        "Missing converted units result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertUnitsLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertUnitsLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/units.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/units.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("Convert Units"), "Missing Convert Units title in legacy");
    Test.ensureTrue(result.contains("Convert to UCUM"), "Missing Convert to UCUM in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertUnitsMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertUnitsMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/units.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/units.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_UNITS, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French units converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert a FIPS County Code"), "Missing Convert FIPS County title");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag in FIPS County page");
    Test.ensureTrue(
        result.contains("requires that JavaScript be enabled"),
        "Missing noscript message in FIPS County page");
    Test.ensureTrue(result.contains("convert/fipscounty.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"getCounty\""), "Missing getCounty form");
    Test.ensureTrue(result.contains("name=\"getCode\""), "Missing getCode form");
    Test.ensureTrue(result.contains("value=\"Convert\""), "Missing Convert button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyWithCodeQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyWithCodeQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "code=06053");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("06053 = CA, Monterey"), "Missing converted county result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyWithCountyQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyWithCountyQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "county=CA%2C+Monterey");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("CA, Monterey = 06053"), "Missing converted code result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "code=99999");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert FIPS County"), "Missing Convert FIPS County title in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/fipscounty.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_FIPS_COUNTY, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French FIPS converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertFipsCountyXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertFipsCountyXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/fipscounty.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/fipscounty.html",
        "/erddap/convert/".length(),
        "code=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E%22");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in code input value");
    Test.ensureTrue(
        result.contains(
            com.cohort.util.XML.encodeAsHTMLAttribute("\"><script>alert(1)</script>\"")),
        "Attribute not escaped with XML.encodeAsHTMLAttribute");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert a CF Standard Name"), "Missing Convert Keywords title");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag in Keywords page");
    Test.ensureTrue(
        result.contains("requires that JavaScript be enabled"),
        "Missing noscript message in Keywords page");
    Test.ensureTrue(result.contains("convert/keywords.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"getGCMD\""), "Missing getGCMD form");
    Test.ensureTrue(result.contains("name=\"getCF\""), "Missing getCF form");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsWithCfQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsWithCfQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "cf=air_density");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("air_density ="), "Missing converted CF result");
    Test.ensureTrue(
        result.contains(
            "Earth Science &gt; Atmosphere &gt; Atmospheric Pressure &gt; Static Pressure"),
        "Missing GCMD keyword match");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsWithGcmdQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsWithGcmdQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "gcmd=Earth+Science+%3E+Atmosphere+%3E+Atmospheric+Pressure+%3E+Static+Pressure");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("air_density"), "Missing converted CF standard name");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "cf=invalid_standard_name");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Keywords"), "Missing Convert Keywords title in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/keywords.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_KEYWORDS, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French keywords converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertKeywordsXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertKeywordsXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/keywords.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/keywords.html",
        "/erddap/convert/".length(),
        "cf=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E%22");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in cf input value");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert a Common Oceanic/Atmospheric Acronym to/from a Full Name"),
        "Missing Convert Oceanic/Atmospheric Acronyms title");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag in Acronyms page");
    Test.ensureTrue(
        result.contains("requires that JavaScript be enabled"),
        "Missing noscript message in Acronyms page");
    Test.ensureTrue(
        result.contains("convert/oceanicAtmosphericAcronyms.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"getFullName\""), "Missing getFullName form");
    Test.ensureTrue(result.contains("name=\"getAcronym\""), "Missing getAcronym form");
    Test.ensureTrue(result.contains("value=\"Convert\""), "Missing Convert button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsWithAcronymQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsWithAcronymQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "acronym=NOAA");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("NOAA = National Oceanic and Atmospheric Administration"),
        "Missing converted acronym result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsWithFullNameQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsWithFullNameQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "fullName=National+Oceanic+and+Atmospheric+Administration");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("National Oceanic and Atmospheric Administration = NOAA"),
        "Missing converted full name result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "acronym=INVALIDXYZ");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Oceanic/Atmospheric Acronyms"),
        "Missing Convert Oceanic/Atmospheric Acronyms title in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/fr/convert/oceanicAtmosphericAcronyms.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_OA_ACRONYMS_TO_FROM, frenchLang);
    Test.ensureTrue(result.contains(expectedFrenchMsg), "Missing French acronyms converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAAcronymsXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAAcronymsXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericAcronyms.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericAcronyms.html",
        "/erddap/convert/".length(),
        "acronym=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E%22");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in acronym input value");
    Test.ensureTrue(
        result.contains(
            com.cohort.util.XML.encodeAsHTMLAttribute("\"><script>alert(1)</script>\"")),
        "Attribute not escaped with XML.encodeAsHTMLAttribute");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert a Common Oceanic/Atmospheric Variable Name to/from a Full Name"),
        "Missing Convert Oceanic/Atmospheric Variable Names title");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag in Variable Names page");
    Test.ensureTrue(
        result.contains("requires that JavaScript be enabled"),
        "Missing noscript message in Variable Names page");
    Test.ensureTrue(
        result.contains("convert/oceanicAtmosphericVariableNames.html"), "Missing form action");
    Test.ensureTrue(result.contains("name=\"getFullName\""), "Missing getFullName form");
    Test.ensureTrue(result.contains("name=\"getVariableName\""), "Missing getVariableName form");
    Test.ensureTrue(result.contains("value=\"Convert\""), "Missing Convert button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesWithVariableNameQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesWithVariableNameQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "variableName=sst");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("sst = Sea Surface Temperature"), "Missing converted variable name result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesWithFullNameQueryJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesWithFullNameQueryJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "fullName=Sea+Surface+Temperature");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Sea Surface Temperature = sst"), "Missing converted full name result");
    Test.ensureTrue(result.contains("class=\"successColor\""), "Missing successColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesErrorJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesErrorJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "variableName=INVALIDXYZ");
    String result = ctx.getOutput();
    Test.ensureTrue(result.contains("class=\"warningColor\""), "Missing warningColor class");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Convert Oceanic/Atmospheric Variable Names"),
        "Missing Convert Oceanic/Atmospheric Variable Names title in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/fr/convert/oceanicAtmosphericVariableNames.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_OA_VARIABLE_NAMES_TO_FROM,
            frenchLang);
    Test.ensureTrue(
        result.contains(expectedFrenchMsg), "Missing French variable names converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertOAVariableNamesXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertOAVariableNamesXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx =
        createMockWebContext("/erddap/convert/oceanicAtmosphericVariableNames.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/oceanicAtmosphericVariableNames.html",
        "/erddap/convert/".length(),
        "variableName=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E%22");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in variableName input value");
    Test.ensureTrue(
        result.contains(
            com.cohort.util.XML.encodeAsHTMLAttribute("\"><script>alert(1)</script>\"")),
        "Attribute not escaped with XML.encodeAsHTMLAttribute");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertInterpolateJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertInterpolateJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/interpolate.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/interpolate.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Interpolate Values From Gridded Dataset Values"),
        "Missing Convert Interpolate title");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag in Interpolate page");
    Test.ensureTrue(
        result.contains("requires that JavaScript be enabled"),
        "Missing noscript message in Interpolate page");
    Test.ensureTrue(result.contains("convert/interpolate.html"), "Missing form action");
    Test.ensureTrue(
        result.contains("name=\"TimeLatLonTable\""), "Missing TimeLatLonTable textarea");
    Test.ensureTrue(result.contains("name=\"requestCSV\""), "Missing requestCSV input");
    Test.ensureTrue(result.contains("value=\"Convert\""), "Missing Convert button");
    Test.ensureTrue(result.contains("name=\"comma\""), "Missing comma button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertInterpolateLegacy() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertInterpolateLegacy()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/interpolate.html", false);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/interpolate.html",
        "/erddap/convert/".length(),
        "");
    String result = ctx.getOutput();
    Test.ensureTrue(
        result.contains("Interpolate Values From Gridded Dataset Values"),
        "Missing Convert Interpolate title in legacy");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertInterpolateMultiLanguage() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertInterpolateMultiLanguage()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/fr/convert/interpolate.html", true);

    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    erddap.doConvert(
        frenchLang,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/interpolate.html",
        "/erddap/fr/convert/".length(),
        "");
    String result = ctx.getOutput();
    String expectedFrenchMsg =
        gov.noaa.pfel.erddap.util.EDStatic.messages.get(
            gov.noaa.pfel.erddap.util.EDMessages.Message.CONVERT_INTERPOLATE, frenchLang);
    Test.ensureTrue(
        result.contains(expectedFrenchMsg), "Missing French interpolate converter title");
    Test.ensureTrue(result.contains("/fr/convert/"), "Missing French language in URLs");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testDoConvertInterpolateXssProtectionJte() throws Throwable {
    String2.log("\n*** ErddapTests.testDoConvertInterpolateXssProtectionJte()");
    Erddap erddap = new Erddap();
    MockWebContext ctx = createMockWebContext("/erddap/convert/interpolate.html", true);

    erddap.doConvert(
        0,
        1,
        ctx.request(),
        ctx.response(),
        null,
        "convert/interpolate.html",
        "/erddap/convert/".length(),
        "requestCSV=%22%3E%3Cscript%3Ealert(1)%3C%2Fscript%3E%22");
    String result = ctx.getOutput();
    Test.ensureTrue(
        !result.contains("<script>alert(1)</script>"), "Reflected XSS in requestCSV input value");
    Test.ensureTrue(
        result.contains(
            com.cohort.util.XML.encodeAsHTMLAttribute("\"><script>alert(1)</script>\"")),
        "Attribute not escaped with XML.encodeAsHTMLAttribute");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteDasSection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteDasSection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    // Test English
    java.io.StringWriter sw = new java.io.StringWriter();
    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("language", 0);
    params.put("dasContent", "Attributes {\n NC_GLOBAL {\n  String title \"Test Title\";\n }\n}");
    engine.render("components/das_section.jte", params, new WriterOutput(sw));
    String result = sw.toString();
    Test.ensureTrue(result.contains("<hr>"), "Missing <hr> in DAS section");
    Test.ensureTrue(result.contains("id=\"DAS\""), "Missing id=DAS anchor");
    Test.ensureTrue(result.contains("href=\"#DAS\""), "Missing href=#DAS bookmark link");
    Test.ensureTrue(
        result.contains("<pre style=\"white-space:pre-wrap;\">"), "Missing preformatted block");
    Test.ensureTrue(result.contains("String title \"Test Title\";"), "Missing DAS content");
    Test.ensureTrue(
        result.contains(
            gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                gov.noaa.pfel.erddap.util.EDMessages.Message.DAS_TITLE, 0)),
        "Missing English DAS title");

    // Test French localization
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang >= 0) {
      java.io.StringWriter swFr = new java.io.StringWriter();
      params.put("language", frenchLang);
      engine.render("components/das_section.jte", params, new WriterOutput(swFr));
      String resFr = swFr.toString();
      Test.ensureTrue(
          resFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.DAS_TITLE, frenchLang)),
          "Missing French DAS title");
    }

    // Test HTML escaping / XSS safety in dasContent
    java.io.StringWriter swXss = new java.io.StringWriter();
    params.put("language", 0);
    params.put(
        "dasContent",
        "Attributes {\n NC_GLOBAL {\n  String comment \"<script>alert(1)</script>\";\n }\n}");
    engine.render("components/das_section.jte", params, new WriterOutput(swXss));
    String resXss = swXss.toString();
    Test.ensureTrue(
        !resXss.contains("<script>alert(1)</script>"), "dasContent should escape HTML tags");
    Test.ensureTrue(
        resXss.contains("&lt;script&gt;alert(1)&lt;/script&gt;"),
        "dasContent missing escaped script tag");

    // Test Table.writeDAS(..., false) + das_section.jte does not double-escape
    Table dasTable = new Table();
    dasTable.globalAttributes().add("title", "Test Title & <tag>");
    java.io.StringWriter rawDasSw = new java.io.StringWriter();
    dasTable.writeDAS(rawDasSw, "s", false);
    java.io.StringWriter swNoDouble = new java.io.StringWriter();
    params.put("dasContent", rawDasSw.toString());
    engine.render("components/das_section.jte", params, new WriterOutput(swNoDouble));
    String resNoDouble = swNoDouble.toString();
    Test.ensureTrue(
        resNoDouble.contains("String title \"Test Title &amp; &lt;tag&gt;\";"),
        "Expected single-escaped DAS content, got: " + resNoDouble);
    Test.ensureTrue(
        !resNoDouble.contains("&amp;amp;") && !resNoDouble.contains("&amp;lt;"),
        "DAS content must not be double-escaped: " + resNoDouble);
  }

  @org.junit.jupiter.api.Test
  void testJteDapInstructions() throws Throwable {
    String2.log("\n*** ErddapTests.testJteDapInstructions()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    // Test tabledap instructions
    java.io.StringWriter swTable = new java.io.StringWriter();
    java.util.Map<String, Object> paramsTable = new java.util.HashMap<>();
    paramsTable.put("protocol", "tabledap");
    paramsTable.put("language", 0);
    paramsTable.put("tErddapUrl", "https://erddap.example.org/erddap");
    paramsTable.put("dapBase", "https://erddap.example.org/erddap/tabledap/");
    paramsTable.put(
        "exampleHref", "https://erddap.example.org/erddap/tabledap/erdGlobecBottle.htmlTable?time");
    paramsTable.put(
        "exampleText",
        "https://erddap.example.org/erddap/tabledap/erdGlobecBottle.htmlTable?time&amp;time&gt;=2020-01-01");
    paramsTable.put(
        "queryExplanationHtml",
        "Thus, the query is often a comma-separated list of desired variable names.");
    paramsTable.put("longDapDescription", "<p>Tabledap allows you to request a data subset.</p>");
    engine.render("components/dap_instructions.jte", paramsTable, new WriterOutput(swTable));
    String resTable = swTable.toString();
    Test.ensureTrue(resTable.contains("Using tabledap"), "Missing Using tabledap title");
    Test.ensureTrue(
        resTable.contains("Tabledap request URLs must be in the form"),
        "Missing tabledap URL form notice");
    Test.ensureTrue(
        resTable.contains("href=\"https://erddap.example.org/erddap/tabledap/documentation.html\""),
        "Missing tabledap documentation link");
    Test.ensureTrue(
        resTable.contains("Tabledap allows you to request a data subset."),
        "Missing long description");
    Test.ensureTrue(
        resTable.contains(
            "<kbd>https://erddap.example.org/erddap/tabledap/erdGlobecBottle.htmlTable?time&amp;time&gt;=2020-01-01</kbd>"),
        "exampleText should not be double-escaped");
    Test.ensureTrue(
        !resTable.contains("&amp;gt;"), "exampleText must not double-escape HTML entities");

    // Test griddap instructions
    java.io.StringWriter swGrid = new java.io.StringWriter();
    java.util.Map<String, Object> paramsGrid = new java.util.HashMap<>();
    paramsGrid.put("protocol", "griddap");
    paramsGrid.put("language", 0);
    paramsGrid.put("tErddapUrl", "https://erddap.example.org/erddap");
    paramsGrid.put("dapBase", "https://erddap.example.org/erddap/griddap/");
    paramsGrid.put(
        "exampleHref",
        "https://erddap.example.org/erddap/griddap/jplMURSST41.htmlTable?analysed_sst");
    paramsGrid.put(
        "exampleText",
        "https://erddap.example.org/erddap/griddap/jplMURSST41.htmlTable?analysed_sst");
    paramsGrid.put(
        "queryExplanationHtml",
        "Thus, the query is often a data variable name followed by [(start):stride:(stop)].");
    paramsGrid.put("longDapDescription", "<p>Griddap allows you to request a grid subset.</p>");
    engine.render("components/dap_instructions.jte", paramsGrid, new WriterOutput(swGrid));
    String resGrid = swGrid.toString();
    Test.ensureTrue(resGrid.contains("Using griddap"), "Missing Using griddap title");
    Test.ensureTrue(
        resGrid.contains("griddap request URLs must be in the form"),
        "Missing griddap URL form notice");
    Test.ensureTrue(
        resGrid.contains("href=\"https://erddap.example.org/erddap/griddap/documentation.html\""),
        "Missing griddap documentation link");

    // Test French localization
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang >= 0) {
      java.io.StringWriter swTableFr = new java.io.StringWriter();
      paramsTable.put("language", frenchLang);
      engine.render("components/dap_instructions.jte", paramsTable, new WriterOutput(swTableFr));
      String resTableFr = swTableFr.toString();
      Test.ensureTrue(
          resTableFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.USING_TABLEDAP, frenchLang)),
          "Missing French tabledap instructions title");

      java.io.StringWriter swGridFr = new java.io.StringWriter();
      paramsGrid.put("language", frenchLang);
      engine.render("components/dap_instructions.jte", paramsGrid, new WriterOutput(swGridFr));
      String resGridFr = swGridFr.toString();
      Test.ensureTrue(
          resGridFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.USING_GRIDDAP, frenchLang)),
          "Missing French griddap instructions title");
    }
  }

  @org.junit.jupiter.api.Test
  void testJteFileTypeSelector() throws Throwable {
    String2.log("\n*** ErddapTests.testJteFileTypeSelector()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    // Test default .htmlTable selected
    java.io.StringWriter sw = new java.io.StringWriter();
    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("tErddapUrl", "https://erddap.example.org/erddap");
    params.put("protocol", "tabledap");
    params.put("language", 0);
    params.put(
        "dataFileTypeDescriptions",
        java.util.List.of(
            ".htmlTable - View a standard HTML table in your browser.",
            ".csv - Download a comma-separated values text file.",
            ".nc - Download a NetCDF file."));
    params.put("defaultFileTypeOption", ".htmlTable");
    engine.render("components/file_type_selector.jte", params, new WriterOutput(sw));
    String result = sw.toString();
    Test.ensureTrue(result.contains("File type:"), "Missing File type label");
    Test.ensureTrue(
        result.contains(
            "href=\"https://erddap.example.org/erddap/tabledap/documentation.html#fileType\""),
        "Missing fileType documentation link");
    Test.ensureTrue(
        result.contains("<select name=\"fileType\" size=\"1\""),
        "Missing select element with name fileType");
    Test.ensureTrue(
        result.contains(
            "value=\".htmlTable - View a standard HTML table in your browser.\" selected"),
        "Default option .htmlTable should be selected");
    Test.ensureTrue(
        result.contains("value=\".csv - Download a comma-separated values text file.\""),
        "Missing .csv option");

    // Test alternative .csv selection
    java.io.StringWriter swCsv = new java.io.StringWriter();
    params.put("defaultFileTypeOption", ".csv");
    engine.render("components/file_type_selector.jte", params, new WriterOutput(swCsv));
    String resCsv = swCsv.toString();
    Test.ensureTrue(
        resCsv.contains("value=\".csv - Download a comma-separated values text file.\" selected"),
        "Option .csv should be selected");

    // Verify escaping of quotes in dataFileTypeDescriptions
    java.io.StringWriter swQuotes = new java.io.StringWriter();
    params.put(
        "dataFileTypeDescriptions",
        java.util.List.of(
            ".das - View the dataset's metadata.",
            ".parquet - Metadata contains column names (\"column_names\")."));
    params.put("defaultFileTypeOption", ".das");
    engine.render("components/file_type_selector.jte", params, new WriterOutput(swQuotes));
    String resQuotes = swQuotes.toString();
    Test.ensureTrue(
        resQuotes.contains(
            "<option value=\".das - View the dataset&#39;s metadata.\" selected>.das - View the dataset's metadata.</option>"),
        "Missing or mismatched .das option: " + resQuotes);
    Test.ensureTrue(
        resQuotes.contains(
            "<option value=\".parquet - Metadata contains column names (&#34;column_names&#34;).\">.parquet - Metadata contains column names (\"column_names\").</option>"),
        "Missing or mismatched .parquet option: " + resQuotes);

    // Data and image file types are in separate, labeled groups
    java.io.StringWriter swGroups = new java.io.StringWriter();
    params.put(
        "dataFileTypeDescriptions",
        java.util.List.of(
            ".csv - Download a comma-separated values text file.",
            ".nc - Download a NetCDF file."));
    params.put(
        "imageFileTypeDescriptions",
        java.util.List.of(
            ".geotif - View a .tif image file with a map.",
            ".png - View a .png image file with a graph or map."));
    params.put("defaultFileTypeOption", ".png");
    engine.render("components/file_type_selector.jte", params, new WriterOutput(swGroups));
    String resGroups = swGroups.toString();
    int dataGroup = resGroups.indexOf("<optgroup label=\"Data file types\">");
    int imageGroup = resGroups.indexOf("<optgroup label=\"Image file types\">");
    Test.ensureTrue(dataGroup >= 0, "Missing data file types group: " + resGroups);
    Test.ensureTrue(
        imageGroup > dataGroup, "Missing or misplaced image file types group: " + resGroups);
    Test.ensureTrue(
        resGroups.indexOf(".nc - Download a NetCDF file.") < imageGroup,
        ".nc should be in the data group: " + resGroups);
    Test.ensureTrue(
        resGroups.indexOf(".geotif - View a .tif image file with a map.") > imageGroup,
        ".geotif should be in the image group: " + resGroups);
    Test.ensureTrue(
        resGroups.contains("value=\".png - View a .png image file with a graph or map.\" selected"),
        "Default option .png in the image group should be selected: " + resGroups);

    // An empty list leaves out its group
    java.io.StringWriter swNoImages = new java.io.StringWriter();
    params.put("imageFileTypeDescriptions", java.util.List.of());
    params.put("defaultFileTypeOption", ".csv");
    engine.render("components/file_type_selector.jte", params, new WriterOutput(swNoImages));
    String resNoImages = swNoImages.toString();
    Test.ensureTrue(
        resNoImages.contains("<optgroup label=\"Data file types\">"),
        "Missing data file types group: " + resNoImages);
    Test.ensureTrue(
        !resNoImages.contains("Image file types"),
        "Image group should be left out when there are no image types: " + resNoImages);

    // Test French localization
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang >= 0) {
      java.io.StringWriter swFr = new java.io.StringWriter();
      params.put("language", frenchLang);
      engine.render("components/file_type_selector.jte", params, new WriterOutput(swFr));
      String resFr = swFr.toString();
      Test.ensureTrue(
          resFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.EDD_FILE_TYPE, frenchLang)),
          "Missing French File type label");
      Test.ensureTrue(
          resFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.MORE_INFORMATION, frenchLang)),
          "Missing French More Information label");
      Test.ensureTrue(
          resFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.EDD_DATA_FILE_TYPES, frenchLang)),
          "Missing French data file types label");
    }
  }

  @org.junit.jupiter.api.Test
  void testJteFormActions() throws Throwable {
    String2.log("\n*** ErddapTests.testJteFormActions()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    // Test tabledap in English
    java.io.StringWriter sw = new java.io.StringWriter();
    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("protocol", "tabledap");
    params.put("tErddapUrl", "https://erddap.example.org/erddap");
    params.put("language", 0);
    params.put("loggedInAs", "");
    params.put("request", null);
    params.put("javaScript", "updateUrl();");
    engine.render("components/form_actions.jte", params, new WriterOutput(sw));
    String result = sw.toString();
    Test.ensureTrue(
        result.contains("type=\"button\" name=\"getUrl\""), "Missing getUrl button input");
    Test.ensureTrue(result.contains("type=\"text\" name=\"tUrl\""), "Missing tUrl text input");
    Test.ensureTrue(result.contains("maxlength=\"1000\""), "Missing maxlength 1000 on tUrl");
    Test.ensureTrue(
        result.contains("Documentation&nbsp;/&nbsp;Bypass&nbsp;this&nbsp;form"),
        "Missing doc bypass text");
    Test.ensureTrue(
        result.contains("title=\"tabledap documentation\""), "Missing tabledap doc title");
    Test.ensureTrue(
        result.contains("href=\"https://erddap.example.org/erddap/tabledap/documentation.html\""),
        "Missing tabledap doc href");
    Test.ensureTrue(result.contains("type=\"button\" name=\"submit1\""), "Missing submit1 button");
    Test.ensureTrue(
        result.contains("onclick=\"updateUrl();\""), "Missing onclick on getUrl button");
    Test.ensureTrue(
        result.contains("onclick=\"updateUrl();if (result.length > 0) window.location=result;\""),
        "Missing onclick on submit1 button");
    Test.ensureTrue(
        result.contains("(Please be patient. It may take a while to get the data.)"),
        "Missing patient data notice");
    Test.ensureTrue(result.contains("QuestionMark.png"), "Missing tooltip QuestionMark.png image");

    // Test griddap actions
    java.io.StringWriter swGrid = new java.io.StringWriter();
    params.put("protocol", "griddap");
    engine.render("components/form_actions.jte", params, new WriterOutput(swGrid));
    String resGrid = swGrid.toString();
    Test.ensureTrue(
        resGrid.contains("title=\"griddap documentation\""), "Missing griddap doc title");
    Test.ensureTrue(
        resGrid.contains("href=\"https://erddap.example.org/erddap/griddap/documentation.html\""),
        "Missing griddap doc href");

    // Test French localization
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang >= 0) {
      java.io.StringWriter swFr = new java.io.StringWriter();
      params.put("language", frenchLang);
      engine.render("components/form_actions.jte", params, new WriterOutput(swFr));
      String resFr = swFr.toString();
      Test.ensureTrue(
          resFr.contains(
              gov.noaa.pfel.erddap.util.EDStatic.messages.get(
                  gov.noaa.pfel.erddap.util.EDMessages.Message.SUBMIT, frenchLang)),
          "Missing French Submit label");
      Test.ensureTrue(resFr.contains("Soumettre"), "Missing French Soumettre button text");
      Test.ensureTrue(resFr.contains("Génér"), "Missing French Génér text");
    }
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapForm() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapForm()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<TabledapVariable> variables = new java.util.ArrayList<>();
    variables.add(
        new TabledapVariable(
            0,
            "longitude",
            "longitude (degrees_east)",
            true,
            ">=",
            "-125.0",
            "<=",
            "-120.0",
            "numeric constraint",
            false,
            null,
            0,
            "-180.0",
            "180.0",
            true,
            "<div class=\"slider\">[slider0]</div>"));
    variables.add(
        new TabledapVariable(
            1,
            "latitude",
            "latitude (degrees_north)",
            true,
            ">=",
            "30.0",
            "<=",
            "35.0",
            "numeric constraint",
            false,
            null,
            0,
            "-90.0",
            "90.0",
            true,
            "<div class=\"slider\">[slider1]</div>"));
    variables.add(
        new TabledapVariable(
            2,
            "station",
            "station (Station Identifier)",
            true,
            "=",
            "\"station_1\"",
            "<=",
            "",
            "string constraint",
            true,
            new String[] {"station_1", "station_2", "station_3"},
            0,
            "",
            "",
            false,
            ""));
    variables.add(
        new TabledapVariable(
            3,
            "sst",
            "sst (sea surface temperature, degree_C)",
            false,
            ">=",
            "10.0",
            "<=",
            "25.0",
            "numeric constraint",
            false,
            null,
            0,
            "0.0",
            "35.0",
            false,
            ""));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP Home Page",
            java.util.List.of("tabledap", "Data Access Form"),
            java.util.List.of(tErddapUrl + "/tabledap/index.html"),
            "<img src=\"" + tErddapUrl + "/images/QuestionMark.png\" alt=\"?\">");

    java.util.List<String> fileTypeDescriptions =
        java.util.List.of(
            ".htmlTable - View a standard HTML table in your browser.",
            ".csv - Download a comma-separated values text file.",
            ".json - Download JSON format data.");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", 0);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "tabledap/test_dataset.html");
    params.put("request", null);
    params.put(
        "datasetInfoHtml",
        "<table class=\"compact nowrap\"><tr><td>Dataset Title: Test Dataset</td></tr></table>");
    params.put("formName", "form1");
    params.put("variables", variables);
    params.put("operators", java.util.List.of("=", "!=", "<", "<=", ">", ">=", "=~"));
    params.put("hasDistinctOptions", true);
    params.put(
        "checkAllJs",
        "form1.varch0.checked=true;form1.varch1.checked=true;form1.varch2.checked=true;form1.varch3.checked=true;");
    params.put(
        "uncheckAllJs",
        "form1.varch0.checked=false;form1.varch1.checked=false;form1.varch2.checked=false;form1.varch3.checked=false;");
    params.put("addVariablesWhereHtml", "");
    params.put(
        "functionHtml",
        "<table class=\"compact W\"><tr><td><strong>Functions</strong></td></tr><tr><td><input"
            + " type=\"checkbox\" name=\"distinct\" value=\"true\"> distinct()</td></tr></table>");
    params.put("dataFileTypeDescriptions", fileTypeDescriptions);
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "<script>/* sliders */</script>");
    params.put("dasContent", "Attributes {\n NC_GLOBAL {\n  String title \"Test Title\";\n }\n}");
    params.put("dapBase", tErddapUrl + "/tabledap/");
    params.put("exampleHref", tErddapUrl + "/tabledap/test_dataset.htmlTable?time,sst");
    params.put("exampleText", "test_dataset.htmlTable?time,sst");
    params.put("longDapDescription", "<p>Long description of tabledap</p>");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    // Verify main page structure and layout
    Test.ensureTrue(result.contains("<!DOCTYPE html>"), "Missing DOCTYPE");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
    Test.ensureTrue(result.contains("wz_dragdrop.js"), "Missing wz_dragdrop.js script");
    Test.ensureTrue(result.contains("wz_tooltip.js"), "Missing wz_tooltip.js script");
    Test.ensureTrue(
        result.contains("class=\"standard_width\""), "Missing standard_width container");

    // Verify breadcrumbs and tooltip help
    Test.ensureTrue(result.contains("ERDDAP"), "Missing ERDDAP link");
    Test.ensureTrue(result.contains("tabledap"), "Missing tabledap link");
    Test.ensureTrue(result.contains("Data Access Form"), "Missing Data Access Form title");
    Test.ensureTrue(result.contains("alt=\"?\""), "Missing help tooltip image");

    // Verify dataset info and noscript
    Test.ensureTrue(
        result.contains("Dataset Title: Test Dataset"), "Missing datasetInfoHtml content");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript tag");

    // Verify form and percentEncode
    Test.ensureTrue(
        result.contains("<form action=\"\" method=\"get\" name=\"form1\">"), "Missing form tag");
    Test.ensureTrue(result.contains("function percentEncode(s)"), "Missing percentEncode function");

    // Verify table headers
    Test.ensureTrue(result.contains("Variable"), "Missing Variable header");
    Test.ensureTrue(result.contains("name=\"CheckAll\""), "Missing CheckAll button");
    Test.ensureTrue(result.contains("name=\"UncheckAll\""), "Missing UncheckAll button");
    Test.ensureTrue(result.contains("Optional<br>Constraint #1"), "Missing Constraint 1 header");
    Test.ensureTrue(result.contains("Optional<br>Constraint #2"), "Missing Constraint 2 header");
    Test.ensureTrue(result.contains("Minimum"), "Missing Minimum header");
    Test.ensureTrue(result.contains("or a List of Values"), "Missing or a list of values header");
    Test.ensureTrue(result.contains("Maximum"), "Missing Maximum header");

    // Verify variables table content
    Test.ensureTrue(result.contains("name=\"varch0\""), "Missing varch0 input");
    Test.ensureTrue(result.contains("value=\"longitude\""), "Missing longitude variable value");
    Test.ensureTrue(result.contains("name=\"op0_0\""), "Missing op0_0 select");
    Test.ensureTrue(result.contains("name=\"val0_0\""), "Missing val0_0 input");
    Test.ensureTrue(result.contains("value=\"-125.0\""), "Missing val0_0 value");
    Test.ensureTrue(result.contains("[slider0]"), "Missing slider0 html");

    // Verify distinct options
    Test.ensureTrue(result.contains("name=\"dis2\""), "Missing dis2 select for station");
    Test.ensureTrue(
        result.contains("value=\"station_1\" selected>station_1</option>"),
        "Missing station_1 option");
    Test.ensureTrue(result.contains("minus.gif"), "Missing minus.gif button");
    Test.ensureTrue(result.contains("plus.gif"), "Missing plus.gif button");

    // Verify functions section
    Test.ensureTrue(result.contains("name=\"distinct\""), "Missing distinct checkbox");

    // Verify embedded Batch 1 shared components
    Test.ensureTrue(result.contains("name=\"fileType\""), "Missing fileType selector component");
    Test.ensureTrue(
        result.contains("name=\"getUrl\""), "Missing getUrl button in form_actions component");
    Test.ensureTrue(
        result.contains("name=\"tUrl\""), "Missing tUrl field in form_actions component");
    Test.ensureTrue(
        result.contains("name=\"submit1\""), "Missing submit1 button in form_actions component");
    Test.ensureTrue(
        result.contains("onclick=\"updateUrl();\""), "Missing updateUrl onclick on getUrl");
    Test.ensureTrue(result.contains("id=\"DAS\""), "Missing DAS anchor in das_section component");
    Test.ensureTrue(result.contains("String title \"Test Title\";"), "Missing DAS content");
    Test.ensureTrue(
        result.contains("id=\"instructions\""),
        "Missing instructions anchor in dap_instructions component");
    Test.ensureTrue(
        result.contains("Tabledap request URLs must be in the form"),
        "Missing DAP instructions text");
    Test.ensureTrue(
        result.contains(
            "Thus, the query is often a comma-separated list of desired variable names"),
        "Missing query explanation text");
    Test.ensureTrue(result.contains("/* sliders */"), "Missing sliderScriptHtml");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapFormFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapFormFrench()");
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang < 0) return;

    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<TabledapVariable> variables = new java.util.ArrayList<>();
    variables.add(
        new TabledapVariable(
            0,
            "longitude",
            "longitude (degrees_east)",
            true,
            ">=",
            "-125.0",
            "<=",
            "-120.0",
            "numeric constraint",
            false,
            null,
            0,
            "-180.0",
            "180.0",
            false,
            ""));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("tabledap", "Formulaire d'accès aux données"),
            java.util.List.of(tErddapUrl + "/fr/tabledap/index.html"),
            "");

    java.util.List<String> fileTypeDescriptions =
        java.util.List.of(".htmlTable - Afficher un tableau HTML standard");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", frenchLang);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "tabledap/test_dataset.html");
    params.put("request", null);
    params.put("datasetInfoHtml", "");
    params.put("formName", "form1");
    params.put("variables", variables);
    params.put("operators", java.util.List.of("=", "!=", "<", "<=", ">", ">=", "=~"));
    params.put("hasDistinctOptions", false);
    params.put("checkAllJs", "form1.varch0.checked=true;");
    params.put("uncheckAllJs", "form1.varch0.checked=false;");
    params.put("addVariablesWhereHtml", "");
    params.put("functionHtml", "");
    params.put("dataFileTypeDescriptions", fileTypeDescriptions);
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "");
    params.put("dasContent", "Attributes {\n}");
    params.put("dapBase", tErddapUrl + "/tabledap/");
    params.put("exampleHref", tErddapUrl + "/tabledap/test_dataset.htmlTable");
    params.put("exampleText", "test_dataset.htmlTable");
    params.put("longDapDescription", "");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    // Verify French localization
    Test.ensureTrue(result.contains("Variable"), "Missing French Variable header");
    Test.ensureTrue(result.contains("Soumettre"), "Missing French Soumettre button text");
    Test.ensureTrue(result.contains("Vérifie"), "Missing French Vérifie tout button");
    Test.ensureTrue(result.contains("Décocher"), "Missing French Décocher tout button");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapFormXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapFormXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<TabledapVariable> variables = new java.util.ArrayList<>();
    variables.add(
        new TabledapVariable(
            0,
            "xssVar\"><script>alert(1)</script>",
            "xssLabel &lt;script&gt;",
            true,
            ">=",
            "\"<script>alert('val0')</script>\"",
            "<=",
            "\"<script>alert('val1')</script>\"",
            "tooltip <script>alert('tip')</script>",
            true,
            new String[] {"opt1\"><script>alert(2)</script>", "opt2"},
            0,
            "<script>min</script>",
            "<script>max</script>",
            false,
            ""));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("tabledap", "DAF"),
            java.util.List.of(tErddapUrl + "/tabledap/index.html"),
            "");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", 0);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "tabledap/test.html");
    params.put("request", null);
    params.put("datasetInfoHtml", "");
    params.put("formName", "form1");
    params.put("variables", variables);
    params.put("operators", java.util.List.of("=", "!=", "<", "<=", ">", ">=", "=~"));
    params.put("hasDistinctOptions", true);
    params.put("checkAllJs", "");
    params.put("uncheckAllJs", "");
    params.put("addVariablesWhereHtml", "");
    params.put("functionHtml", "");
    params.put("dataFileTypeDescriptions", java.util.List.of(".htmlTable - HTML"));
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "");
    params.put("dasContent", "Attributes {\n String title \"<script>alert('das')</script>\";\n}");
    params.put("dapBase", tErddapUrl + "/tabledap/");
    params.put("exampleHref", tErddapUrl + "/tabledap/test.htmlTable");
    params.put("exampleText", "test.htmlTable");
    params.put("longDapDescription", "");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    // Verify all injected script tags are escaped or neutralized
    Test.ensureTrue(!result.contains("<script>alert(1)</script>"), "Variable name unescaped");
    Test.ensureTrue(!result.contains("<script>alert('val0')</script>"), "val0 unescaped");
    Test.ensureTrue(!result.contains("<script>alert('val1')</script>"), "val1 unescaped");
    Test.ensureTrue(!result.contains("<script>alert(2)</script>"), "Distinct option unescaped");
    Test.ensureTrue(!result.contains("<script>alert('das')</script>"), "DAS content unescaped");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert('das')&lt;/script&gt;"),
        "DAS content escaped properly");
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapFormBasic() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapFormBasic()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<gov.noaa.pfel.erddap.jte.GriddapAxisVariable> axisVariables =
        new java.util.ArrayList<>();
    axisVariables.add(
        new gov.noaa.pfel.erddap.jte.GriddapAxisVariable(
            0,
            "time",
            "time (Centered Time, UTC)",
            "<img alt=\"info\" src=\"info.png\">",
            true,
            "2026-01-01T00:00:00Z",
            "1",
            "2026-01-01T00:00:00Z",
            "time has 10 values<br>ranging from 2025-12-23T00:00:00Z to 2026-01-01T00:00:00Z",
            10,
            "1 day (even)",
            "<div>[slider0]</div>"));
    axisVariables.add(
        new gov.noaa.pfel.erddap.jte.GriddapAxisVariable(
            1,
            "latitude",
            "latitude (degrees_north)",
            "<img alt=\"info\" src=\"info.png\">",
            true,
            "-89.99",
            "1",
            "89.99",
            "latitude has 180 values",
            180,
            "1.0 (even)",
            "<div>[slider1]</div>"));

    java.util.List<gov.noaa.pfel.erddap.jte.GriddapDataVariable> dataVariables =
        new java.util.ArrayList<>();
    dataVariables.add(
        new gov.noaa.pfel.erddap.jte.GriddapDataVariable(
            0,
            "analysed_sst",
            "analysed_sst (Analysed Sea Surface Temperature, degree_C)",
            "<img alt=\"info\" src=\"info.png\">",
            true));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("griddap", "Data Access Form"),
            java.util.List.of(tErddapUrl + "/griddap/index.html"),
            "");

    java.util.List<String> fileTypeDescriptions =
        java.util.List.of(
            ".htmlTable - View a UTF-8 .html web page with the data in a table.",
            ".nc - Download a NetCDF-3 binary file.",
            ".parquet - Download as a parquet file. Metadata contains column names (\"column_names\").");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", 0);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "griddap/jplMURSST41.html");
    params.put("request", null);
    params.put("datasetInfoHtml", "<h1>Test Grid Dataset</h1>");
    params.put("formName", "form1");
    params.put("axisVariables", axisVariables);
    params.put("dataVariables", dataVariables);
    params.put("checkAllJs", "form1.dvar0.checked=true;");
    params.put("uncheckAllJs", "form1.dvar0.checked=false;");
    params.put("dataFileTypeDescriptions", fileTypeDescriptions);
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "<script>/* sliders */</script>");
    params.put(
        "dasContent", "Attributes {\n  NC_GLOBAL {\n    String title \"Test & <Grid>\";\n  }\n}");
    params.put("dapBase", tErddapUrl + "/griddap/");
    params.put(
        "exampleHref",
        tErddapUrl + "/griddap/jplMURSST41.htmlTable?analysed_sst%5B(2002-06-01T09:00:00Z)%5D");
    params.put(
        "exampleText",
        tErddapUrl + "/griddap/jplMURSST41.htmlTable?analysed_sst[(2002-06-01T09:00:00Z)]");
    params.put("noHyperExample", "analysed_sst");
    params.put("dimNamesExample", "[time][latitude][longitude]");
    params.put("longDapDescription", "<p>Griddap long description</p>");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    // Verify layout, scripts, and form structure
    Test.ensureTrue(result.contains("<!DOCTYPE html>"), "Missing DOCTYPE");
    Test.ensureTrue(result.contains("wz_dragdrop.js"), "Missing wz_dragdrop.js");
    Test.ensureTrue(result.contains("<h1>Test Grid Dataset</h1>"), "Missing datasetInfoHtml");
    Test.ensureTrue(
        result.contains("<form action=\"\" method=\"get\" name=\"form1\">"), "Missing form1");

    // Verify axis table headers and inputs
    Test.ensureTrue(result.contains("Dimensions"), "Missing Dimensions header");
    Test.ensureTrue(result.contains("Start"), "Missing Start header");
    Test.ensureTrue(result.contains("Stride"), "Missing Stride header");
    Test.ensureTrue(result.contains("Stop"), "Missing Stop header");
    Test.ensureTrue(result.contains("Size"), "Missing Size header");
    Test.ensureTrue(result.contains("Spacing"), "Missing Spacing header");
    Test.ensureTrue(result.contains("name=\"avar0\""), "Missing avar0 input");
    Test.ensureTrue(result.contains("time (Centered Time, UTC)"), "Missing time displayName");
    Test.ensureTrue(result.contains("name=\"start0\""), "Missing start0 input");
    Test.ensureTrue(result.contains("name=\"stride0\""), "Missing stride0 input");
    Test.ensureTrue(result.contains("name=\"stop0\""), "Missing stop0 input");
    Test.ensureTrue(result.contains("1 day (even)"), "Missing spacing description");
    Test.ensureTrue(result.contains("[slider0]"), "Missing slider0 html");

    // Verify data variables and CheckAll/UncheckAll
    Test.ensureTrue(result.contains("name=\"CheckAll\""), "Missing CheckAll button");
    Test.ensureTrue(result.contains("name=\"UncheckAll\""), "Missing UncheckAll button");
    Test.ensureTrue(result.contains("name=\"dvar0\""), "Missing dvar0 input");
    Test.ensureTrue(
        result.contains("analysed_sst (Analysed Sea Surface Temperature, degree_C)"),
        "Missing data variable displayName");

    // Verify embedded Batch 1 shared components
    Test.ensureTrue(result.contains("name=\"fileType\""), "Missing fileType selector component");
    Test.ensureTrue(
        result.contains("(&#34;column_names&#34;)"),
        "fileType attribute quotes should be HTML-escaped");
    Test.ensureTrue(result.contains("Just generate the URL:"), "Missing Just generate the URL:");
    Test.ensureTrue(result.contains("name=\"getUrl\""), "Missing getUrl button");
    Test.ensureTrue(result.contains("name=\"tUrl\""), "Missing tUrl field");
    Test.ensureTrue(result.contains("name=\"submit1\""), "Missing submit1 button");
    Test.ensureTrue(result.contains("id=\"DAS\""), "Missing DAS section");
    Test.ensureTrue(
        result.contains("String title \"Test &amp; &lt;Grid&gt;\";"),
        "DAS content should be single-escaped");
    Test.ensureTrue(
        !result.contains("&amp;lt;") && !result.contains("&amp;amp;"),
        "Must not double-escape HTML entities");
    Test.ensureTrue(result.contains("id=\"instructions\""), "Missing instructions section");
    Test.ensureTrue(
        result.contains("griddap request URLs must be in the form"),
        "Missing griddap instructions header");
    Test.ensureTrue(result.contains("<kbd>analysed_sst</kbd>"), "Missing noHyperExample");
    Test.ensureTrue(
        result.contains("<kbd>[time][latitude][longitude]</kbd>"), "Missing dimNamesExample");
    Test.ensureTrue(result.contains("/* sliders */"), "Missing sliderScriptHtml");

    // Verify no double-escaped HTML entities (matching JettyTests.checkForUncaughtSpecialText)
    java.util.Set<String> doubleEscaped =
        String2.extractAllCaptureGroupsAsHashSet(result, "(&amp;[a-zA-Z]+?;)", 1);
    Test.ensureTrue(
        doubleEscaped.isEmpty(), "Found unexpected double-escaped entities: " + doubleEscaped);
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapFormFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapFormFrench()");
    int frenchLang = gov.noaa.pfel.erddap.util.TranslateMessages.languageCodeList.indexOf("fr");
    if (frenchLang < 0) return;

    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<gov.noaa.pfel.erddap.jte.GriddapAxisVariable> axisVariables =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapAxisVariable(
                0,
                "time",
                "time (UTC)",
                "",
                true,
                "2026-01-01",
                "1",
                "2026-01-01",
                "tip",
                1,
                "(1)",
                ""));
    java.util.List<gov.noaa.pfel.erddap.jte.GriddapDataVariable> dataVariables =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapDataVariable(0, "sst", "sst (C)", "", true));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("griddap", "Formulaire d'accès aux données"),
            java.util.List.of(tErddapUrl + "/fr/griddap/index.html"),
            "");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", frenchLang);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "griddap/test_grid.html");
    params.put("request", null);
    params.put("datasetInfoHtml", "");
    params.put("formName", "form1");
    params.put("axisVariables", axisVariables);
    params.put("dataVariables", dataVariables);
    params.put("checkAllJs", "form1.dvar0.checked=true;");
    params.put("uncheckAllJs", "form1.dvar0.checked=false;");
    params.put("dataFileTypeDescriptions", java.util.List.of(".htmlTable - HTML"));
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "");
    params.put("dasContent", "Attributes {\n}");
    params.put("dapBase", tErddapUrl + "/griddap/");
    params.put("exampleHref", tErddapUrl + "/griddap/test_grid.htmlTable");
    params.put("exampleText", "test_grid.htmlTable");
    params.put("noHyperExample", "sst");
    params.put("dimNamesExample", "[time]");
    params.put("longDapDescription", "");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("Soumettre"), "Missing French Soumettre button text");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapFormXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapFormXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.List<gov.noaa.pfel.erddap.jte.GriddapAxisVariable> axisVariables =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapAxisVariable(
                0,
                "axis\"><script>alert(1)</script>",
                "axisLabel <script>alert('disp')</script>",
                "",
                true,
                "\"<script>alert('start')</script>\"",
                "\"<script>alert('stride')</script>\"",
                "\"<script>alert('stop')</script>\"",
                "tooltip <script>alert('tip')</script>",
                10,
                "<script>alert('spacing')</script>",
                ""));
    java.util.List<gov.noaa.pfel.erddap.jte.GriddapDataVariable> dataVariables =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapDataVariable(
                0,
                "dvar\"><script>alert(2)</script>",
                "dataLabel <script>alert('dvar')</script>",
                "",
                true));

    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("griddap", "DAF"),
            java.util.List.of(tErddapUrl + "/griddap/index.html"),
            "");

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", 0);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "griddap/test.html");
    params.put("request", null);
    params.put("datasetInfoHtml", "");
    params.put("formName", "form1");
    params.put("axisVariables", axisVariables);
    params.put("dataVariables", dataVariables);
    params.put("checkAllJs", "");
    params.put("uncheckAllJs", "");
    params.put("dataFileTypeDescriptions", java.util.List.of(".htmlTable - HTML"));
    params.put("defaultFileTypeOption", ".htmlTable");
    params.put("javaScript", "updateUrl();");
    params.put("sliderScriptHtml", "");
    params.put("dasContent", "Attributes {\n String title \"<script>alert('das')</script>\";\n}");
    params.put("dapBase", tErddapUrl + "/griddap/");
    params.put("exampleHref", tErddapUrl + "/griddap/test.htmlTable");
    params.put("exampleText", "test.htmlTable");
    params.put("noHyperExample", "<script>alert('nohyper')</script>");
    params.put("dimNamesExample", "<script>alert('dims')</script>");
    params.put("longDapDescription", "");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_form.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(!result.contains("<script>alert(1)</script>"), "Axis name unescaped");
    Test.ensureTrue(
        !result.contains("<script>alert('disp')</script>"), "Axis displayName unescaped");
    Test.ensureTrue(!result.contains("<script>alert('start')</script>"), "Start unescaped");
    Test.ensureTrue(!result.contains("<script>alert('stride')</script>"), "Stride unescaped");
    Test.ensureTrue(!result.contains("<script>alert('stop')</script>"), "Stop unescaped");
    Test.ensureTrue(!result.contains("<script>alert('spacing')</script>"), "Spacing unescaped");
    Test.ensureTrue(!result.contains("<script>alert(2)</script>"), "Data var name unescaped");
    Test.ensureTrue(
        !result.contains("<script>alert('dvar')</script>"), "Data var displayName unescaped");
    Test.ensureTrue(!result.contains("<script>alert('das')</script>"), "DAS content unescaped");
    Test.ensureTrue(
        !result.contains("<script>alert('nohyper')</script>"), "noHyperExample unescaped");
    Test.ensureTrue(
        !result.contains("<script>alert('dims')</script>"), "dimNamesExample unescaped");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert('das')&lt;/script&gt;"),
        "DAS content escaped properly");
    Test.ensureTrue(
        !result.contains("&amp;lt;script&amp;gt;"), "DAS content must not be double-escaped");
  }

  private java.util.Map<String, Object> createGriddapGraphTestParams(
      int language, String datasetID, String graphQuery, String dasContent) {
    String tErddapUrl = "https://erddap.example.org/erddap";
    YouAreHere youAreHere =
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("griddap", "Make A Graph"),
            java.util.List.of(tErddapUrl + "/griddap/index.html"),
            "");
    gov.noaa.pfel.erddap.jte.GraphSettingsModel settings =
        new gov.noaa.pfel.erddap.jte.GraphSettingsModel(
            true, 5, 2, true, 0, true, 1, 1, 0, "0", "30", 0, true, "10", true, 1, "-5", "35", true,
            1);
    java.util.List<gov.noaa.pfel.erddap.jte.GriddapGraphVarSelector> varSelectors =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapGraphVarSelector(
                0, "X Axis:", java.util.List.of("longitude", "latitude", "time"), 0, "X help"),
            new gov.noaa.pfel.erddap.jte.GriddapGraphVarSelector(
                1, "Y Axis:", java.util.List.of("longitude", "latitude", "time"), 1, "Y help"),
            new gov.noaa.pfel.erddap.jte.GriddapGraphVarSelector(
                2, "Color:", java.util.List.of("sst", "chlorophyll"), 0, "Color help"));
    java.util.List<gov.noaa.pfel.erddap.jte.GriddapGraphAxisConstraint> axisConstraints =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapGraphAxisConstraint(
                0,
                "time (UTC) ",
                "",
                false,
                "2025-01-01T00:00:00Z",
                "2025-01-01T00:00:00Z",
                "time range",
                20,
                20,
                "",
                "",
                ""),
            new gov.noaa.pfel.erddap.jte.GriddapGraphAxisConstraint(
                1,
                "latitude (degrees_north) ",
                "",
                true,
                "20.0",
                "50.0",
                "lat range",
                12,
                12,
                "",
                "",
                ""));
    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomLatLonButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "", "Data", "Zoom out to data", "", true, "skinny"),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "",
                "In 2x",
                "Zoom in 2x",
                "f1.start1.value=\"25.0\"; f1.stop1.value=\"45.0\"; mySubmit(true);",
                false,
                "skinny"));
    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomTimeButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.imageButton(
                tErddapUrl + "/images/arrowLL.gif",
                "|<",
                "First period",
                "f1.start0.value=\"2025-01-01T00:00:00Z\"; mySubmit(true);"),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.spacerGap(5));
    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomXButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "zoomXzoomIn", "Zoom In", "Zoom In", "mySubmit(true);", false, ""));

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", language);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "griddap/" + datasetID + ".graph");
    params.put("request", null);
    params.put("datasetID", datasetID);
    params.put("datasetInfoHtml", "<p>Dataset info</p>");
    params.put("formName", "f1");
    params.put("draws", java.util.List.of("lines", "linesAndMarkers", "markers", "surface"));
    params.put("draw", 3);
    params.put("varSelectors", varSelectors);
    params.put("axisConstraints", axisConstraints);
    params.put("graphSettings", settings);
    params.put("makeQueryScript", "function makeQuery(varsToo) { return ''; }");
    params.put("fileTypeOptions", java.util.List.of(".png", ".pdf", ".csv"));
    params.put("defaultFileTypeOption", ".png");
    params.put("graphQuery", graphQuery);
    params.put("zoomLatLon", true);
    params.put("zoomLatLonButtons", zoomLatLonButtons);
    params.put("zoomTime", true);
    params.put("idealTimeN", 7);
    params.put("idealTimeUnits", 2);
    params.put("zoomTimeButtons", zoomTimeButtons);
    params.put("zoomX", true);
    params.put("zoomXButtons", zoomXButtons);
    params.put("imageWidth", 480);
    params.put("imageHeight", 480);
    params.put("sliderScriptHtml", "");
    params.put("dasContent", dasContent);
    params.put("dapBase", tErddapUrl + "/griddap/");
    params.put("exampleHref", tErddapUrl + "/griddap/test.htmlTable");
    params.put("exampleText", "test.htmlTable");
    params.put("noHyperExample", "sst");
    params.put("dimNamesExample", "[(time)][(lat)][(lon)]");
    params.put("longDapDescription", "<p>griddap description</p>");
    return params;
  }

  @org.junit.jupiter.api.Test
  void testJteGraphComponents() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGraphComponents()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    String tErddapUrl = "https://erddap.example.org/erddap";

    // graph_settings.jte
    gov.noaa.pfel.erddap.jte.GraphSettingsModel settings =
        new gov.noaa.pfel.erddap.jte.GraphSettingsModel(
            true, 0, 2, true, 0, true, 0, 1, 0, "1", "10", 0, true, "5", true, 0, "0", "20", true,
            1);
    java.util.Map<String, Object> gsParams = new java.util.HashMap<>();
    gsParams.put("settings", settings);
    gsParams.put("language", 0);
    gsParams.put("protocol", "griddap");
    java.io.StringWriter gsSw = new java.io.StringWriter();
    engine.render("components/graph_settings.jte", gsParams, new WriterOutput(gsSw));
    String gsHtml = gsSw.toString();
    Test.ensureTrue(gsHtml.contains("name=\"mType\""), "Missing mType select");
    Test.ensureTrue(gsHtml.contains("name=\"colr\""), "Missing colr radio buttons");
    Test.ensureTrue(gsHtml.contains("name=\"pMin\""), "Missing pMin input");
    Test.ensureTrue(gsHtml.contains("name=\"vec\""), "Missing vec input");
    Test.ensureTrue(gsHtml.contains("name=\"land\""), "Missing land select");
    Test.ensureTrue(gsHtml.contains("name=\"yRangeMin\""), "Missing yRangeMin input");
    Test.ensureTrue(
        String2.extractAllCaptureGroupsAsHashSet(gsHtml, "(&amp;[a-zA-Z]+?;)", 1).isEmpty(),
        "Double-escaped entity found in graph_settings.jte");

    // graph_download_actions.jte
    java.util.Map<String, Object> dlParams = new java.util.HashMap<>();
    dlParams.put("protocol", "tabledap");
    dlParams.put("tErddapUrl", tErddapUrl);
    dlParams.put("datasetID", "erdGlobecBottle");
    dlParams.put("language", 0);
    dlParams.put("fileTypeOptions", java.util.List.of(".png", ".csv"));
    dlParams.put("defaultFileTypeOption", ".png");
    dlParams.put("graphQuery", "sst[(last)]&.draw=surface&.bgColor=0xffccccff");
    java.io.StringWriter dlSw = new java.io.StringWriter();
    engine.render("components/graph_download_actions.jte", dlParams, new WriterOutput(dlSw));
    String dlHtml = dlSw.toString();
    Test.ensureTrue(
        dlHtml.contains("Download the Data or an Image"), "Missing Download button text");
    Test.ensureTrue(dlHtml.contains("name=\"fType\""), "Missing fType select");
    Test.ensureTrue(dlHtml.contains("name=\"tUrl\""), "Missing tUrl input");
    Test.ensureTrue(dlHtml.contains("/tabledap/erdGlobecBottle"), "Missing tabledap dataset URL");
    java.util.Set<String> dlDoubleEsc =
        String2.extractAllCaptureGroupsAsHashSet(dlHtml, "(&amp;[a-zA-Z]+?;)", 1);
    Test.ensureTrue(
        dlDoubleEsc.isEmpty(),
        "Double-escaped entity found in graph_download_actions.jte: " + dlDoubleEsc);

    // do_with_graphs.jte
    java.util.Map<String, Object> dwgParams = new java.util.HashMap<>();
    dwgParams.put("tErddapUrl", tErddapUrl);
    dwgParams.put("language", 0);
    java.io.StringWriter dwgSw = new java.io.StringWriter();
    engine.render("components/do_with_graphs.jte", dwgParams, new WriterOutput(dwgSw));
    String dwgHtml = dwgSw.toString();
    Test.ensureTrue(dwgHtml.contains(tErddapUrl), "Missing erddapUrl in do_with_graphs.jte");
    Test.ensureTrue(!dwgHtml.contains("&erddapUrl;"), "Unreplaced &erddapUrl; placeholder");
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapGraphBasic() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapGraphBasic()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createGriddapGraphTestParams(
            0,
            "erdMPOC1day",
            "sst[(2025-01-01T00:00:00Z)][(20.0):(50.0)]&.draw=surface&.vars=longitude%7Clatitude%7Csst",
            "Attributes {\n  NC_GLOBAL {\n    String title \"Test & Grid <Dataset>\";\n  }\n}");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
    Test.ensureTrue(result.contains("Make A Graph"), "Missing Make A Graph breadcrumb");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript component");
    Test.ensureTrue(result.contains("name=\"draw\""), "Missing draw select");
    Test.ensureTrue(result.contains("name=\"var0\""), "Missing var0 select");
    Test.ensureTrue(result.contains("value=\"SeeStop\""), "Missing SeeStop hidden input");
    Test.ensureTrue(result.contains("name=\"start1\""), "Missing start1 input");
    Test.ensureTrue(result.contains("name=\"stop1\""), "Missing stop1 input");
    Test.ensureTrue(result.contains("name=\"timeN\""), "Missing timeN input");
    Test.ensureTrue(result.contains("name=\"zoomXzoomIn\""), "Missing zoomXzoomIn button");
    Test.ensureTrue(
        result.contains("Download the Data or an Image"), "Missing Download button text");
    Test.ensureTrue(
        result.contains("/griddap/erdMPOC1day.png?sst[(2025-01-01T00:00:00Z)]"),
        "Missing graph img src");
    Test.ensureTrue(result.contains("ismap"), "Missing ismap attribute for zoomLatLon");
    Test.ensureTrue(
        result.contains("Test &amp; Grid &lt;Dataset&gt;"), "DAS content should be single-escaped");
    java.util.Set<String> graphDoubleEsc =
        String2.extractAllCaptureGroupsAsHashSet(result, "(&amp;[a-zA-Z]+?;)", 1);
    Test.ensureTrue(
        graphDoubleEsc.isEmpty(),
        "Double-escaped entity found in griddap_graph.jte: " + graphDoubleEsc);
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapGraphFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapGraphFrench()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createGriddapGraphTestParams(
            1, "erdMPOC1day", "sst[(last)]&.draw=surface", "Attributes {}");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("TranslatedByGoogle.png"), "Missing translation banner");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteGriddapGraphXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteGriddapGraphXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createGriddapGraphTestParams(
            0,
            "id\"><script>alert('id')</script>",
            "sst&.draw=surface",
            "Attributes {\n  String title \"<script>alert('das')</script>\";\n}");
    params.put(
        "graphSettings",
        new gov.noaa.pfel.erddap.jte.GraphSettingsModel(
            true,
            0,
            0,
            true,
            0,
            true,
            0,
            0,
            0,
            "\"><script>alert('pMin')</script>",
            "\"><script>alert('pMax')</script>",
            0,
            true,
            "\"><script>alert('vec')</script>",
            true,
            0,
            "\"><script>alert('yMin')</script>",
            "\"><script>alert('yMax')</script>",
            true,
            0));
    params.put(
        "axisConstraints",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.GriddapGraphAxisConstraint(
                0,
                "lat <script>alert('axis')</script>",
                "",
                true,
                "\"><script>alert('start')</script>",
                "\"><script>alert('stop')</script>",
                "range",
                12,
                12,
                "",
                "",
                "")));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("griddap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(!result.contains("<script>alert('id')</script>"), "datasetID unescaped");
    Test.ensureTrue(!result.contains("<script>alert('pMin')</script>"), "pMin unescaped");
    Test.ensureTrue(!result.contains("<script>alert('pMax')</script>"), "pMax unescaped");
    Test.ensureTrue(!result.contains("<script>alert('vec')</script>"), "vec unescaped");
    Test.ensureTrue(!result.contains("<script>alert('yMin')</script>"), "yRangeMin unescaped");
    Test.ensureTrue(!result.contains("<script>alert('yMax')</script>"), "yRangeMax unescaped");
    Test.ensureTrue(
        !result.contains("<script>alert('axis')</script>"), "axis displayName unescaped");
    Test.ensureTrue(!result.contains("<script>alert('start')</script>"), "start value unescaped");
    Test.ensureTrue(!result.contains("<script>alert('stop')</script>"), "stop value unescaped");
    Test.ensureTrue(!result.contains("<script>alert('das')</script>"), "DAS content unescaped");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert('das')&lt;/script&gt;"),
        "DAS content should be single-escaped");
    Test.ensureTrue(
        !result.contains("&amp;lt;script&amp;gt;"), "DAS content must not be double-escaped");
  }

  private static java.util.Map<String, Object> createTabledapGraphTestParams(
      int language, String datasetID, String graphQuery, String dasContent) {
    String tErddapUrl = "http://localhost:8080/erddap";
    gov.noaa.pfel.erddap.jte.YouAreHere youAreHere =
        gov.noaa.pfel.erddap.util.EDStatic.getYouAreHere(
            null,
            language,
            null,
            java.util.List.of("tabledap", "Make A Graph"),
            java.util.List.of(tErddapUrl + "/tabledap/index.html"),
            "");

    gov.noaa.pfel.erddap.jte.GraphSettingsModel graphSettings =
        new gov.noaa.pfel.erddap.jte.GraphSettingsModel(
            true, 0, 0, true, 0, true, 0, 0, 0, "0", "30", 0, false, "", true, 0, "", "", true, 0);

    java.util.List<gov.noaa.pfel.erddap.jte.TabledapGraphVarSelector> varSelectors =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.TabledapGraphVarSelector(
                0,
                "X Axis:",
                java.util.List.of("longitude", "latitude", "time", "temp"),
                0,
                "Select X axis variable",
                false),
            new gov.noaa.pfel.erddap.jte.TabledapGraphVarSelector(
                1,
                "Y Axis:",
                java.util.List.of("longitude", "latitude", "time", "temp"),
                1,
                "Select Y axis variable",
                false),
            new gov.noaa.pfel.erddap.jte.TabledapGraphVarSelector(
                2,
                "Color:",
                java.util.List.of("", "longitude", "latitude", "time", "temp"),
                4,
                "Select marker color variable",
                true));

    java.util.List<gov.noaa.pfel.erddap.jte.TabledapGraphConstraintRow> constraintRows =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.TabledapGraphConstraintRow(
                0,
                1,
                "",
                3,
                "\"stationA\"",
                "Enter constraint value",
                4,
                "",
                "Enter constraint value",
                true,
                true,
                java.util.List.of("", "stationA", "stationB"),
                1));

    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomLatLonButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "", "Out 8x", "Zoom out 8x", "window.location=\"?zoom=out8\";", false, "skinny"),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "", "In 2x", "Zoom in 2x", "window.location=\"?zoom=in2\";", false, "skinny"));

    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomXButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "zoomXzoomIn", "Zoom In", "Zoom in", "mySubmit(true);", false, ""),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.textButton(
                "zoomXzoomOut", "Zoom Out", "Zoom out", "mySubmit(true);", false, ""),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.imageButton(
                tErddapUrl + "/images/arrowLL.gif", "|<", "Shift left", "mySubmit(true);"));

    java.util.List<gov.noaa.pfel.erddap.jte.GraphZoomButton> zoomTimeButtons =
        java.util.List.of(
            gov.noaa.pfel.erddap.jte.GraphZoomButton.imageButton(
                tErddapUrl + "/images/minus.gif", "-", "Previous time", "window.location=\"?\";"),
            gov.noaa.pfel.erddap.jte.GraphZoomButton.spacerGap(4));

    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("youAreHere", youAreHere);
    params.put("language", language);
    params.put("tErddapUrl", tErddapUrl);
    params.put("loggedInAs", "");
    params.put("endOfRequest", "tabledap/" + datasetID + ".graph");
    params.put("request", null);
    params.put("datasetID", datasetID);
    params.put("datasetInfoHtml", "<table><tr><td>Dataset Info</td></tr></table>");
    params.put("formName", "f1");
    params.put("imageDirUrl", tErddapUrl + "/images/");
    params.put("distinctOptionsScript", "var distinctOptions=[[\"\",\"stationA\",\"stationB\"]];");
    params.put("draws", java.util.List.of("lines", "linesAndMarkers", "markers"));
    params.put("draw", 2);
    params.put("varSelectors", varSelectors);
    params.put("dvNames0", java.util.List.of("", "station", "longitude", "latitude", "temp"));
    params.put("operators", java.util.List.of("=", "!=", "=~", ">=", "<="));
    params.put("ppeOperators", java.util.List.of("=", "!=", "=~", "%3E=", "%3C="));
    params.put("constraintRows", constraintRows);
    params.put("functionHtml", "");
    params.put("graphSettings", graphSettings);
    params.put("makeQueryScript", "function makeQuery(varsToo) { return \"\"; }");
    params.put("fileTypeOptions", java.util.List.of(".png", ".pdf", ".csv"));
    params.put("defaultFileTypeOption", ".png");
    params.put("graphQuery", graphQuery);
    params.put("zoomLatLon", true);
    params.put("zoomLatLonButtons", zoomLatLonButtons);
    params.put("zoomX", true);
    params.put("zoomXButtons", zoomXButtons);
    params.put("zoomTime", true);
    params.put("idealTimeN", 7);
    params.put("idealTimeUnits", 3);
    params.put("timeNOnChange", "window.location=\"?\";");
    params.put("timeUnitsOnChange", "window.location=\"?\";");
    params.put("zoomTimeButtons", zoomTimeButtons);
    params.put("imageWidth", 480);
    params.put("imageHeight", 480);
    params.put("dasContent", dasContent);
    params.put("dapBase", tErddapUrl + "/tabledap/");
    params.put("exampleHref", tErddapUrl + "/tabledap/erdGlobecBottle.htmlTable?time");
    params.put("exampleText", tErddapUrl + "/tabledap/erdGlobecBottle.htmlTable?time");
    params.put("longDapDescription", "Tabledap description");
    return params;
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapGraphBasic() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapGraphBasic()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createTabledapGraphTestParams(
            0,
            "erdGlobecBottle",
            "longitude,latitude,temp&.draw=markers&.marker=5%7C5&.color=0x000000",
            "Attributes {\n  NC_GLOBAL {\n    String title \"Test & Table <Dataset>\";\n  }\n}");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
    Test.ensureTrue(result.contains("Make A Graph"), "Missing Make A Graph breadcrumb");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript component");
    Test.ensureTrue(result.contains("var distinctOptions="), "Missing distinctOptions script");
    Test.ensureTrue(result.contains("name=\"draw\""), "Missing draw select");
    Test.ensureTrue(result.contains("name=\"var0\""), "Missing var0 select");
    Test.ensureTrue(result.contains("name=\"cVar0\""), "Missing cVar0 select");
    Test.ensureTrue(result.contains("name=\"cOp0a\""), "Missing cOp0a select");
    Test.ensureTrue(result.contains("name=\"cVal0a\""), "Missing cVal0a input");
    Test.ensureTrue(result.contains("id=\"disRow0\""), "Missing disRow0 row");
    Test.ensureTrue(result.contains("name=\"dis0\""), "Missing dis0 select");
    Test.ensureTrue(result.contains("function percentEncode"), "Missing percentEncode JS");
    Test.ensureTrue(result.contains("name=\"zoomXzoomIn\""), "Missing zoomXzoomIn button");
    Test.ensureTrue(result.contains("name=\"timeN\""), "Missing timeN select");
    Test.ensureTrue(result.contains("name=\"timeUnits\""), "Missing timeUnits select");
    Test.ensureTrue(
        result.contains("Download the Data or an Image"), "Missing Download button text");
    Test.ensureTrue(
        result.contains("/tabledap/erdGlobecBottle.png?longitude,latitude,temp"),
        "Missing graph img src");
    Test.ensureTrue(result.contains("ismap"), "Missing ismap attribute for zoomLatLon");
    Test.ensureTrue(
        result.contains("Test &amp; Table &lt;Dataset&gt;"),
        "DAS content should be single-escaped");
    java.util.Set<String> graphDoubleEsc =
        String2.extractAllCaptureGroupsAsHashSet(result, "(&amp;[a-zA-Z]+?;)", 1);
    Test.ensureTrue(
        graphDoubleEsc.isEmpty(),
        "Double-escaped entity found in tabledap_graph.jte: " + graphDoubleEsc);
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapGraphFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapGraphFrench()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createTabledapGraphTestParams(
            1, "erdGlobecBottle", "longitude,latitude&.draw=markers", "Attributes {}");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("TranslatedByGoogle.png"), "Missing translation banner");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapGraphXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapGraphXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createTabledapGraphTestParams(
            0,
            "id\"><script>alert('id')</script>",
            "longitude,latitude&.draw=markers",
            "Attributes {\n  String title \"<script>alert('das')</script>\";\n}");
    params.put(
        "graphSettings",
        new gov.noaa.pfel.erddap.jte.GraphSettingsModel(
            true,
            0,
            0,
            true,
            0,
            true,
            0,
            0,
            0,
            "\"><script>alert('pMin')</script>",
            "\"><script>alert('pMax')</script>",
            0,
            true,
            "\"><script>alert('vec')</script>",
            true,
            0,
            "\"><script>alert('yMin')</script>",
            "\"><script>alert('yMax')</script>",
            true,
            0));
    params.put(
        "constraintRows",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.TabledapGraphConstraintRow(
                0,
                1,
                "",
                0,
                "\"><script>alert('valA')</script>",
                "tooltip",
                1,
                "\"><script>alert('valB')</script>",
                "tooltip",
                true,
                true,
                java.util.List.of("", "<script>alert('dis')</script>"),
                1)));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_graph.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(!result.contains("<script>alert('id')</script>"), "datasetID unescaped");
    Test.ensureTrue(!result.contains("<script>alert('pMin')</script>"), "pMin unescaped");
    Test.ensureTrue(!result.contains("<script>alert('pMax')</script>"), "pMax unescaped");
    Test.ensureTrue(!result.contains("<script>alert('vec')</script>"), "vec unescaped");
    Test.ensureTrue(!result.contains("<script>alert('yMin')</script>"), "yRangeMin unescaped");
    Test.ensureTrue(!result.contains("<script>alert('yMax')</script>"), "yRangeMax unescaped");
    Test.ensureTrue(!result.contains("<script>alert('valA')</script>"), "valA unescaped");
    Test.ensureTrue(!result.contains("<script>alert('valB')</script>"), "valB unescaped");
    Test.ensureTrue(!result.contains("<script>alert('dis')</script>"), "distinct option unescaped");
    Test.ensureTrue(!result.contains("<script>alert('das')</script>"), "DAS content unescaped");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert('das')&lt;/script&gt;"),
        "DAS content should be single-escaped");
    Test.ensureTrue(
        !result.contains("&amp;lt;script&amp;gt;"), "DAS content must not be double-escaped");
  }

  private java.util.Map<String, Object> createWmsDatasetTestParams(
      int language, String datasetID, boolean wmsClientActive, boolean thisWmsClientActive) {
    HttpServletRequest request = mock(HttpServletRequest.class);
    String tErddapUrl = "http://localhost:8080/cwexperimental";
    gov.noaa.pfel.erddap.jte.YouAreHere youAreHere =
        new gov.noaa.pfel.erddap.jte.YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("wms", datasetID),
            java.util.List.of(tErddapUrl + "/wms/index.html?page=1&itemsPerPage=1000"),
            null);

    java.util.List<gov.noaa.pfel.erddap.jte.WmsAxisSelector> axisSelectors =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
                "time",
                java.util.List.of("2025-01-01T00:00:00Z", "2025-01-02T00:00:00Z"),
                1,
                true,
                true),
            new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
                "elevation", java.util.List.of("0.0"), 0, false, false));

    java.util.List<gov.noaa.pfel.erddap.jte.WmsLegendItem> legends =
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.WmsLegendItem(
                "chlorophyll",
                tErddapUrl
                    + "/griddap/"
                    + datasetID
                    + ".png?chlorophyll[(2025-01-02T00:00:00Z)][(0.0)][][]&.legend=Only"));

    String wmsUrl = tErddapUrl + "/wms/" + datasetID + "/request?";
    java.util.Map<String, Object> params = new java.util.HashMap<>();
    params.put("tErddapUrl", tErddapUrl);
    params.put("language", language);
    params.put("youAreHere", youAreHere);
    params.put("endOfRequest", "wms/" + datasetID + "/index.html");
    params.put("loggedInAs", null);
    params.put("request", request);
    params.put("pageTitle", "ERDDAP - Chlorophyll-a, Aqua MODIS - WMS");
    params.put("rssHref", tErddapUrl + "/rss/" + datasetID + ".rss");
    params.put("rssTitle", "ERDDAP: Chlorophyll-a, Aqua MODIS");
    params.put("datasetID", datasetID);
    params.put("imageDirUrl", tErddapUrl + "/images/");
    params.put("datasetInfoHtml", "<h2>Chlorophyll-a, Aqua MODIS</h2><p>Data Access Form</p>");
    params.put("wmsClientActive", wmsClientActive);
    params.put("thisWmsClientActive", thisWmsClientActive);
    params.put("wmsClientDisabledMessage", "Leaflet is not active on this ERDDAP.");
    params.put("thisWmsClientDisabledMessage", "Leaflet is not available for this dataset.");
    params.put(
        "wmsInstructionsHtml",
        "The map below is generated on-the-fly by ERDDAP's WMS 1.3.0 server.");
    params.put("hasNonLatLonAxes", true);
    params.put("axisSelectors", axisSelectors);
    params.put("legends", legends);
    params.put("wmsLongDescriptionHtml", "<p>Web Map Service (WMS) long description.</p>");
    params.put("defaultPIppQuery", "page=1&itemsPerPage=1000");
    params.put("wmsUrl", wmsUrl);
    params.put("capUrl", wmsUrl + "service=WMS&request=GetCapabilities&version=1.3.0");
    params.put(
        "opaqueExampleUrl",
        wmsUrl
            + "service=WMS&version=1.3.0&request=GetMap&bbox=-90,-180,90,180&crs=EPSG:4326&width=360&height=180&bgcolor=0x808080&layers=Land,"
            + datasetID
            + ":chlorophyll,Coastlines,Nations&styles=&format=image/png");
    params.put(
        "transparentExampleUrl",
        wmsUrl
            + "service=WMS&version=1.3.0&request=GetMap&bbox=-90,-180,90,180&crs=EPSG:4326&width=360&height=180&bgcolor=0x808080&layers="
            + datasetID
            + ":chlorophyll&styles=&format=image/png&transparent=TRUE");
    params.put("makeAGraphLabel", "Make A Graph");
    params.put("externalLinkHtml", "");
    params.put("leafletScript", "var map = L.map('map', { center: [0.0, 0.0], zoom: 0 });");
    return params;
  }

  @org.junit.jupiter.api.Test
  void testJteWmsDatasetBasic() throws Throwable {
    String2.log("\n*** ErddapTests.testJteWmsDatasetBasic()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createWmsDatasetTestParams(0, "erdMH1chla1day", true, true);

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("wms_dataset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
    Test.ensureTrue(
        result.contains("<title>ERDDAP - Chlorophyll-a, Aqua MODIS - WMS</title>"),
        "Missing dataset WMS page title");
    Test.ensureTrue(result.contains("/images/leaflet.css"), "Missing leaflet.css head link");
    Test.ensureTrue(result.contains("/images/leaflet.js"), "Missing leaflet.js head script");
    Test.ensureTrue(result.contains("<noscript>"), "Missing noscript component");
    Test.ensureTrue(result.contains("Data Access Form"), "Missing dataset info HTML");
    Test.ensureTrue(result.contains("Make A Graph"), "Missing Make A Graph link");
    Test.ensureTrue(result.contains("on-the-fly by ERDDAP's"), "Missing WMS instructions");
    Test.ensureTrue(result.contains("name=\"time\""), "Missing time axis select");
    Test.ensureTrue(result.contains("minus1000.gif"), "Missing 1000-step button");
    Test.ensureTrue(result.contains("minus100.gif"), "Missing 100-step button");
    Test.ensureTrue(result.contains("elevation:&nbsp;"), "Missing single-value elevation axis");
    Test.ensureTrue(result.contains("id=\"map\""), "Missing Leaflet map div");
    Test.ensureTrue(result.contains("The chlorophyll legend."), "Missing chlorophyll legend image");
    Test.ensureTrue(
        result.contains("Three Ways to Make Maps with WMS"), "Missing WMS guide heading");
    Test.ensureTrue(result.contains("var map = L.map('map'"), "Missing Leaflet init script");
    Test.ensureTrue(
        result.contains("service=WMS&amp;request=GetCapabilities&amp;version=1.3.0"),
        "Capabilities URL should be single-escaped");
    java.util.Set<String> wmsDoubleEsc =
        String2.extractAllCaptureGroupsAsHashSet(result, "(&amp;[a-zA-Z]+?;)", 1);
    Test.ensureTrue(
        wmsDoubleEsc.isEmpty(), "Double-escaped entity found in wms_dataset.jte: " + wmsDoubleEsc);
  }

  @org.junit.jupiter.api.Test
  void testJteWmsDatasetInactiveStates() throws Throwable {
    String2.log("\n*** ErddapTests.testJteWmsDatasetInactiveStates()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    // 1. Global wmsClientActive = false
    java.util.Map<String, Object> globalOff =
        createWmsDatasetTestParams(0, "erdMH1chla1day", false, false);
    java.io.StringWriter sw1 = new java.io.StringWriter();
    engine.render("wms_dataset.jte", globalOff, new WriterOutput(sw1));
    String res1 = sw1.toString();
    Test.ensureTrue(
        res1.contains("Leaflet is not active on this ERDDAP."), "Missing global disabled warning");
    Test.ensureTrue(!res1.contains("/images/leaflet.js"), "Leaflet JS should not load when off");
    Test.ensureTrue(!res1.contains("id=\"map\""), "Map div should not render when off");
    Test.ensureTrue(
        res1.contains("Three Ways to Make Maps with WMS"),
        "Documentation section should still render");

    // 2. Per-dataset thisWmsClientActive = false
    java.util.Map<String, Object> datasetOff =
        createWmsDatasetTestParams(0, "erdMH1chla1day", true, false);
    java.io.StringWriter sw2 = new java.io.StringWriter();
    engine.render("wms_dataset.jte", datasetOff, new WriterOutput(sw2));
    String res2 = sw2.toString();
    Test.ensureTrue(
        res2.contains("Leaflet is not available for this dataset."),
        "Missing per-dataset disabled warning");
    Test.ensureTrue(
        !res2.contains("id=\"map\""), "Map div should not render when dataset client is off");

    // 3. Active client with no non-lat/lon axes
    java.util.Map<String, Object> noExtraAxes =
        createWmsDatasetTestParams(0, "erdMH1chla1day", true, true);
    noExtraAxes.put("hasNonLatLonAxes", false);
    noExtraAxes.put("axisSelectors", java.util.List.of());
    java.io.StringWriter sw3 = new java.io.StringWriter();
    engine.render("wms_dataset.jte", noExtraAxes, new WriterOutput(sw3));
    String res3 = sw3.toString();
    Test.ensureTrue(
        res3.contains("(none for this dataset)"), "Missing none-for-this-dataset fallback");
    Test.ensureTrue(res3.contains("id=\"map\""), "Map div should still render with no extra axes");
  }

  @org.junit.jupiter.api.Test
  void testJteWmsDatasetFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteWmsDatasetFrench()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createWmsDatasetTestParams(1, "erdMH1chla1day", true, true);

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("wms_dataset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("TranslatedByGoogle.png"), "Missing translation banner");
    Test.ensureTrue(result.contains("</html>"), "Missing closing html tag");
  }

  @org.junit.jupiter.api.Test
  void testJteWmsDatasetXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteWmsDatasetXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params =
        createWmsDatasetTestParams(0, "id\"><script>alert('id')</script>", true, true);
    params.put("pageTitle", "ERDDAP - <script>alert('title')</script> - WMS");
    params.put(
        "axisSelectors",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
                "dim\"><script>alert('axis')</script>",
                java.util.List.of("<script>alert('opt')</script>"),
                0,
                false,
                false)));
    params.put(
        "legends",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.WmsLegendItem(
                "var\"><script>alert('var')</script>",
                "http://localhost:8080/cwexperimental/griddap/test.png?a=1&b=2")));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("wms_dataset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(!result.contains("<script>alert('id')</script>"), "datasetID unescaped");
    Test.ensureTrue(!result.contains("<script>alert('title')</script>"), "pageTitle unescaped");
    Test.ensureTrue(!result.contains("<script>alert('axis')</script>"), "axis name unescaped");
    Test.ensureTrue(!result.contains("<script>alert('opt')</script>"), "axis option unescaped");
    Test.ensureTrue(!result.contains("<script>alert('var')</script>"), "legend var unescaped");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert('title')&lt;/script&gt;"),
        "pageTitle should be single-escaped");
  }

  @org.junit.jupiter.api.Test
  void testJteWmsDatasetAxisNameHandlers() throws Throwable {
    String2.log("\n*** ErddapTests.testJteWmsDatasetAxisNameHandlers()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.Map<String, Object> params =
        createWmsDatasetTestParams(0, "erdMH1chla1day", true, true);
    params.put(
        "axisSelectors",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
                "dim.1",
                java.util.List.of("2025-01-01T00:00:00Z", "2025-01-02T00:00:00Z"),
                0,
                false,
                false),
            new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
                "axis\" onclick=\"alert(1)", java.util.List.of("v1", "v2"), 0, false, false)));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("wms_dataset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    // No raw quote breakout into HTML event attributes
    Test.ensureTrue(
        !result.contains("onmouseup=\"var sel=f1.axis\" onclick=\"alert(1)"),
        "Attribute breakout in onmouseup handler");
    Test.ensureTrue(
        !result.contains(
            "onchange=\"for (key in basemaps) basemaps[key].setParams({axis\" onclick"),
        "Attribute breakout in onchange handler");

    // Confirms current template still emits f1.<name> (so you can see if dotted/quoted names break
    // JS)
    Test.ensureTrue(result.contains("f1.dim.1"), "Expected current dot-notation axis handler");
    Test.ensureTrue(
        result.contains("&#34; onclick=&#34;alert(1)"),
        "Expected HTML-encoded quotes inside attribute");
  }

  @org.junit.jupiter.api.Test
  void testWmsAxisSelectorEmptyAndSingleValue() {
    String2.log("\n*** ErddapTests.testWmsAxisSelectorEmptyAndSingleValue()");

    gov.noaa.pfel.erddap.jte.WmsAxisSelector empty =
        new gov.noaa.pfel.erddap.jte.WmsAxisSelector(null, null, 0, false, false);
    Test.ensureEqual(empty.getName(), "", "Null name should normalize to empty string");
    Test.ensureTrue(empty.getOptions().isEmpty(), "Null options should normalize to empty list");
    Test.ensureTrue(empty.isSingleValue(), "Empty options should report single value");
    Test.ensureEqual(empty.getSingleValue(), "", "Empty options singleValue should be empty");

    gov.noaa.pfel.erddap.jte.WmsAxisSelector single =
        new gov.noaa.pfel.erddap.jte.WmsAxisSelector(
            "elevation", java.util.List.of("0.0"), 0, false, false);
    Test.ensureTrue(single.isSingleValue(), "Single-element list should report single value");
    Test.ensureEqual(single.getSingleValue(), "0.0", "Unexpected singleValue");
  }

  private java.util.Map<String, Object> createTabledapSubsetTestParams(
      int language, String datasetID, boolean lastP) {
    java.util.Map<String, Object> params = new java.util.HashMap<>();
    String tErddapUrl = "http://localhost:8080/erddap";
    params.put("tErddapUrl", tErddapUrl);
    params.put("language", language);
    params.put(
        "youAreHere",
        new YouAreHere(
            tErddapUrl,
            "ERDDAP",
            java.util.List.of("tabledap", "Subset"),
            java.util.List.of(tErddapUrl + "/tabledap/index.html")));
    params.put("endOfRequest", "tabledap/" + datasetID + ".subset");
    params.put("loggedInAs", null);
    params.put("request", null);
    params.put("pageTitle", "Test Dataset - Subset");
    params.put("rssHref", tErddapUrl + "/rss/" + datasetID + ".rss");
    params.put("rssTitle", "ERDDAP: Test Dataset");
    params.put("datasetID", datasetID);
    params.put("imageDirUrl", tErddapUrl + "/images/");
    params.put("datasetInfoHtml", "<div>Dataset Info</div>");
    params.put("noDataReset", false);
    params.put("noDataMessage", "");
    params.put("resetFormMessage", "");
    params.put("subsetUrl", tErddapUrl + "/tabledap/" + datasetID + ".subset");
    params.put("matchingRowsText", "10 matching rows");
    params.put(
        "variableRows",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.SubsetVariableRow(
                "station",
                "",
                java.util.List.of("(Any)", "StationA", "StationB"),
                lastP ? 1 : 0,
                lastP,
                "",
                2,
                ""),
            new gov.noaa.pfel.erddap.jte.SubsetVariableRow(
                "temp", "", java.util.List.of("(Any)", "20.5"), 0, false, "degree_C", 1, "20.5")));
    params.put(
        "viewOptions",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewDistinctMap", "Distinct Map", "", true, true, 1, true),
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewRelatedMap", "Related Map", "", true, false, 0, true),
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewDistinctDataCounts", "Distinct Data Counts", "", true, false, 0, true),
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewDistinctData", "Distinct Data", "", false, false, 1000, true),
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewRelatedDataCounts", "Related Data Counts", "", true, false, 0, true),
            new gov.noaa.pfel.erddap.jte.SubsetViewOption(
                "viewRelatedData", "Related Data", "", false, false, 0, true)));
    params.put("percentEncodeJs", "");
    params.put("mySubmitScript", "function mySubmit(tLast) { return true; }");
    params.put("lastPName", lastP ? "station" : "");
    params.put("distinctMapIsPossible", true);
    params.put("distinctMapChecked", true);
    params.put("distinctMapTitle", "Distinct Map");
    params.put("distinctMapTooltipHtml", "");
    params.put("distinctMapRefineHref", tErddapUrl + "/tabledap/" + datasetID + ".graph");
    params.put("lonAndLatSpecified", false);
    params.put("distinctMapResetHref", "");
    params.put("distinctMapResetText", "");
    params.put("distinctMapClickHref", tErddapUrl + "/tabledap/" + datasetID + ".subset?.click=");
    params.put("distinctMapImgSrc", tErddapUrl + "/tabledap/" + datasetID + ".png");
    params.put("relatedMapIsPossible", true);
    params.put("relatedMapChecked", false);
    params.put("relatedMapTitle", "Related Map");
    params.put("relatedMapTooltipHtml", "");
    params.put("relatedMapRefineHref", tErddapUrl + "/tabledap/" + datasetID + ".graph");
    params.put("allData", !lastP);
    params.put("relatedMapAllDataText", "Select a constraint");
    params.put("relatedMapImgSrc", tErddapUrl + "/tabledap/" + datasetID + ".png");
    params.put("relatedMapUncheckedText", "Check <kbd>View : Related Map</kbd>");
    params.put("distinctDataCountsTitle", "Distinct Data Counts");
    params.put("distinctDataCountsTooltipHtml", "");
    params.put("distinctDataCountsActive", false);
    params.put("distinctDataCountsInactiveText", "Select a variable");
    params.put("distinctDataTitle", "Distinct Data");
    params.put("distinctDataTooltipHtml", "");
    params.put("distinctDataDasHref", tErddapUrl + "/tabledap/" + datasetID + ".das");
    params.put("distinctDataRefineHref", tErddapUrl + "/tabledap/" + datasetID + ".html");
    params.put("distinctDataTableHtml", "<table><tr><td>StationA</td></tr></table>");
    params.put("distinctDataRowCountText", "2 rows");
    params.put("distinctDataAllShown", true);
    params.put("distinctDataChangeShowingText", "Change <kbd>View : Distinct Data</kbd>");
    params.put("relatedDataCountsTitle", "Related Data Counts");
    params.put("relatedDataCountsTooltipHtml", "");
    params.put("relatedDataCountsActive", false);
    params.put("relatedDataCountsInactiveText", "Select a variable");
    params.put("relatedDataTitle", "Related Data");
    params.put("relatedDataTooltipHtml", "");
    params.put("relatedDataDasHref", tErddapUrl + "/tabledap/" + datasetID + ".das");
    params.put("relatedDataRefineHref", tErddapUrl + "/tabledap/" + datasetID + ".html");
    params.put("relatedDataActive", false);
    params.put("relatedDataInactiveText", "Change <kbd>View : Related Data</kbd>");
    params.put("subsetWarnText", "Warning: may be slow.");
    return params;
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapSubsetBasic() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapSubsetBasic()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.Map<String, Object> params = createTabledapSubsetTestParams(0, "testJsonlCSV", false);
    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_subset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("<title>Test Dataset - Subset</title>"), "Missing page title");
    Test.ensureTrue(result.contains("type=\"application/rss+xml\""), "Missing RSS alternate link");
    Test.ensureTrue(result.contains("name=\"f1\""), "Missing form f1");
    Test.ensureTrue(result.contains("name=\"station\""), "Missing station select");
    Test.ensureTrue(result.contains("name=\"temp\""), "Missing temp select");
    Test.ensureTrue(result.contains("degree_C"), "Missing units");
    Test.ensureTrue(result.contains("20.5"), "Missing single option display");
    Test.ensureTrue(result.contains("id=\"DistinctMap\""), "Missing DistinctMap section");
    Test.ensureTrue(result.contains("id=\"DistinctData\""), "Missing DistinctData section");
    Test.ensureTrue(result.contains("id=\"RelatedData\""), "Missing RelatedData section");
    Test.ensureTrue(
        !java.util.regex.Pattern.compile("(&amp;[a-zA-Z]+?;)").matcher(result).find(),
        "Double-escaped HTML entity found in tabledap_subset.jte output");
    Test.ensureTrue(!result.contains("&erddapUrl;"), "Unreplaced &erddapUrl; placeholder");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapSubsetViewOptions() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapSubsetViewOptions()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.Map<String, Object> params = createTabledapSubsetTestParams(0, "testJsonlCSV", true);
    params.put("noDataReset", true);
    params.put("noDataMessage", "There was no matching data.");
    params.put("resetFormMessage", "The form was reset.");
    params.put("lonAndLatSpecified", true);
    params.put("distinctMapResetHref", "http://localhost:8080/erddap/tabledap/testJsonlCSV.subset");
    params.put("distinctMapResetText", "Reset longitude/latitude");
    params.put("distinctDataCountsActive", true);
    params.put(
        "distinctDataCountsRefineHref", "http://localhost:8080/erddap/tabledap/testJsonlCSV.html");
    params.put("distinctDataCountsWhenText", "Counts for station");
    params.put(
        "distinctDataCountsTableHtml", "<table><tr><td>StationA</td><td>5</td></tr></table>");
    params.put("distinctDataCountsTotalText", "Total count: 5");
    params.put("relatedDataActive", true);
    params.put("relatedDataTableHtml", "<table><tr><td>Row1</td></tr></table>");
    params.put("relatedDataRowCountText", "1 row");
    params.put("relatedDataAllShown", false);
    params.put("relatedDataWarningText", "Showing first 1 row");
    params.put("relatedDataChangeShowingText", "Change View");

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_subset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("There was no matching data."), "Missing noDataReset message");
    Test.ensureTrue(result.contains("minus.gif"), "Missing minus.gif button for lastP");
    Test.ensureTrue(result.contains("plus.gif"), "Missing plus.gif button for lastP");
    Test.ensureTrue(
        result.contains("<input type=\"hidden\" name=\"last\" value=\"station\">"),
        "Missing hidden last input");
    Test.ensureTrue(
        result.contains("document.f1.station.focus();"), "Missing focus script for lastP");
    Test.ensureTrue(result.contains("Reset longitude/latitude"), "Missing lon/lat reset link");
    Test.ensureTrue(result.contains("Total count: 5"), "Missing distinct data counts total");
    Test.ensureTrue(result.contains("Showing first 1 row"), "Missing related data warning");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapSubsetFrench() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapSubsetFrench()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.Map<String, Object> params = createTabledapSubsetTestParams(1, "testJsonlCSV", false);
    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_subset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(result.contains("TranslatedByGoogle.png"), "Missing Google Translate notice");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapSubsetXssProtection() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapSubsetXssProtection()");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);

    java.util.Map<String, Object> params =
        createTabledapSubsetTestParams(0, "ds\"><script>alert(1)</script>", false);
    params.put("pageTitle", "Title<script>alert(2)</script>");
    params.put(
        "variableRows",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.SubsetVariableRow(
                "var\" onclick=\"alert(3)",
                "",
                java.util.List.of("(Any)", "<script>alert(4)</script>"),
                0,
                false,
                "<img src=x onerror=alert(5)>",
                1,
                "<script>alert(4)</script>")));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_subset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(
        !result.contains("ds\"><script>alert(1)</script>"), "Unescaped XSS breakout in datasetID");
    Test.ensureTrue(
        result.contains("&#34;") || result.contains("\\\""), "Expected escaped quote in datasetID");
    Test.ensureTrue(!result.contains("<script>alert(2)</script>"), "Unescaped XSS in pageTitle");
    Test.ensureTrue(
        !result.contains("name=\"var\" onclick=\"alert(3)\""), "Unescaped attribute breakout");
    Test.ensureTrue(!result.contains("<script>alert(4)</script>"), "Unescaped XSS in option");
    Test.ensureTrue(!result.contains("<img src=x onerror=alert(5)>"), "Unescaped XSS in units");
    Test.ensureTrue(
        result.contains("&lt;script&gt;alert(4)&lt;/script&gt;"), "Missing escaped XSS");
  }

  @org.junit.jupiter.api.Test
  void testJteTabledapSubsetSpaceEncodingAndModels() throws Throwable {
    String2.log("\n*** ErddapTests.testJteTabledapSubsetSpaceEncodingAndModels()");

    gov.noaa.pfel.erddap.jte.SubsetVariableRow emptyRow =
        new gov.noaa.pfel.erddap.jte.SubsetVariableRow(null, null, null, 0, false, null, 0, null);
    Test.ensureEqual(emptyRow.getName(), "", "Null name should normalize to empty");
    Test.ensureTrue(emptyRow.getOptions().isEmpty(), "Null options should normalize to empty");
    Test.ensureEqual(emptyRow.getUnits(), "", "Null units should normalize to empty");
    Test.ensureEqual(emptyRow.getSingleOption(), "", "Null singleOption should normalize to empty");

    gov.noaa.pfel.erddap.jte.SubsetViewOption emptyView =
        new gov.noaa.pfel.erddap.jte.SubsetViewOption(null, null, null, true, false, 0, false);
    Test.ensureEqual(emptyView.getParam(), "", "Null param should normalize to empty");
    Test.ensureEqual(emptyView.getTitle(), "", "Null title should normalize to empty");

    String encodedSpaces = com.cohort.util.XML.minimalEncodeSpaces("  Station  A  ");
    TemplateEngine engine = TemplateEngine.createPrecompiled(ContentType.Html);
    java.util.Map<String, Object> params = createTabledapSubsetTestParams(0, "testJsonlCSV", false);
    params.put("subsetWarnText", "<p>WARNING: May be slow.</p>");
    params.put(
        "variableRows",
        java.util.List.of(
            new gov.noaa.pfel.erddap.jte.SubsetVariableRow(
                "station",
                "",
                java.util.List.of("(ANY)", encodedSpaces),
                0,
                false,
                "",
                1,
                encodedSpaces)));

    java.io.StringWriter sw = new java.io.StringWriter();
    engine.render("tabledap_subset.jte", params, new WriterOutput(sw));
    String result = sw.toString();

    Test.ensureTrue(
        result.contains("title=\"ERDDAP: Test Dataset\""),
        "RSS title should include ERDDAP prefix");
    Test.ensureTrue(
        result.contains(encodedSpaces), "Encoded NBSP spaces should be preserved in option text");
    Test.ensureTrue(!result.contains("&amp;nbsp;"), "Must not double-escape nbsp entities");
    Test.ensureTrue(
        !result.contains("<p>WARNING: May be slow.</p></p>"),
        "Must not produce stray closing </p> after subsetWarnText");
  }
}
