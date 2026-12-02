package kitamura.idp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A payment method found on the invoice. {@link #getValue()} is one of {@code money_transfer},
 * {@code bank_collection}, {@code cash}, {@code card}, {@code debit}, {@code amazon},
 * {@code paypal}, {@code credit_card}, {@code prepayment} or {@code other}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentMethodExtraction extends TextExtraction {

  private static final long serialVersionUID = 1L;

  @JsonProperty("raw_value")
  private String rawValue;

  @JsonProperty("category")
  private String category;

  /** The wording as it stands on the document, e.g. {@code Zahlbar per Überweisung}. */
  public String getRawValue() {
    return rawValue;
  }

  public void setRawValue(String rawValue) {
    this.rawValue = rawValue;
  }

  /** The coarse category of the method; same value range as {@link #getValue()}. */
  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }
}
