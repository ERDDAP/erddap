package gov.noaa.pfel.erddap.jte;

import java.util.Objects;

/** Immutable view model for a View option control on the tabledap Subset page. */
public class SubsetViewOption {
  private final String param;
  private final String title;
  private final String tooltipHtml;
  private final boolean checkbox;
  private final boolean checked;
  private final int selectedValue;
  private final boolean visible;

  public SubsetViewOption(
      final String param,
      final String title,
      final String tooltipHtml,
      final boolean checkbox,
      final boolean checked,
      final int selectedValue,
      final boolean visible) {
    this.param = Objects.requireNonNullElse(param, "");
    this.title = Objects.requireNonNullElse(title, "");
    this.tooltipHtml = Objects.requireNonNullElse(tooltipHtml, "");
    this.checkbox = checkbox;
    this.checked = checked;
    this.selectedValue = selectedValue;
    this.visible = visible;
  }

  public String getParam() {
    return param;
  }

  public String getTitle() {
    return title;
  }

  public String getTooltipHtml() {
    return tooltipHtml;
  }

  public boolean isCheckbox() {
    return checkbox;
  }

  public boolean isChecked() {
    return checked;
  }

  public int getSelectedValue() {
    return selectedValue;
  }

  public boolean isVisible() {
    return visible;
  }
}
