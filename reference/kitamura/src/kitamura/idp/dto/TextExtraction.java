package kitamura.idp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * An extracted field whose value is text - names, numbers of any kind, dates in {@code yyyy-MM-dd},
 * ISO currency codes and ISO country codes.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TextExtraction extends Extraction {

  private static final long serialVersionUID = 1L;

  @JsonProperty("value")
  private String value;

  public String getValue() {
    return value;
  }

  public void setValue(String value) {
    this.value = value;
  }

  @Override
  public Object value() {
    return value;
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
