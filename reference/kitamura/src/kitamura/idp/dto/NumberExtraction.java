package kitamura.idp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * An extracted field whose value is a number - amounts, quantities, tax rates.
 *
 * <p>
 * natif.ai answers a number, but falls back to the text it read when that text is no number it can
 * make sense of. {@link #getValue()} then stays {@code null} while {@link #getRawValue()} still
 * holds what stood on the document, so nothing is lost silently.
 * </p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class NumberExtraction extends Extraction {

  private static final long serialVersionUID = 1L;

  private Double value;
  private String rawValue;

  /** The number, or {@code null} when the field was not found or holds no number. */
  public Double getValue() {
    return value;
  }

  /** The value as it came in, also for a text natif.ai could not turn into a number. */
  public String getRawValue() {
    return rawValue;
  }

  /**
   * Takes the value in both shapes the API may answer it in.
   *
   * @param raw a JSON number or a JSON string
   */
  @JsonProperty("value")
  public void setValue(Object raw) {
    this.rawValue = raw == null ? null : String.valueOf(raw);
    this.value = toDouble(raw);
  }

  @Override
  public Object value() {
    return value;
  }

  @Override
  public String toString() {
    return value == null ? String.valueOf(rawValue) : String.valueOf(value);
  }

  /** Reads a number out of a JSON number or out of the text natif.ai fell back to. */
  private static Double toDouble(Object raw) {
    if (raw == null) {
      return null;
    }
    if (raw instanceof Number) {
      return ((Number) raw).doubleValue();
    }
    String text = String.valueOf(raw).trim().replace(" ", "").replace(" ", "");
    if (text.isEmpty()) {
      return null;
    }
    int comma = text.lastIndexOf(',');
    int dot = text.lastIndexOf('.');
    if (comma >= 0 && comma > dot) {
      // German notation: the comma is the decimal separator, dots group the thousands.
      text = text.replace(".", "").replace(',', '.');
    } else if (comma >= 0) {
      text = text.replace(",", "");
    }
    try {
      return Double.valueOf(text);
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
