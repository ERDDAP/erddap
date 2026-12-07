package gov.noaa.pfel.erddap.jte;

/**
 * View model representing a dimension constraint row (with Start/Stop inputs, step buttons, and
 * slider) in the griddap Make A Graph (.graph) JTE template.
 */
public class GriddapGraphAxisConstraint {

  private final int index;
  private final String displayName;
  private final String tooltipImageHtml;
  private final boolean showStartAndStop;
  private final String startValue;
  private final String stopValue;
  private final String rangeTooltip;
  private final int startFieldSize;
  private final int stopFieldSize;
  private final String startButtonsHtml;
  private final String stopButtonsHtml;
  private final String sliderHtml;

  public GriddapGraphAxisConstraint(
      int index,
      String displayName,
      String tooltipImageHtml,
      boolean showStartAndStop,
      String startValue,
      String stopValue,
      String rangeTooltip,
      int startFieldSize,
      int stopFieldSize,
      String startButtonsHtml,
      String stopButtonsHtml,
      String sliderHtml) {
    this.index = index;
    this.displayName = displayName == null ? "" : displayName;
    this.tooltipImageHtml = tooltipImageHtml == null ? "" : tooltipImageHtml;
    this.showStartAndStop = showStartAndStop;
    this.startValue = startValue == null ? "" : startValue;
    this.stopValue = stopValue == null ? "" : stopValue;
    this.rangeTooltip = rangeTooltip == null ? "" : rangeTooltip;
    this.startFieldSize = startFieldSize;
    this.stopFieldSize = stopFieldSize;
    this.startButtonsHtml = startButtonsHtml == null ? "" : startButtonsHtml;
    this.stopButtonsHtml = stopButtonsHtml == null ? "" : stopButtonsHtml;
    this.sliderHtml = sliderHtml == null ? "" : sliderHtml;
  }

  public int getIndex() {
    return index;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getTooltipImageHtml() {
    return tooltipImageHtml;
  }

  public boolean isShowStartAndStop() {
    return showStartAndStop;
  }

  public String getStartValue() {
    return startValue;
  }

  public String getStopValue() {
    return stopValue;
  }

  public String getRangeTooltip() {
    return rangeTooltip;
  }

  public int getStartFieldSize() {
    return startFieldSize;
  }

  public int getStopFieldSize() {
    return stopFieldSize;
  }

  public String getStartButtonsHtml() {
    return startButtonsHtml;
  }

  public String getStopButtonsHtml() {
    return stopButtonsHtml;
  }

  public String getSliderHtml() {
    return sliderHtml;
  }
}
