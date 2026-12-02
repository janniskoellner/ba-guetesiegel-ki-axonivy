package kitamura.idp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A bank account printed on the invoice; the {@code banking_information} of a {@link Party}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class BankAccount extends Extraction {

  private static final long serialVersionUID = 1L;

  @JsonProperty("iban")
  private TextExtraction iban;

  @JsonProperty("bic")
  private TextExtraction bic;

  public TextExtraction getIban() {
    return iban;
  }

  public void setIban(TextExtraction iban) {
    this.iban = iban;
  }

  public TextExtraction getBic() {
    return bic;
  }

  public void setBic(TextExtraction bic) {
    this.bic = bic;
  }

  /** The IBAN, so the account as a whole reads like any other extracted value. */
  @Override
  public Object value() {
    return iban == null ? null : iban.getValue();
  }
}
