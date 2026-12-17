package gov.noaa.pfel.erddap.jte;

import java.util.List;

/**
 * View model for one variable selector row (X, Y, Color, Stick, or Vector) in tabledap_graph.jte.
 */
public class TabledapGraphVarSelector {

  private final int index;
  private final String label;
  private final List<String> options;
  private final int selectedIndex;
  private final String helpHtml;
  private final boolean showPlusMinus;

  public TabledapGraphVarSelector(
      int index,
      String label,
      List<String> options,
      int selectedIndex,
      String helpHtml,
      boolean showPlusMinus) {
    this.index = index;
    this.label = label == null ? "" : label;
    this.options = options == null ? List.of() : options;
    this.selectedIndex = selectedIndex;
    this.helpHtml = helpHtml == null ? "" : helpHtml;
    this.showPlusMinus = showPlusMinus;
  }

  public int getIndex() {
    return index;
  }

  public String getLabel() {
    return label;
  }

  public List<String> getOptions() {
    return options;
  }

  public int getSelectedIndex() {
    return selectedIndex;
  }

  public String getHelpHtml() {
    return helpHtml;
  }

  public boolean isShowPlusMinus() {
    return showPlusMinus;
  }
}
