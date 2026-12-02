package kitamura.idp.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The time a service was rendered in. Dates are {@code yyyy-MM-dd}.
 *
 * <p>
 * natif.ai answers this field in one of two shapes and both end up here: a single day, then
 * {@link #getValue()} holds it and {@link #getStartDate()} is {@code null}; or a range, then it is
 * the other way round. Read it through {@link #start()} and {@link #end()} to be free of the
 * difference.
 * </p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Period extends TextExtraction {

  private static final long serialVersionUID = 1L;

  @JsonProperty("start_date")
  private TextExtraction startDate;

  @JsonProperty("end_date")
  private TextExtraction endDate;

  /** First day of the range; {@code null} when a single day was extracted. */
  public TextExtraction getStartDate() {
    return startDate;
  }

  public void setStartDate(TextExtraction startDate) {
    this.startDate = startDate;
  }

  /** Last day of the range; {@code null} when a single day was extracted. */
  public TextExtraction getEndDate() {
    return endDate;
  }

  public void setEndDate(TextExtraction endDate) {
    this.endDate = endDate;
  }

  /**
   * @return the day the period starts on, no matter which of the two shapes was answered, or
   *         {@code null} when nothing was extracted
   */
  @JsonIgnore
  public TextExtraction start() {
    if (startDate != null) {
      return startDate;
    }
    return getValue() == null ? null : this;
  }

  /**
   * @return the day the period ends on; a single day answers itself, so a range of one day comes
   *         out of {@link #start()} and {@link #end()} alike
   */
  @JsonIgnore
  public TextExtraction end() {
    if (endDate != null) {
      return endDate;
    }
    return getValue() == null ? null : this;
  }

  /** {@code true} when natif.ai found a single day instead of a range. */
  @JsonIgnore
  public boolean isSingleDate() {
    return startDate == null && endDate == null && getValue() != null;
  }
}
