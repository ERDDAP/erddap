package gov.noaa.pfel.erddap.jte;

import java.util.List;

/**
 * View model for one optional constraint row (plus optional distinct-values row) in
 * tabledap_graph.jte.
 */
public class TabledapGraphConstraintRow {

  private final int rowIndex;
  private final int selectedVarIndex;
  private final String varOnChangeJs;
  private final int opAIndex;
  private final String valA;
  private final String tooltipA;
  private final int opBIndex;
  private final String valB;
  private final String tooltipB;
  private final boolean hasDistinctOptions;
  private final boolean distinctVisible;
  private final List<String> distinctOptions;
  private final int selectedDistinctIndex;

  public TabledapGraphConstraintRow(
      int rowIndex,
      int selectedVarIndex,
      String varOnChangeJs,
      int opAIndex,
      String valA,
      String tooltipA,
      int opBIndex,
      String valB,
      String tooltipB,
      boolean hasDistinctOptions,
      boolean distinctVisible,
      List<String> distinctOptions,
      int selectedDistinctIndex) {
    this.rowIndex = rowIndex;
    this.selectedVarIndex = selectedVarIndex;
    this.varOnChangeJs = varOnChangeJs == null ? "" : varOnChangeJs;
    this.opAIndex = opAIndex;
    this.valA = valA == null ? "" : valA;
    this.tooltipA = tooltipA == null ? "" : tooltipA;
    this.opBIndex = opBIndex;
    this.valB = valB == null ? "" : valB;
    this.tooltipB = tooltipB == null ? "" : tooltipB;
    this.hasDistinctOptions = hasDistinctOptions;
    this.distinctVisible = distinctVisible;
    this.distinctOptions = distinctOptions == null ? List.of("") : distinctOptions;
    this.selectedDistinctIndex = selectedDistinctIndex;
  }

  public int getRowIndex() {
    return rowIndex;
  }

  public int getSelectedVarIndex() {
    return selectedVarIndex;
  }

  public String getVarOnChangeJs() {
    return varOnChangeJs;
  }

  public int getOpAIndex() {
    return opAIndex;
  }

  public String getValA() {
    return valA;
  }

  public String getTooltipA() {
    return tooltipA;
  }

  public int getOpBIndex() {
    return opBIndex;
  }

  public String getValB() {
    return valB;
  }

  public String getTooltipB() {
    return tooltipB;
  }

  public boolean isHasDistinctOptions() {
    return hasDistinctOptions;
  }

  public boolean isDistinctVisible() {
    return distinctVisible;
  }

  public List<String> getDistinctOptions() {
    return distinctOptions;
  }

  public int getSelectedDistinctIndex() {
    return selectedDistinctIndex;
  }
}
