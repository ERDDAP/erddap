package gov.noaa.pfel.erddap.jte;

public class GriddapAxisVariable {
  private final int index;
  private final String name;
  private final String displayName;
  private final String tooltipImageHtml;
  private final boolean checked;
  private final String start;
  private final String stride;
  private final String stop;
  private final String rangeTooltip;
  private final int nValues;
  private final String spacing;
  private final String sliderHtml;

  public GriddapAxisVariable(
      int index,
      String name,
      String displayName,
      String tooltipImageHtml,
      boolean checked,
      String start,
      String stride,
      String stop,
      String rangeTooltip,
      int nValues,
      String spacing,
      String sliderHtml) {
    this.index = index;
    this.name = name;
    this.displayName = displayName;
    this.tooltipImageHtml = tooltipImageHtml;
    this.checked = checked;
    this.start = start;
    this.stride = stride;
    this.stop = stop;
    this.rangeTooltip = rangeTooltip;
    this.nValues = nValues;
    this.spacing = spacing;
    this.sliderHtml = sliderHtml;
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

  public String getStart() {
    return start;
  }

  public String getStride() {
    return stride;
  }

  public String getStop() {
    return stop;
  }

  public String getRangeTooltip() {
    return rangeTooltip;
  }

  public int getNValues() {
    return nValues;
  }

  public String getSpacing() {
    return spacing;
  }

  public String getSliderHtml() {
    return sliderHtml;
  }
}
