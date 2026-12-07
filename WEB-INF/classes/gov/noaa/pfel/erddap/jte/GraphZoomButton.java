package gov.noaa.pfel.erddap.jte;

/**
 * View model for a zoom or range-shift control (text button, image button, or spacer gap) in the
 * Make A Graph (.graph) right-hand preview panel (shared by griddap and tabledap).
 */
public class GraphZoomButton {

  private final boolean gap;
  private final int gapSpaces;
  private final String name;
  private final String label;
  private final String imageUrl;
  private final String alt;
  private final String tooltip;
  private final String onMouseUp;
  private final boolean disabled;
  private final String cssClass;

  private GraphZoomButton(
      boolean gap,
      int gapSpaces,
      String name,
      String label,
      String imageUrl,
      String alt,
      String tooltip,
      String onMouseUp,
      boolean disabled,
      String cssClass) {
    this.gap = gap;
    this.gapSpaces = gapSpaces;
    this.name = name == null ? "" : name;
    this.label = label == null ? "" : label;
    this.imageUrl = imageUrl == null ? "" : imageUrl;
    this.alt = alt == null ? "" : alt;
    this.tooltip = tooltip == null ? "" : tooltip;
    this.onMouseUp = onMouseUp == null ? "" : onMouseUp;
    this.disabled = disabled;
    this.cssClass = cssClass == null ? "" : cssClass;
  }

  public static GraphZoomButton textButton(
      String name,
      String label,
      String tooltip,
      String onMouseUp,
      boolean disabled,
      String cssClass) {
    return new GraphZoomButton(
        false, 0, name, label, "", "", tooltip, onMouseUp, disabled, cssClass);
  }

  public static GraphZoomButton imageButton(
      String imageUrl, String alt, String tooltip, String onMouseUp) {
    return new GraphZoomButton(false, 0, "", "", imageUrl, alt, tooltip, onMouseUp, false, "B");
  }

  public static GraphZoomButton spacerGap(int gapSpaces) {
    return new GraphZoomButton(true, gapSpaces, "", "", "", "", "", "", false, "");
  }

  public boolean isGap() {
    return gap;
  }

  public int getGapSpaces() {
    return gapSpaces;
  }

  public boolean isImage() {
    return !gap && !imageUrl.isEmpty();
  }

  public String getName() {
    return name;
  }

  public String getLabel() {
    return label;
  }

  public String getImageUrl() {
    return imageUrl;
  }

  public String getAlt() {
    return alt;
  }

  public String getTooltip() {
    return tooltip;
  }

  public String getOnMouseUp() {
    return onMouseUp;
  }

  public boolean isDisabled() {
    return disabled;
  }

  public String getCssClass() {
    return cssClass;
  }
}
