package gov.noaa.pfel.erddap.handlers;

import com.cohort.array.StringArray;
import com.cohort.util.SimpleException;
import com.cohort.util.String2;
import gov.noaa.pfel.erddap.dataset.EDD;
import gov.noaa.pfel.erddap.dataset.EDDTableFromDuckDB;
import gov.noaa.pfel.erddap.variable.EDVAlt;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;

public class EDDTableFromDuckDBHandler extends BaseTableHandler {

  public EDDTableFromDuckDBHandler(SaxHandler saxHandler, String datasetID, State completeState) {
    super(saxHandler, datasetID, completeState);
  }

  private String tSource = null;
  private final StringArray tInitSql = new StringArray();
  private String[] tOrderBy = new String[0];
  private boolean tSourceNeedsExpandedFP_EQ = true;
  private String tSourceCanOrderBy = "yes";
  private String tSourceCanDoDistinct = "yes";

  @Override
  public void startElement(String uri, String localName, String qName, Attributes attributes)
      throws SAXException {
    handleAttributes(localName);
    handleDataVariables(localName);
    if ("altitudeMetersPerSourceUnit".equals(localName))
      throw new SimpleException(EDVAlt.stopUsingAltitudeMetersPerSourceUnit);
  }

  @Override
  protected boolean handleEndElement(String contentStr, String localName) {
    if (super.handleEndElement(contentStr, localName)) {
      return true;
    }
    switch (localName) {
      case "source" -> tSource = contentStr;
      case "initSql" -> tInitSql.add(contentStr);
      case "orderBy" -> {
        if (!contentStr.isEmpty()) tOrderBy = String2.split(contentStr, ',');
      }
      case "sourceNeedsExpandedFP_EQ" ->
          tSourceNeedsExpandedFP_EQ = String2.parseBoolean(contentStr);
      case "sourceCanOrderBy" -> tSourceCanOrderBy = contentStr;
      case "sourceCanDoDistinct" -> tSourceCanDoDistinct = contentStr;
      default -> {
        return false;
      }
    }
    return true;
  }

  @Override
  protected EDD buildDataset() throws Throwable {
    return new EDDTableFromDuckDB(
        datasetID,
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
}
