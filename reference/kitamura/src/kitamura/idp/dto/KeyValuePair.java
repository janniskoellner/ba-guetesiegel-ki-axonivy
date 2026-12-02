package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A label and its value the workflow found besides the known invoice fields. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeyValuePair implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("key")
  private TextExtraction key;

  @JsonProperty("value")
  private TextExtraction value;

  public TextExtraction getKey() {
    return key;
  }

  public void setKey(TextExtraction key) {
    this.key = key;
  }

  public TextExtraction getValue() {
    return value;
  }

  public void setValue(TextExtraction value) {
    this.value = value;
  }
}
