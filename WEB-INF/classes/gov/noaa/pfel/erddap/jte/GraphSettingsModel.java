package gov.noaa.pfel.erddap.jte;

import java.util.List;

/**
 * View model holding the parsed Graph Settings state for Make A Graph (.graph) JTE templates
 * (shared by griddap and tabledap).
 */
public class GraphSettingsModel {

  public static final List<String> MARKER_SIZES =
      List.of(
          "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16", "17", "18");

  public static final List<String> CONTINUITY_OPTIONS = List.of("", "Continuous", "Discrete");

  public static final List<String> Y_ASCENDING_OPTIONS = List.of("Ascending", "Descending");

  public static final List<String> Y_SCALE_OPTIONS = List.of("", "Linear", "Log");

  private final boolean showMarker;
  private final int markerTypeIndex;
  private final int markerSizeIndex;

  private final boolean showColor;
  private final int colorIndex;

  private final boolean showColorBar;
  private final int paletteIndex;
  private final int continuousIndex;
  private final int scaleIndex;
  private final String palMin;
  private final String palMax;
  private final int pSectionsIndex;

  private final boolean showVectorStandard;
  private final String vectorStandard;

  private final boolean showLandMask;
  private final int landMaskIndex;

  private final String yRangeMin;
  private final String yRangeMax;
  private final boolean yAscending;
  private final int yAxisScaleIndex;

  public GraphSettingsModel(
      boolean showMarker,
      int markerTypeIndex,
      int markerSizeIndex,
      boolean showColor,
      int colorIndex,
      boolean showColorBar,
      int paletteIndex,
      int continuousIndex,
      int scaleIndex,
      String palMin,
      String palMax,
      int pSectionsIndex,
      boolean showVectorStandard,
      String vectorStandard,
      boolean showLandMask,
      int landMaskIndex,
      String yRangeMin,
      String yRangeMax,
      boolean yAscending,
      int yAxisScaleIndex) {
    this.showMarker = showMarker;
    this.markerTypeIndex = markerTypeIndex;
    this.markerSizeIndex = markerSizeIndex;
    this.showColor = showColor;
    this.colorIndex = colorIndex;
    this.showColorBar = showColorBar;
    this.paletteIndex = paletteIndex;
    this.continuousIndex = continuousIndex;
    this.scaleIndex = scaleIndex;
    this.palMin = palMin == null ? "" : palMin;
    this.palMax = palMax == null ? "" : palMax;
    this.pSectionsIndex = pSectionsIndex;
    this.showVectorStandard = showVectorStandard;
    this.vectorStandard = vectorStandard == null ? "" : vectorStandard;
    this.showLandMask = showLandMask;
    this.landMaskIndex = landMaskIndex;
    this.yRangeMin = yRangeMin == null ? "" : yRangeMin;
    this.yRangeMax = yRangeMax == null ? "" : yRangeMax;
    this.yAscending = yAscending;
    this.yAxisScaleIndex = yAxisScaleIndex;
  }

  public boolean isShowMarker() {
    return showMarker;
  }

  public int getMarkerTypeIndex() {
    return markerTypeIndex;
  }

  public int getMarkerSizeIndex() {
    return markerSizeIndex;
  }

  public boolean isShowColor() {
    return showColor;
  }

  public int getColorIndex() {
    return colorIndex;
  }

  public boolean isShowColorBar() {
    return showColorBar;
  }

  public int getPaletteIndex() {
    return paletteIndex;
  }

  public int getContinuousIndex() {
    return continuousIndex;
  }

  public int getScaleIndex() {
    return scaleIndex;
  }

  public String getPalMin() {
    return palMin;
  }

  public String getPalMax() {
    return palMax;
  }

  public int getPSectionsIndex() {
    return pSectionsIndex;
  }

  public boolean isShowVectorStandard() {
    return showVectorStandard;
  }

  public String getVectorStandard() {
    return vectorStandard;
  }

  public boolean isShowLandMask() {
    return showLandMask;
  }

  public int getLandMaskIndex() {
    return landMaskIndex;
  }

  public String getYRangeMin() {
    return yRangeMin;
  }

  public String getYRangeMax() {
    return yRangeMax;
  }

  public boolean isYAscending() {
    return yAscending;
  }

  public int getYAxisScaleIndex() {
    return yAxisScaleIndex;
  }
}
