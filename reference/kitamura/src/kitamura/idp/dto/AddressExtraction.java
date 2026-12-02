package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A postal address split into its parts. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AddressExtraction implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("address_line_1")
  private TextExtraction addressLine1;

  @JsonProperty("address_line_2")
  private TextExtraction addressLine2;

  @JsonProperty("city")
  private TextExtraction city;

  @JsonProperty("zip")
  private TextExtraction zip;

  @JsonProperty("country")
  private TextExtraction country;

  /** Street and house number. */
  public TextExtraction getAddressLine1() {
    return addressLine1;
  }

  public void setAddressLine1(TextExtraction addressLine1) {
    this.addressLine1 = addressLine1;
  }

  /** Building, floor or c/o line. */
  public TextExtraction getAddressLine2() {
    return addressLine2;
  }

  public void setAddressLine2(TextExtraction addressLine2) {
    this.addressLine2 = addressLine2;
  }

  public TextExtraction getCity() {
    return city;
  }

  public void setCity(TextExtraction city) {
    this.city = city;
  }

  public TextExtraction getZip() {
    return zip;
  }

  public void setZip(TextExtraction zip) {
    this.zip = zip;
  }

  /** ISO 3166 country code, e.g. {@code DE}. */
  public TextExtraction getCountry() {
    return country;
  }

  public void setCountry(TextExtraction country) {
    this.country = country;
  }
}
