package gov.noaa.pfel.erddap.jte;

import java.util.List;

/** View model for one non-lat/lon axis selector (time, elevation, or dim_*) in wms_dataset.jte. */
public class WmsAxisSelector {

  private final String name;
  private final List<String> options;
  private final int selectedIndex;
  private final boolean show100Buttons;
  private final boolean show1000Buttons;

  public WmsAxisSelector(
      String name,
      List<String> options,
      int selectedIndex,
      boolean show100Buttons,
      boolean show1000Buttons) {
    this.name = name == null ? "" : name;
    this.options = options == null ? List.of() : options;
    this.selectedIndex = selectedIndex;
    this.show100Buttons = show100Buttons;
    this.show1000Buttons = show1000Buttons;
  }

  public String getName() {
    return name;
  }

  public List<String> getOptions() {
    return options;
  }

  public int getSelectedIndex() {
    return selectedIndex;
  }

  public boolean isSingleValue() {
    return options.size() <= 1;
  }

  public String getSingleValue() {
    return options.isEmpty() ? "" : options.get(0);
  }

  public boolean isShow100Buttons() {
    return show100Buttons;
  }

  public boolean isShow1000Buttons() {
    return show1000Buttons;
  }
}
