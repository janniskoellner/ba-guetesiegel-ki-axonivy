package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A cash discount offered when the invoice is paid before a given date - "Skonto". */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EarlyPaymentBenefit implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("early_payment_date")
  private TextExtraction earlyPaymentDate;

  @JsonProperty("discount_percentage")
  private NumberExtraction discountPercentage;

  @JsonProperty("discount_amount")
  private NumberExtraction discountAmount;

  @JsonProperty("new_amount")
  private NumberExtraction newAmount;

  /** Last day the discount is granted on, {@code yyyy-MM-dd}. */
  public TextExtraction getEarlyPaymentDate() {
    return earlyPaymentDate;
  }

  public void setEarlyPaymentDate(TextExtraction earlyPaymentDate) {
    this.earlyPaymentDate = earlyPaymentDate;
  }

  /** Discount in percent, e.g. {@code 2.0}. */
  public NumberExtraction getDiscountPercentage() {
    return discountPercentage;
  }

  public void setDiscountPercentage(NumberExtraction discountPercentage) {
    this.discountPercentage = discountPercentage;
  }

  public NumberExtraction getDiscountAmount() {
    return discountAmount;
  }

  public void setDiscountAmount(NumberExtraction discountAmount) {
    this.discountAmount = discountAmount;
  }

  /** The amount to be paid when the discount is taken. */
  public NumberExtraction getNewAmount() {
    return newAmount;
  }

  public void setNewAmount(NumberExtraction newAmount) {
    this.newAmount = newAmount;
  }
}
