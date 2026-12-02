package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The amounts of one tax rate; invoices with mixed rates have one entry per rate. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TaxCalculation implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("tax_code")
  private TextExtraction taxCode;

  @JsonProperty("tax_rate")
  private NumberExtraction taxRate;

  @JsonProperty("tax_amount")
  private NumberExtraction taxAmount;

  @JsonProperty("net_amount")
  private NumberExtraction netAmount;

  @JsonProperty("gross_amount")
  private NumberExtraction grossAmount;

  public TextExtraction getTaxCode() {
    return taxCode;
  }

  public void setTaxCode(TextExtraction taxCode) {
    this.taxCode = taxCode;
  }

  /** Tax rate in percent, e.g. {@code 19.0}. */
  public NumberExtraction getTaxRate() {
    return taxRate;
  }

  public void setTaxRate(NumberExtraction taxRate) {
    this.taxRate = taxRate;
  }

  public NumberExtraction getTaxAmount() {
    return taxAmount;
  }

  public void setTaxAmount(NumberExtraction taxAmount) {
    this.taxAmount = taxAmount;
  }

  public NumberExtraction getNetAmount() {
    return netAmount;
  }

  public void setNetAmount(NumberExtraction netAmount) {
    this.netAmount = netAmount;
  }

  public NumberExtraction getGrossAmount() {
    return grossAmount;
  }

  public void setGrossAmount(NumberExtraction grossAmount) {
    this.grossAmount = grossAmount;
  }
}
