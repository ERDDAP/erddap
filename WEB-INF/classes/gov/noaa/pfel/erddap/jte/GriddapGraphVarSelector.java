package gov.noaa.pfel.erddap.jte;

import java.util.List;

/**
 * View model representing a variable selector row (e.g., X Axis, Y Axis, Color, U, V) in the
 * griddap Make A Graph (.graph) JTE template.
 */
public class GriddapGraphVarSelector {

  private final int index;
  private final String label;
  private final List<String> options;
  private final int selectedIndex;
  private final String helpHtml;

  public GriddapGraphVarSelector(
      int index, String label, List<String> options, int selectedIndex, String helpHtml) {
    this.index = index;
    this.label = label == null ? "" : label;
    this.options = options == null ? List.of() : options;
    this.selectedIndex = selectedIndex;
    this.helpHtml = helpHtml == null ? "" : helpHtml;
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
}
