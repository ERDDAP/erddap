package gov.noaa.pfel.erddap.jte;

import java.util.List;
import java.util.Objects;

/** Immutable view model for a subset variable selector row on the tabledap Subset page. */
public class SubsetVariableRow {
  private final String name;
  private final String tooltipHtml;
  private final List<String> options;
  private final int selectedIndex;
  private final boolean lastP;
  private final String units;
  private final int optionCount;
  private final String singleOption;

  public SubsetVariableRow(
      final String name,
      final String tooltipHtml,
      final List<String> options,
      final int selectedIndex,
      final boolean lastP,
      final String units,
      final int optionCount,
      final String singleOption) {
    this.name = Objects.requireNonNullElse(name, "");
    this.tooltipHtml = Objects.requireNonNullElse(tooltipHtml, "");
    this.options = options == null ? List.of() : List.copyOf(options);
    this.selectedIndex = selectedIndex;
    this.lastP = lastP;
    this.units = Objects.requireNonNullElse(units, "");
    this.optionCount = optionCount;
    this.singleOption = Objects.requireNonNullElse(singleOption, "");
  }

  public String getName() {
    return name;
  }

  public String getTooltipHtml() {
    return tooltipHtml;
  }

  public List<String> getOptions() {
    return options;
  }

  public int getSelectedIndex() {
    return selectedIndex;
  }

  public boolean isLastP() {
    return lastP;
  }

  public String getUnits() {
    return units;
  }

  public int getOptionCount() {
    return optionCount;
  }

  public String getSingleOption() {
    return singleOption;
  }
}
