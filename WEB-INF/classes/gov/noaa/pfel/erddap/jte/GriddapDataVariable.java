package gov.noaa.pfel.erddap.jte;

public class GriddapDataVariable {
  private final int index;
  private final String name;
  private final String displayName;
  private final String tooltipImageHtml;
  private final boolean checked;

  public GriddapDataVariable(
      int index, String name, String displayName, String tooltipImageHtml, boolean checked) {
    this.index = index;
    this.name = name;
    this.displayName = displayName;
    this.tooltipImageHtml = tooltipImageHtml;
    this.checked = checked;
  }

  public int getIndex() {
    return index;
  }

  public String getName() {
    return name;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getTooltipImageHtml() {
    return tooltipImageHtml;
  }

  public boolean isChecked() {
    return checked;
  }
}
