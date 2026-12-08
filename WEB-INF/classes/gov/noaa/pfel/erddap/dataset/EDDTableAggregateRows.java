/*
 * EDDTableAggregateRows Copyright 2016, NOAA.
 * See the LICENSE.txt file in this file's directory.
 */
package gov.noaa.pfel.erddap.dataset;

import com.cohort.array.Attributes;
import com.cohort.array.PAOne;
import com.cohort.array.PAType;
import com.cohort.array.PrimitiveArray;
import com.cohort.array.StringArray;
import com.cohort.util.File2;
import com.cohort.util.MustBe;
import com.cohort.util.Script2;
import com.cohort.util.SimpleException;
import com.cohort.util.String2;
import com.cohort.util.Test;
import gov.noaa.pfel.coastwatch.pointdata.Table;
import gov.noaa.pfel.coastwatch.util.FileVisitorDNLS;
import gov.noaa.pfel.coastwatch.util.SSR;
import gov.noaa.pfel.coastwatch.util.SimpleXMLReader;
import gov.noaa.pfel.erddap.Erddap;
import gov.noaa.pfel.erddap.dataset.metadata.LocalizedAttributes;
import gov.noaa.pfel.erddap.handlers.EDDTableAggregateRowsHandler;
import gov.noaa.pfel.erddap.handlers.SaxHandlerClass;
import gov.noaa.pfel.erddap.util.EDMessages;
import gov.noaa.pfel.erddap.util.EDMessages.Message;
import gov.noaa.pfel.erddap.util.EDStatic;
import gov.noaa.pfel.erddap.variable.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;

/**
 * This class creates an EDDTable by aggregating a list of EDDTables that have the same variables.
 *
 * <p>This doesn't have generateDatasetsXml. Use the appropriate EDDTableFromX.generateDatasetsXml
 * for each child, then wrap them up with EDDTableAggregateRows.
 *
 * @author Bob Simons (was bob.simons@noaa.gov, now BobSimons2.00@gmail.com) 2016-02-19
 */
@SaxHandlerClass(EDDTableAggregateRowsHandler.class)
public class EDDTableAggregateRows extends EDDTable {

  protected int nChildren;
  protected EDDTable children[]; // [c] is null if local fromErddap
  // If oChildren[c] is a fromErddap dataset from this ERDDAP,
  // children[c] will be kept as null and always refreshed from
  // erddap.tableDatasetHashMap.get(localChildrenID).
  private Erddap erddap;
  private String localChildrenID[]; // [c] is null if NOT local fromErddap

  // dataVariables[0 .. nChildVariables-1] mirror the children's variables.
  // Any dataVariables after that are defined in this dataset's own <dataVariable> tags
  // and are derived from the children's data or metadata.
  private int nChildVariables;
  private final Map<String, Set<String>> scriptNeedsColumns = new HashMap<>();

  /**
   * This constructs an EDDTableAggregateRows based on the information in an .xml file.
   *
   * @param tErddap if known in this context, else null
   * @param xmlReader with the &lt;erddapDatasets&gt;&lt;dataset type="EDDTableAggregateRows"&gt;
   *     having just been read.
   * @return an EDDTableAggregateRows. When this returns, xmlReader will have just read
   *     &lt;erddapDatasets&gt;&lt;/dataset&gt; .
   * @throws Throwable if trouble
   */
  @EDDFromXmlMethod
  public static EDDTableAggregateRows fromXml(Erddap tErddap, SimpleXMLReader xmlReader)
      throws Throwable {

    // data to be obtained (or not)
    if (verbose) String2.log("\n*** constructing EDDTableAggregateRows(xmlReader)...");
    String tDatasetID = xmlReader.attributeValue("datasetID");
    ArrayList<EDDTable> tChildren = new ArrayList<>();
    LocalizedAttributes tAddGlobalAttributes = null;
    String tAccessibleTo = null;
    String tGraphsAccessibleTo = null;
    StringArray tOnChange = new StringArray();
    String tFgdcFile = null;
    String tIso19115File = null;
    String tSosOfferingPrefix = null;
    int tReloadEveryNMinutes = DEFAULT_RELOAD_EVERY_N_MINUTES;
    int tUpdateEveryNMillis = 0;
    String tDefaultDataQuery = null;
    String tDefaultGraphQuery = null;
    String tAddVariablesWhere = null;
    ArrayList<DataVariableInfo> tDataVariables = new ArrayList<>();

    // process the tags
    String startOfTags = xmlReader.allTags();
    int startOfTagsN = xmlReader.stackSize();
    int startOfTagsLength = startOfTags.length();
    while (true) {
      xmlReader.nextTag();
      String tags = xmlReader.allTags();
      String content = xmlReader.content();
      // if (reallyVerbose) String2.log("  tags=" + tags + content);
      if (xmlReader.stackSize() == startOfTagsN) break; // the </dataset> tag
      String localTags = tags.substring(startOfTagsLength);

      // try to make the tag names as consistent, descriptive and readable as possible
      switch (localTags) {
        case "<dataset>" -> {
          if ("false".equals(xmlReader.attributeValue("active"))) {
            // skip it - read to </dataset>
            if (verbose)
              String2.log(
                  "  skipping datasetID="
                      + xmlReader.attributeValue("datasetID")
                      + " because active=\"false\".");
            while (xmlReader.stackSize() != startOfTagsN + 1
                || !xmlReader.allTags().substring(startOfTagsLength).equals("</dataset>")) {
              xmlReader.nextTag();
              // String2.log("  skippping tags: " + xmlReader.allTags());
            }

          } else {
            String tType = xmlReader.attributeValue("type");
            if (tType == null || !tType.startsWith("EDDTable"))
              throw new SimpleException(
                  "type=\""
                      + tType
                      + "\" is not allowed for the dataset within the EDDTableAggregateRows. "
                      + "The type MUST start with \"EDDTable\".");
            tChildren.add((EDDTable) EDD.fromXml(tErddap, tType, xmlReader));
          }
        }
        case "<accessibleTo>",
            "<addVariablesWhere>",
            "<defaultGraphQuery>",
            "<defaultDataQuery>",
            "<sosOfferingPrefix>",
            "<iso19115File>",
            "<fgdcFile>",
            "<onChange>",
            "<updateEveryNMillis>",
            "<reloadEveryNMinutes>",
            "<graphsAccessibleTo>" -> {}
        // accessibleTo overwrites any child accessibleTo
        case "</accessibleTo>" -> tAccessibleTo = content;
        case "</graphsAccessibleTo>" -> tGraphsAccessibleTo = content;
        case "</reloadEveryNMinutes>" -> tReloadEveryNMinutes = String2.parseInt(content);
        case "</updateEveryNMillis>" -> tUpdateEveryNMillis = String2.parseInt(content);
        case "</onChange>" -> tOnChange.add(content);
        case "</fgdcFile>" -> tFgdcFile = content;
        case "</iso19115File>" -> tIso19115File = content;
        case "</sosOfferingPrefix>" -> tSosOfferingPrefix = content;
        case "</defaultDataQuery>" -> tDefaultDataQuery = content;
        case "</defaultGraphQuery>" -> tDefaultGraphQuery = content;
        case "</addVariablesWhere>" -> tAddVariablesWhere = content;
        case "<addAttributes>" -> tAddGlobalAttributes = getAttributesFromXml(xmlReader);
        case "<dataVariable>" -> tDataVariables.add(getSDADVariableFromXml(xmlReader));
        default -> xmlReader.unexpectedTagException();
      }
    }

    int nChildren = tChildren.size();
    EDDTable ttChildren[] = new EDDTable[nChildren];
    for (int i = 0; i < nChildren; i++) ttChildren[i] = tChildren.get(i);

    return new EDDTableAggregateRows(
        tErddap,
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
        tReloadEveryNMinutes,
        tUpdateEveryNMillis,
        ttChildren,
        tDataVariables);
  }

  /**
   * The constructor.
   *
   * @param oChildren the child datasets. Each must have the same variables.
   * @param tDataVariables variables defined at this (parent) level, which are added after the
   *     children's variables. Each sourceName must be a script ("=..."), "global:[attName]" or
   *     "variable:[varName]:[attName]". Scripts refer to the children's variables by their
   *     destinationNames. global: and variable: attributes are taken from the child that supplied
   *     each row. May be null.
   * @throws Throwable if trouble
   */
  public EDDTableAggregateRows(
      Erddap tErddap,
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
      int tReloadEveryNMinutes,
      int tUpdateEveryNMillis,
      EDDTable oChildren[],
      List<DataVariableInfo> tDataVariables)
      throws Throwable {

    if (verbose) String2.log("\n*** constructing EDDTableAggregateRows " + tDatasetID);
    int language = EDMessages.DEFAULT_LANGUAGE;
    long constructionStartMillis = System.currentTimeMillis();
    String errorInMethod = "Error in EDDTableAggregateRows(" + tDatasetID + ") constructor:\n";

    // save some of the parameters
    className = "EDDTableAggregateRows";
    datasetID = tDatasetID;
    if (datasetID == null || datasetID.length() == 0)
      throw new RuntimeException(errorInMethod + "The datasetID wasn't specified.");
    if (oChildren == null || oChildren.length == 0)
      throw new RuntimeException(errorInMethod + "The EDDTable children datasets are missing.");
    nChildren = oChildren.length;
    children = new EDDTable[nChildren]; // the instance datasets if not local fromErddap
    localChildrenID = new String[nChildren]; // the instance datasetIDs if   local fromErddap
    EDDTable tChildren[] = new EDDTable[nChildren]; // stable local instance
    int ndv = -1;
    for (int c = 0; c < nChildren; c++) {
      if (oChildren[c] == null)
        throw new RuntimeException(errorInMethod + "The child dataset[" + c + "] is null.");
      if (datasetID.equals(oChildren[c].datasetID()))
        throw new RuntimeException(
            errorInMethod
                + "The child dataset["
                + c
                + "] datasetID="
                + datasetID
                + " must be different from the EDDTableAggregateRows's datasetID.");
      if (tErddap != null && oChildren[c] instanceof EDDTableFromErddap tFromErddap) {
        String tSourceUrl = tFromErddap.getPublicSourceErddapUrl();
        if (EDStatic.urlIsThisComputer(tSourceUrl)) {
          String lcdid = File2.getNameNoExtension(tSourceUrl);
          if (datasetID.equals(lcdid))
            throw new RuntimeException(
                errorInMethod
                    + ": The parent datasetID must not be the same as the localChild's datasetID.");
          EDDTable lcd = tErddap.tableDatasetHashMap.get(lcdid);
          if (lcd != null) {
            // yes, use child dataset from local Erddap
            // The local dataset will be re-gotten from erddap.gridDatasetHashMap
            //  whenever it is needed.
            if (reallyVerbose) String2.log("  found/using localChildDatasetID=" + lcdid);
            tChildren[c] = lcd;
            erddap = tErddap;
            localChildrenID[c] = lcdid;
          }
        }
      }
      if (tChildren[c] == null) {
        // no, use the  oChildren[c] supplied to this constructor
        children[c] = oChildren[c]; // set instance variable
        tChildren[c] = oChildren[c];
      }
      int cndv = tChildren[c].dataVariables.length;
      if (c == 0) {
        ndv = cndv;
      } else if (ndv != cndv) {
        throw new RuntimeException(
            errorInMethod
                + "Child dataset["
                + c
                + "] datasetID="
                + datasetID
                + " has a different number of variables ("
                + cndv
                + ") than the first child ("
                + ndv
                + ").");
      }
    }
    // for rest of constructor, use temporary, stable tChildren reference.

    setAccessibleTo(tAccessibleTo);
    setGraphsAccessibleTo(tGraphsAccessibleTo);
    onChange = tOnChange;
    fgdcFile = tFgdcFile;
    iso19115File = tIso19115File;
    sosOfferingPrefix = tSosOfferingPrefix;
    defaultDataQuery = tDefaultDataQuery;
    defaultGraphQuery = tDefaultGraphQuery;
    setReloadEveryNMinutes(tReloadEveryNMinutes);
    setUpdateEveryNMillis(tUpdateEveryNMillis);

    // get most info from child0
    EDDTable child0 = tChildren[0];

    // global attributes
    sourceGlobalAttributes = child0.combinedGlobalAttributes.toAttributes(language);
    addGlobalAttributes =
        tAddGlobalAttributes == null ? new LocalizedAttributes() : tAddGlobalAttributes;
    combinedGlobalAttributes =
        new LocalizedAttributes(addGlobalAttributes, sourceGlobalAttributes); // order is important
    String tLicense = combinedGlobalAttributes.getString(language, "license");
    if (tLicense != null)
      combinedGlobalAttributes.set(
          language,
          "license",
          String2.replaceAll(tLicense, "[standard]", EDStatic.messages.standardLicense));
    combinedGlobalAttributes.removeValue("\"null\"");

    // specify what sourceCanConstrain
    // but irrelevant for this class --
    //  each child will parse and deal with user request its own way
    sourceCanConstrainNumericData = child0.sourceCanConstrainNumericData;
    sourceCanConstrainStringData = child0.sourceCanConstrainStringData;
    sourceCanConstrainStringRegex = child0.sourceCanConstrainStringRegex;

    // quickRestart is handled by tChildren

    // dataVariables
    nChildVariables = ndv;
    int nParentVariables = tDataVariables == null ? 0 : tDataVariables.size();
    dataVariables = new EDV[ndv + nParentVariables];
    for (int dv = 0; dv < ndv; dv++) {
      // variables in this class just see the destination name/type/... of the child0 variable
      EDV childVar = child0.dataVariables[dv];
      String tSourceName = childVar.destinationName();
      Attributes tSourceAtts = childVar.combinedAttributes().toAttributes(language);
      LocalizedAttributes tAddAtts = new LocalizedAttributes();
      String tDataType = childVar.destinationDataType();
      String tUnits = childVar.units();
      double tMV = childVar.destinationMissingValue();
      double tFV = childVar.destinationFillValue();

      // ensure all tChildren are consistent
      for (int c = 1; c < nChildren; c++) {
        EDV cEdv = tChildren[c].dataVariables[dv];
        String cName = cEdv.destinationName();
        if (!Test.equal(tSourceName, cName))
          throw new RuntimeException(
              errorInMethod
                  + "child dataset["
                  + c
                  + "]="
                  + tChildren[c].datasetID()
                  + " variable #"
                  + dv
                  + " destinationName="
                  + cName
                  + " should have destinationName="
                  + tSourceName
                  + ".");

        String hasADifferent =
            errorInMethod
                + "child dataset["
                + c
                + "]="
                + tChildren[c].datasetID()
                + " variable="
                + tSourceName
                + " has a different ";
        String than =
            " than the same variable in child dataset[0]=" + tChildren[0].datasetID() + " ";

        String cDataType = cEdv.destinationDataType();
        if (!Test.equal(tDataType, cDataType))
          throw new RuntimeException(
              hasADifferent + "dataType=" + cDataType + than + "dataType=" + tDataType + ".");
        String cUnits = cEdv.units();
        if (!Test.equal(tUnits, cUnits))
          throw new RuntimeException(
              hasADifferent + "units=" + cUnits + than + "units=" + tUnits + ".");
        double cMV = cEdv.destinationMissingValue();
        if (!Test.equal(tMV, cMV)) // 9 digits
        throw new RuntimeException(
              hasADifferent + "missing_value=" + cMV + than + "missing_value=" + tMV + ".");
        double cFV = cEdv.destinationFillValue();
        if (!Test.equal(tFV, cFV)) // 9 digits
        throw new RuntimeException(
              hasADifferent + "_FillValue=" + cFV + than + "_FillValue=" + tFV + ".");
      }

      Pair<PAOne, PAOne> actualRange =
          accumulateActualRange(List.of(tChildren), dv, childVar.destinationDataPAType());

      PAOne tMin = actualRange.getLeft();
      PAOne tMax = actualRange.getRight();

      PrimitiveArray pa = PrimitiveArray.factory(childVar.destinationDataPAType(), 2, false);
      pa.addPAOne(tMin);
      pa.addPAOne(tMax);
      tSourceAtts.set("actual_range", pa);

      // make the variable
      EDV newVar = null;
      if (tSourceName.equals(EDV.LON_NAME)) {
        newVar = new EDVLon(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, tMin, tMax);
        lonIndex = dv;
      } else if (tSourceName.equals(EDV.LAT_NAME)) {
        newVar = new EDVLat(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, tMin, tMax);
        latIndex = dv;
      } else if (tSourceName.equals(EDV.ALT_NAME)) {
        newVar = new EDVAlt(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, tMin, tMax);
        altIndex = dv;
      } else if (tSourceName.equals(EDV.DEPTH_NAME)) {
        newVar = new EDVDepth(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, tMin, tMax);
        depthIndex = dv;
      } else if (tSourceName.equals(EDV.TIME_NAME)) { // do time before timeStamp
        newVar =
            new EDVTime(
                datasetID,
                tSourceName,
                tSourceAtts,
                tAddAtts,
                tDataType); // this constructor gets source / sets destination actual_range
        timeIndex = dv;
      } else if (EDVTimeStamp.hasTimeUnits(language, tSourceAtts, tAddAtts)) {
        newVar =
            new EDVTimeStamp(
                datasetID,
                tSourceName,
                "",
                tSourceAtts,
                tAddAtts,
                tDataType); // this constructor gets source / sets destination actual_range
      } else
        newVar = new EDV(datasetID, tSourceName, "", tSourceAtts, tAddAtts, tDataType, tMin, tMax);

      newVar.setActualRangeFromDestinationMinMax(language);
      dataVariables[dv] = newVar;
    }

    // dataVariables defined at this (parent) level
    for (int pv = 0; pv < nParentVariables; pv++)
      makeParentVariable(language, errorInMethod, child0, ndv + pv, tDataVariables.get(pv));

    // make addVariablesWhereAttNames and addVariablesWhereAttValues
    makeAddVariablesWhereAttNamesAndValues(tAddVariablesWhere);

    // ensure the setup is valid
    ensureValid();

    // If the child is a FromErddap, try to subscribe to the remote dataset.
    for (int c = 0; c < nChildren; c++) {
      if (tChildren[c] instanceof FromErddap) tryToSubscribeToChildFromErddap(tChildren[0]);
    }

    // finally
    long cTime = System.currentTimeMillis() - constructionStartMillis;
    if (verbose)
      String2.log(
          (debugMode ? "\n" + this : "")
              + "\n*** EDDTableAggregateRows "
              + datasetID
              + " constructor finished. TIME="
              + cTime
              + "ms"
              + (cTime >= 600000 ? "  (>10m!)" : cTime >= 10000 ? "  (>10s!)" : "")
              + "\n");
  }

  /**
   * This validates a dataVariable that is defined at this (parent) level and stores it in
   * dataVariables[dv].
   */
  private void makeParentVariable(
      int language, String errorInMethod, EDDTable child0, int dv, DataVariableInfo info)
      throws Throwable {
    String tSourceName = info.sourceName();
    String tDestName = info.destinationName();
    String tDataType = info.dataType();
    String varMsg = errorInMethod + "For dataVariable sourceName=" + tSourceName + ": ";
    if (tSourceName == null || tSourceName.isEmpty())
      throw new IllegalArgumentException(
          errorInMethod + "A dataVariable in EDDTableAggregateRows has no sourceName.");
    if (tDestName == null || tDestName.isEmpty())
      throw new IllegalArgumentException(varMsg + "destinationName must be specified.");
    if (tDataType == null || tDataType.isEmpty())
      throw new IllegalArgumentException(varMsg + "dataType must be specified.");
    if (String2.indexOf(child0.dataVariableDestinationNames(), tDestName) >= 0)
      throw new IllegalArgumentException(
          varMsg + "destinationName=" + tDestName + " is already used by the child datasets.");

    if (tSourceName.startsWith("=")) {
      Set<String> needs = Script2.jexlScriptNeedsColumns(tSourceName);
      for (String need : needs) {
        if (String2.indexOf(child0.dataVariableDestinationNames(), need) < 0)
          throw new IllegalArgumentException(
              varMsg
                  + "the script refers to \""
                  + need
                  + "\", which isn't a destinationName of a variable in the child datasets.");
      }
      scriptNeedsColumns.put(tSourceName, needs);

    } else if (tSourceName.startsWith("global:")) {
      if (tSourceName.length() == 7)
        throw new IllegalArgumentException(varMsg + "it must be in the form global:[attName] .");

    } else if (tSourceName.startsWith("variable:")) {
      String varAndAtt = tSourceName.substring(9);
      int po = varAndAtt.indexOf(':');
      if (po <= 0 || po == varAndAtt.length() - 1)
        throw new IllegalArgumentException(
            varMsg + "it must be in the form variable:[varName]:[attName] .");
      String tVarName = varAndAtt.substring(0, po);
      if (String2.indexOf(child0.dataVariableDestinationNames(), tVarName) < 0)
        throw new IllegalArgumentException(
            varMsg
                + "\""
                + tVarName
                + "\" isn't a destinationName of a variable in the child datasets.");

    } else {
      throw new IllegalArgumentException(
          varMsg
              + "dataVariables in EDDTableAggregateRows must be derived variables, so the "
              + "sourceName must start with \"=\" (a script), \"global:\" or \"variable:\". "
              + "The children's variables are included automatically.");
    }

    Attributes tSourceAtts = new Attributes();
    LocalizedAttributes tAddAtts =
        info.attributes() == null ? new LocalizedAttributes() : info.attributes();
    PAOne nan = PAOne.fromDouble(Double.NaN);
    EDV newVar;
    switch (tDestName) {
      case EDV.LON_NAME -> {
        newVar = new EDVLon(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, nan, nan);
        lonIndex = dv;
      }
      case EDV.LAT_NAME -> {
        newVar = new EDVLat(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, nan, nan);
        latIndex = dv;
      }
      case EDV.ALT_NAME -> {
        newVar = new EDVAlt(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, nan, nan);
        altIndex = dv;
      }
      case EDV.DEPTH_NAME -> {
        newVar = new EDVDepth(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType, nan, nan);
        depthIndex = dv;
      }
      case EDV.TIME_NAME -> {
        newVar = new EDVTime(datasetID, tSourceName, tSourceAtts, tAddAtts, tDataType);
        timeIndex = dv;
      }
      default -> {
        if (EDVTimeStamp.hasTimeUnits(language, tSourceAtts, tAddAtts)) {
          newVar =
              new EDVTimeStamp(datasetID, tSourceName, tDestName, tSourceAtts, tAddAtts, tDataType);
        } else {
          newVar = new EDV(datasetID, tSourceName, tDestName, tSourceAtts, tAddAtts, tDataType);
          newVar.setActualRangeFromDestinationMinMax(language);
        }
      }
    }
    dataVariables[dv] = newVar;
  }

  private Pair<PAOne, PAOne> accumulateActualRange(
      List<EDDTable> tChildren, int dv, PAType paType) {
    Optional<Pair<PAOne, PAOne>> optionalRange =
        tChildren.stream()
            .map(c -> c.dataVariables[dv])
            .map(cEdv -> Pair.of(cEdv.destinationMin(), cEdv.destinationMax()))
            .filter(
                range -> !(range.getLeft().isMissingValue() && range.getRight().isMissingValue()))
            .reduce(
                (a, b) -> Pair.of(a.getLeft().min(b.getLeft()), a.getRight().max(b.getRight())));

    return optionalRange.orElseGet(
        () -> {
          PAOne defaultPAOne = new PAOne(paType, "");
          return Pair.of(defaultPAOne, defaultPAOne);
        });
  }

  /**
   * This does the actual incremental update of this dataset (i.e., for real time datasets).
   *
   * <p>Concurrency issue: The changes here are first prepared and then applied as quickly as
   * possible (but not atomically!). There is a chance that another thread will get inconsistent
   * information (from some things updated and some things not yet updated). But I don't want to
   * synchronize all activities of this class.
   *
   * @param language the index of the selected language
   * @param msg the start of a log message, e.g., "update(thisDatasetID): ".
   * @param startUpdateMillis the currentTimeMillis at the start of this update.
   * @return true if a change was made
   * @throws Throwable if serious trouble. For simple failures, this writes info to log.txt but
   *     doesn't throw an exception. If the dataset has changed in a serious / incompatible way and
   *     needs a full reload, this throws WaitThenTryAgainException (usually, catcher calls
   *     LoadDatasets.tryToUnload(...) and EDD.requestReloadASAP(tDatasetID)).. If the changes
   *     needed are probably fine but are too extensive to deal with here, this calls
   *     EDD.requestReloadASAP(tDatasetID) and returns without doing anything.
   */
  @Override
  public boolean lowUpdate(int language, String msg, long startUpdateMillis) throws Throwable {

    // update the children
    boolean anyChange = false;
    int ndv = nChildVariables; // parent-level variables don't have a range from the children

    PAOne tMin[] = new PAOne[ndv];
    PAOne tMax[] = new PAOne[ndv];
    EDDTable tChild = getChild(language, 0);
    for (int dvi = 0; dvi < ndv; dvi++) {

      Pair<PAOne, PAOne> actualRange =
          accumulateActualRange(
              List.of(children), dvi, tChild.dataVariables[dvi].destinationDataPAType());

      tMin[dvi] = actualRange.getLeft();
      tMax[dvi] = actualRange.getRight();
    }

    for (int c = 0; c < nChildren; c++) {
      tChild = getChild(language, c);
      if (tChild.lowUpdate(language, msg, startUpdateMillis)) anyChange = true;
    }
    for (int dvi = 0; dvi < ndv; dvi++) {
      dataVariables[dvi].setDestinationMinMax(tMin[dvi], tMax[dvi]);
      dataVariables[dvi].setActualRangeFromDestinationMinMax(language);
    }

    return anyChange;
  }

  /**
   * This returns a list of childDatasetIDs. Most dataset types don't have any children. A few, like
   * EDDGridSideBySide do, so they overwrite this method to return the IDs.
   *
   * @return a new list of childDatasetIDs.
   */
  @Override
  public StringArray childDatasetIDs() {
    StringArray sa = new StringArray();
    try {
      for (int i = 0; i < nChildren; i++) {
        if (children[i] != null) sa.add(children[i].datasetID());
        else if (localChildrenID[i] != null) sa.add(localChildrenID[i]);
      }
    } catch (Exception e) {
      String2.log("Error caught in edd.childDatasetIDs(): " + MustBe.throwableToString(e));
    }
    return sa;
  }

  /** This gets the specified child dataset, whether local fromErddap or otherwise. */
  private EDDTable getChild(int language, int c) {
    EDDTable tChild = children[c];
    if (tChild == null) {
      tChild = erddap.tableDatasetHashMap.get(localChildrenID[c]);
      if (tChild == null) {
        EDD.requestReloadASAP(localChildrenID[c]);
        throw new WaitThenTryAgainException(
            EDStatic.simpleBilingual(language, Message.WAIT_THEN_TRY_AGAIN)
                + "\n(underlying local child["
                + c
                + "] datasetID="
                + localChildrenID[c]
                + " not found)");
      }
    }
    return tChild;
  }

  /**
   * This gets the data (chunk by chunk) from this EDDTable for the OPeNDAP DAP-style query and
   * writes it to the TableWriter. See the EDDTable method documentation.
   *
   * @param language the index of the selected language
   * @param loggedInAs the user's login name if logged in (or null if not logged in).
   * @param requestUrl the part of the user's request, after EDStatic.config.baseUrl, before '?'.
   * @param userDapQuery the part of the user's request after the '?', still percentEncoded, may be
   *     null.
   * @param tableWriter
   * @throws Throwable if trouble (notably, WaitThenTryAgainException)
   */
  @Override
  public void getDataForDapQuery(
      int language,
      String loggedInAs,
      String requestUrl,
      String userDapQuery,
      TableWriter tableWriter)
      throws Throwable {

    // If there are parent-level variables, the children can't handle the user's query directly.
    // Each child gets a query for just its own variables and constraints,
    // and the derived columns are added to each chunk of results.
    boolean hasParentVariables = dataVariables.length > nChildVariables;
    String childQuery = userDapQuery;
    List<Integer> neededParentVariables = null;
    if (hasParentVariables) {
      neededParentVariables = new ArrayList<>();
      childQuery = makeChildQuery(language, userDapQuery, neededParentVariables);
    }

    // tableWriter
    tableWriter.ignoreFinish = true;

    // pass the request to each child, and accumulate the results
    for (int c = 0; c < nChildren; c++) {
      try {
        // get data from this child. It's nice that:
        // * each child can parse and handle parts its own way
        //  e.g., sourceCanConstrainStringData
        // * each child handles standardizeResultsTable and applies constraints.
        // * each child has the same destination names and units for the same vars.
        // * this will call tableWriter.finish(), but it will be ignored
        EDDTable tChild = getChild(language, c);
        TableWriter childTableWriter =
            hasParentVariables
                ? new ParentVariablesTableWriter(
                    language, tableWriter, tChild, neededParentVariables, requestUrl, userDapQuery)
                : tableWriter;
        tChild.getDataForDapQuery(
            language, EDStatic.loggedInAsSuperuser, requestUrl, childQuery, childTableWriter);

        // no more data?
        if (tableWriter.noMoreDataPlease) break;

      } catch (Throwable t) {
        // no results is okay
        String msg = t.toString();
        if (msg.indexOf(MustBe.THERE_IS_NO_DATA) >= 0) continue;

        // rethrow, including WaitThenTryAgainException
        throw t;
      }
    }

    // finish
    tableWriter.ignoreFinish = false;
    tableWriter.finish();
  }

  /**
   * This makes the query that is sent to each child when this dataset has parent-level variables.
   * The child query requests the children's variables that are needed (requested, constrained, or
   * used by a needed script) and includes only the constraints on the children's variables. All
   * constraints (including those on parent-level variables) and server-side functions are applied
   * later, to the standardized results.
   *
   * @param userDapQuery the user's query, still percentEncoded
   * @param neededParentVariables receives the indices (in dataVariables) of the parent-level
   *     variables which are requested or constrained
   * @return the percentEncoded query for the children
   */
  private String makeChildQuery(
      int language, String userDapQuery, List<Integer> neededParentVariables) throws Throwable {
    StringArray resultsVariables = new StringArray();
    StringArray constraintVariables = new StringArray();
    StringArray constraintOps = new StringArray();
    StringArray constraintValues = new StringArray();
    parseUserDapQuery(
        language,
        userDapQuery,
        resultsVariables,
        constraintVariables,
        constraintOps,
        constraintValues, // non-regex EDVTimeStamp conValues will be ""+epochSeconds
        false);

    String[] destNames = dataVariableDestinationNames();
    LinkedHashSet<String> childResults = new LinkedHashSet<>();
    BitSet needed = new BitSet();
    StringArray allNeeded = (StringArray) resultsVariables.clone();
    allNeeded.append(constraintVariables);
    for (int i = 0; i < allNeeded.size(); i++) {
      int dv = String2.indexOf(destNames, allNeeded.get(i));
      if (dv < nChildVariables) {
        childResults.add(destNames[dv]);
      } else {
        needed.set(dv);
        Set<String> scriptNeeds = scriptNeedsColumns.get(dataVariables[dv].sourceName());
        if (scriptNeeds != null) childResults.addAll(scriptNeeds);
      }
    }
    for (int dv = needed.nextSetBit(0); dv >= 0; dv = needed.nextSetBit(dv + 1))
      neededParentVariables.add(dv);
    // A child needs at least one variable to know how many rows there are.
    if (childResults.isEmpty()) childResults.add(destNames[0]);

    StringBuilder sb = new StringBuilder();
    for (String name : childResults) {
      if (sb.length() > 0) sb.append(',');
      sb.append(SSR.minimalPercentEncode(name));
    }
    for (int cv = 0; cv < constraintVariables.size(); cv++) {
      int dv = String2.indexOf(destNames, constraintVariables.get(cv));
      if (dv >= nChildVariables) continue; // applied later, in standardizeResultsTable
      String op = constraintOps.get(cv);
      String value = constraintValues.get(cv);
      PAType destType = dataVariables[dv].destinationDataPAType();
      if (op.equals(PrimitiveArray.REGEX_OP)
          || destType == PAType.STRING
          || destType == PAType.CHAR) {
        value = String2.toJson(value);
      } else if (value.isEmpty()) {
        value = "NaN"; // e.g., a missing time value
      }
      sb.append('&').append(SSR.minimalPercentEncode(destNames[dv] + op + value));
    }
    return sb.toString();
  }

  /**
   * This adds the columns for the parent-level variables to a chunk of a child's results.
   *
   * @param child the child dataset that supplied the table's rows
   * @param table a chunk of the child's (standardized) results, with destinationNames as column
   *     names
   * @param neededParentVariables the indices (in dataVariables) of the variables to add
   */
  private void addParentVariableColumns(
      int language, EDDTable child, Table table, List<Integer> neededParentVariables)
      throws Throwable {
    int nRows = table.nRows();
    StringArray scriptNames = new StringArray();
    StringArray scriptTypes = new StringArray();
    for (int dv : neededParentVariables) {
      EDV edv = dataVariables[dv];
      String sourceName = edv.sourceName();
      PrimitiveArray att = null;
      if (sourceName.startsWith("=")) {
        scriptNames.add(sourceName);
        scriptTypes.add(edv.sourceDataType());
        continue;
      } else if (sourceName.startsWith("global:")) {
        att = child.combinedGlobalAttributes().get(language, sourceName.substring(7));
      } else if (sourceName.startsWith("variable:")) {
        String varAndAtt = sourceName.substring(9);
        int po = varAndAtt.indexOf(':');
        EDV childVar = child.findDataVariableByDestinationName(varAndAtt.substring(0, po));
        att = childVar.combinedAttributes().get(language, varAndAtt.substring(po + 1));
      }
      // If the attribute isn't in this child, the column is left out
      // and standardizeResultsTable treats it as all missing values.
      if (att != null && att.size() > 0)
        table.addColumn(sourceName, makeAttributeColumn(att, edv.sourceDataPAType(), nRows));
    }
    convertScriptColumnsToDataColumns("", table, scriptNames, scriptTypes, scriptNeedsColumns);
  }

  /**
   * This makes a column with nRows copies of an attribute's value. Like EDDTableFromFiles, if the
   * attribute has several values, a String column gets all of them (as a CSV list) and a numeric
   * column gets the first.
   */
  private static PrimitiveArray makeAttributeColumn(PrimitiveArray att, PAType paType, int nRows) {
    PrimitiveArray value = PrimitiveArray.copyFactory(paType, att);
    if (value.size() > 1) {
      if (value instanceof StringArray) value.setString(0, att.toString());
      value.removeRange(1, value.size());
    }
    PrimitiveArray pa = PrimitiveArray.factory(paType, nRows, false);
    for (int row = 0; row < nRows; row++) pa.addFromPA(value, 0);
    return pa;
  }

  /**
   * This receives chunks of results from one child, adds the parent-level variables, standardizes
   * the chunks for this dataset (which applies all of the user's constraints and keeps just the
   * requested variables), and passes them on to the real tableWriter.
   */
  private class ParentVariablesTableWriter extends TableWriter {
    private final TableWriter otherTableWriter;
    private final EDDTable child;
    private final List<Integer> neededParentVariables;
    private final String requestUrl;
    private final String userDapQuery;

    ParentVariablesTableWriter(
        int tLanguage,
        TableWriter tOtherTableWriter,
        EDDTable tChild,
        List<Integer> tNeededParentVariables,
        String tRequestUrl,
        String tUserDapQuery) {
      super(tLanguage, null, null, null);
      otherTableWriter = tOtherTableWriter;
      child = tChild;
      neededParentVariables = tNeededParentVariables;
      requestUrl = tRequestUrl;
      userDapQuery = tUserDapQuery;
    }

    @Override
    public void writeSome(Table table) throws Throwable {
      if (table.nRows() == 0) return;
      addParentVariableColumns(language, child, table, neededParentVariables);
      standardizeResultsTable(language, requestUrl, userDapQuery, table);
      otherTableWriter.writeSome(table);
      noMoreDataPlease = otherTableWriter.noMoreDataPlease;
    }

    /** The parent dataset finishes otherTableWriter after all children are done. */
    @Override
    public void finish() {}

    @Override
    public void close() {}
  }

  @Override
  public Table getFilesUrlList(HttpServletRequest request, String loggedInAs, int language)
      throws Throwable {
    Table table = FileVisitorDNLS.makeEmptyTable();
    for (int child = 0; child < children.length; child++) {
      if (children[child].accessibleViaFiles) {
        Table childTable = children[child].getFilesUrlList(request, loggedInAs, language);
        if (childTable != null) {
          table.append(childTable);
        }
      }
    }
    return table;
  }
}
