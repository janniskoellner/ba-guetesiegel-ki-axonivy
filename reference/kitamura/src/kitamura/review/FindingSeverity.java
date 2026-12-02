package kitamura.review;

/**
 * How serious a {@link ValidationFinding} is.
 *
 * <p>
 * Only {@link #ERROR} blocks the review: the dialog refuses to hand the invoice on as long as one is
 * open. A {@link #WARNING} points at something the reviewer should look at, an {@link #INFO} is pure
 * context.
 * </p>
 *
 * <p>
 * The presentation attributes live here so the review dialog does not have to spell out a ternary
 * chain per finding - there is exactly one place that decides how a severity looks.
 * </p>
 */
public enum FindingSeverity {

  ERROR("error", "si si-alert-circle"),
  WARNING("warning", "si si-alert-triangle"),
  INFO("info", "si si-information-circle");

  private final String key;
  private final String icon;

  private FindingSeverity(String key, String icon) {
    this.key = key;
    this.icon = icon;
  }

  /** Lower case name, used as CSS class suffix and in EL comparisons. */
  public String getKey() {
    return key;
  }

  /** Streamline icon class of this severity. */
  public String getIcon() {
    return icon;
  }
}
