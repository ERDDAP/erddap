package gov.noaa.pfel.erddap.jte;

/** View model for one colorbar legend image in wms_dataset.jte. */
public class WmsLegendItem {

  private final String varName;
  private final String imageUrl;

  public WmsLegendItem(String varName, String imageUrl) {
    this.varName = varName == null ? "" : varName;
    this.imageUrl = imageUrl == null ? "" : imageUrl;
  }

  public String getVarName() {
    return varName;
  }

  public String getImageUrl() {
    return imageUrl;
  }
}
