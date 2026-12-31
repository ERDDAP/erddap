package gov.noaa.pfel.erddap.filetypes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cohort.util.String2;
import gov.noaa.pfel.erddap.dataset.EDD;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.apache.parquet.hadoop.ParquetFileReader;
import org.apache.parquet.io.LocalInputFile;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import testDataset.Initialization;
import testSupport.WireMockLifecycle;
import ucar.ma2.Array;
import ucar.ma2.DataType;
import ucar.nc2.NetcdfFiles;
import ucar.nc2.write.NetcdfFormatWriter;

class HistoryDownloadTests extends WireMockLifecycle {
  private static final String SOURCE_HISTORY = "Public synthetic source history";
  private static final String OPTION = "&.modifyhistory=false";

  @TempDir private Path tempDir;

  @BeforeAll
  static void init() {
    Initialization.edStatic();
  }

  @ParameterizedTest
  @CsvSource({".nc", ".ncCFMA", ".ncoJson", ".parquetWMeta"})
  void tableDownloadsKeepSourceHistoryAndSeparateCachedFiles(String fileType) throws Throwable {
    EDD dataset = makeTable(true);
    Path defaultFile = download(dataset, "value", fileType);
    Path noAppend = download(dataset, "value" + OPTION, fileType);

    assertNotEquals(defaultFile, noAppend);
    assertTrue(readHistory(defaultFile, fileType).startsWith(SOURCE_HISTORY + "\n"));
    assertEquals(SOURCE_HISTORY, readHistory(noAppend, fileType));
    assertEquals(defaultFile, download(dataset, "value", fileType));
    assertTrue(readHistory(defaultFile, fileType).startsWith(SOURCE_HISTORY + "\n"));
    assertEquals(SOURCE_HISTORY, dataset.combinedGlobalAttributes().getString(0, "history"));
  }

  @ParameterizedTest
  @CsvSource({
    ".nc,value[0:1]",
    ".ncoJson,value[0:1]",
    ".ncoJson,x[0:1]",
    ".parquetWMeta,value[0:1]"
  })
  void gridAndAxisDownloadsKeepSourceHistory(String fileType, String projection) throws Throwable {
    EDD dataset = makeGrid();
    assertEquals(
        SOURCE_HISTORY, readHistory(download(dataset, projection + OPTION, fileType), fileType));
    assertTrue(
        readHistory(download(dataset, projection, fileType), fileType)
            .startsWith(SOURCE_HISTORY + "\n"));
  }

  @Test
  void noSourceHistoryStaysAbsentWhenAppendingIsDisabled() throws Throwable {
    EDD dataset = makeTable(false);
    assertNull(readHistory(download(dataset, OPTION, ".ncoJson"), ".ncoJson"));
    assertTrue(
        readHistory(download(dataset, "value", ".ncoJson"), ".ncoJson").contains("tabledap"));
  }

  @Test
  void optionDoesNotReplaceAnOrdinaryTableConstraint() throws Throwable {
    EDD dataset = makeTable(true);
    String query = "value&modifyhistory=%22false%22";
    String fileType = ".ncoJson";
    Path ordinary = download(dataset, query, fileType);
    Path noAppend = download(dataset, query + OPTION, fileType);
    assertTrue(readHistory(ordinary, fileType).startsWith(SOURCE_HISTORY + "\n"));
    assertEquals(SOURCE_HISTORY, readHistory(noAppend, fileType));
    for (Path file : new Path[] {ordinary, noAppend}) {
      JSONObject json = new JSONObject(Files.readString(file));
      var values = json.getJSONObject("variables").getJSONObject("value").getJSONArray("data");
      assertEquals(1, values.length());
      assertEquals(10, values.getInt(0));
    }
  }

  @Test
  void independentlyGeneratedArchiveFilesHaveStableChecksums() throws Throwable {
    EDD dataset = makeTable(true);
    Path firstOutput = Files.createDirectory(tempDir.resolve("first"));
    Path secondOutput = Files.createDirectory(tempDir.resolve("second"));
    String fileType = ".ncCFMA";
    String firstQuery = "value&value>0";
    String sameRowsQuery = "value&value>=10";

    Path first = download(dataset, firstQuery + OPTION, fileType, firstOutput);
    Path sameRows = download(dataset, sameRowsQuery + OPTION, fileType, secondOutput);
    assertEquals(List.of(10, 20), readValues(first));
    assertEquals(readValues(first), readValues(sameRows));
    assertEquals(SOURCE_HISTORY, readHistory(first, fileType));
    assertEquals(SOURCE_HISTORY, readHistory(sameRows, fileType));
    assertEquals(sha256(first), sha256(sameRows));

    Path defaultFirst = download(dataset, firstQuery, fileType, firstOutput);
    Path defaultSameRows = download(dataset, sameRowsQuery, fileType, secondOutput);
    assertEquals(readValues(defaultFirst), readValues(defaultSameRows));
    assertTrue(readHistory(defaultFirst, fileType).startsWith(SOURCE_HISTORY + "\n"));
    assertTrue(readHistory(defaultSameRows, fileType).startsWith(SOURCE_HISTORY + "\n"));
    assertNotEquals(sha256(defaultFirst), sha256(defaultSameRows));

    Path changedRows = download(dataset, "value&value=20" + OPTION, fileType, secondOutput);
    assertEquals(List.of(20), readValues(changedRows));
    assertEquals(SOURCE_HISTORY, readHistory(changedRows, fileType));
    assertNotEquals(sha256(first), sha256(changedRows));
  }

  private Path download(EDD dataset, String query, String fileType) throws Throwable {
    return download(dataset, query, fileType, tempDir);
  }

  private Path download(EDD dataset, String query, String fileType, Path directory)
      throws Throwable {
    String fileName =
        dataset.reuseOrMakeFileForDapQuery(
            0,
            null,
            null,
            query,
            directory + "/",
            dataset.suggestFileName(null, query, fileType),
            fileType);
    return directory.resolve(fileName);
  }

  private static List<Integer> readValues(Path file) throws IOException {
    try (var dataset = NetcdfFiles.open(file.toString())) {
      var elements = dataset.findVariable("value").read().getIndexIterator();
      List<Integer> values = new ArrayList<>();
      while (elements.hasNext()) values.add(elements.getIntNext());
      return values;
    }
  }

  private static String sha256(Path file) throws IOException, NoSuchAlgorithmException {
    byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
    return HexFormat.of().formatHex(digest);
  }

  private static String readHistory(Path file, String fileType) throws IOException {
    return switch (fileType) {
      case ".nc", ".ncCFMA" -> {
        try (var dataset = NetcdfFiles.open(file.toString())) {
          var history = dataset.findGlobalAttribute("history");
          yield history == null ? null : history.getStringValue();
        }
      }
      case ".ncoJson" -> {
        var attributes = new JSONObject(Files.readString(file)).getJSONObject("attributes");
        var history = attributes.optJSONObject("history");
        yield history == null ? null : history.getString("data");
      }
      case ".parquetWMeta" -> {
        try (var reader = ParquetFileReader.open(new LocalInputFile(file))) {
          var attributes = reader.getFooter().getFileMetaData().getKeyValueMetaData();
          String value = attributes.get("history");
          yield String2.fromNccsvString(value);
        }
      }
      default -> throw new IllegalArgumentException(fileType);
    };
  }

  private EDD makeTable(boolean withHistory) throws Throwable {
    Path source = Files.createDirectory(tempDir.resolve("table"));
    Files.writeString(
        source.resolve("sample.csv"),
        """
        longitude,latitude,time,value,modifyhistory
        -123,46,1,10,false
        -122,47,2,20,true
        """);
    return EDD.oneFromXmlFragment(
        null,
        """
        <dataset type="EDDTableFromAsciiFiles" datasetID="%s" active="true">
          <fileDir>%s/</fileDir>
          <fileNameRegex>sample[.]csv</fileNameRegex>
          <columnNamesRow>1</columnNamesRow>
          <firstDataRow>2</firstDataRow>
          %s
          %s
          %s
          %s
          <dataVariable>
            <sourceName>value</sourceName>
            <dataType>int</dataType>
            <addAttributes>
              <att name="ioos_category">Other</att>
              <att name="_FillValue" type="int">2147483647</att>
            </addAttributes>
          </dataVariable>
          <dataVariable>
            <sourceName>modifyhistory</sourceName>
            <dataType>String</dataType>
            <addAttributes><att name="ioos_category">Other</att></addAttributes>
          </dataVariable>
        </dataset>
        """
            .formatted(
                "historyTestTable_" + tempDir.getFileName(),
                source.toString().replace('\\', '/'), // Make this path cross-platform
                globalAttributes("Point", withHistory),
                coordinate("longitude", "degrees_east", "Location"),
                coordinate("latitude", "degrees_north", "Location"),
                coordinate("time", "seconds since 1970-01-01T00:00:00Z", "Time")));
  }

  private EDD makeGrid() throws Throwable {
    Path source = Files.createDirectory(tempDir.resolve("grid"));
    var builder = NetcdfFormatWriter.createNewNetcdf3(source.resolve("sample.nc").toString());
    builder.addDimension("x", 2);
    builder.addVariable("x", DataType.INT, "x");
    builder.addVariable("value", DataType.INT, "x");
    try (var writer = builder.build()) {
      writer.write("x", Array.factory(DataType.INT, new int[] {2}, new int[] {1, 2}));
      writer.write("value", Array.factory(DataType.INT, new int[] {2}, new int[] {10, 20}));
    }
    return EDD.oneFromXmlFragment(
        null,
        """
        <dataset type="EDDGridFromNcFiles" datasetID="%s" active="true">
          <fileDir>%s/</fileDir>
          <fileNameRegex>sample[.]nc</fileNameRegex>
          %s
          <axisVariable>
            <sourceName>x</sourceName>
            <addAttributes><att name="ioos_category">Other</att></addAttributes>
          </axisVariable>
          <dataVariable>
            <sourceName>value</sourceName>
            <dataType>int</dataType>
            <addAttributes><att name="ioos_category">Other</att></addAttributes>
          </dataVariable>
        </dataset>
        """
            .formatted(
                "historyTestGrid_" + tempDir.getFileName(),
                source,
                globalAttributes("Grid", true)));
  }

  private static String coordinate(String name, String units, String category) {
    return """
    <dataVariable>
      <sourceName>%s</sourceName>
      <dataType>double</dataType>
      <addAttributes>
        <att name="units">%s</att>
        <att name="ioos_category">%s</att>
      </addAttributes>
    </dataVariable>
    """
        .formatted(name, units, category);
  }

  private static String globalAttributes(String type, boolean withHistory) {
    return """
    <addAttributes>
      <att name="title">Synthetic download history test</att>
      <att name="summary">Two synthetic observations for export verification.</att>
      <att name="institution">Test fixture</att>
      <att name="infoUrl">https://example.test</att>
      <att name="sourceUrl">(local files)</att>
      <att name="cdm_data_type">%s</att>
      %s
    </addAttributes>
    """
        .formatted(type, withHistory ? "<att name=\"history\">" + SOURCE_HISTORY + "</att>" : "");
  }

  @Test
  void conflictingAndUppercaseModifyHistoryOptionsFavorDefaultTrue() throws Throwable {
    EDD dataset = makeTable(true);
    String fileType = ".ncoJson";

    // Later option overrides an earlier one.
    Path falseThenTrue =
        download(dataset, "value&.modifyhistory=false&.modifyhistory=true", fileType);
    assertTrue(readHistory(falseThenTrue, fileType).startsWith(SOURCE_HISTORY + "\n"));

    Path trueThenFalse =
        download(dataset, "value&.modifyhistory=true&.modifyhistory=false", fileType);
    assertEquals(SOURCE_HISTORY, readHistory(trueThenFalse, fileType));

    // Uppercase / mixed-case option names and values.
    Path upperFalse = download(dataset, "value&.MODIFYHISTORY=FALSE", fileType);
    assertEquals(SOURCE_HISTORY, readHistory(upperFalse, fileType));

    Path mixedTrue = download(dataset, "value&.ModifyHistory=True", fileType);
    assertTrue(readHistory(mixedTrue, fileType).startsWith(SOURCE_HISTORY + "\n"));

    // Lenient fallback to true for unrecognized values.
    Path unknownValue = download(dataset, "value&.modifyhistory=maybe", fileType);
    assertTrue(readHistory(unknownValue, fileType).startsWith(SOURCE_HISTORY + "\n"));
  }
}
