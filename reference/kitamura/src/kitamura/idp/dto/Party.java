package kitamura.idp.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A party on the invoice, either the {@code vendor} that issued it or the {@code customer} it is
 * addressed to. The two differ in a few fields only - {@link #getCustomerNumber()} is filled for
 * the customer, {@link #getRegisterId()} and the contact fields for the vendor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Party implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("name")
  private TextExtraction name;

  @JsonProperty("address")
  private TextExtraction address;

  @JsonProperty("address_struct")
  private AddressExtraction addressStruct;

  @JsonProperty("vat_id")
  private TextExtraction vatId;

  @JsonProperty("tax_number")
  private TextExtraction taxNumber;

  @JsonProperty("eori_number")
  private TextExtraction eoriNumber;

  @JsonProperty("register_id")
  private TextExtraction registerId;

  @JsonProperty("customer_number")
  private TextExtraction customerNumber;

  @JsonProperty("banking_information")
  private List<BankAccount> bankingInformation;

  @JsonProperty("phone")
  private TextExtraction phone;

  @JsonProperty("fax")
  private TextExtraction fax;

  @JsonProperty("url")
  private TextExtraction url;

  @JsonProperty("e_mail")
  private TextExtraction email;

  public TextExtraction getName() {
    return name;
  }

  public void setName(TextExtraction name) {
    this.name = name;
  }

  /** The address as one block of text, line breaks included. */
  public TextExtraction getAddress() {
    return address;
  }

  public void setAddress(TextExtraction address) {
    this.address = address;
  }

  /** The same address split into street, city, zip and country. */
  public AddressExtraction getAddressStruct() {
    return addressStruct;
  }

  public void setAddressStruct(AddressExtraction addressStruct) {
    this.addressStruct = addressStruct;
  }

  /** VAT identification number, e.g. {@code DE123456789}. */
  public TextExtraction getVatId() {
    return vatId;
  }

  public void setVatId(TextExtraction vatId) {
    this.vatId = vatId;
  }

  public TextExtraction getTaxNumber() {
    return taxNumber;
  }

  public void setTaxNumber(TextExtraction taxNumber) {
    this.taxNumber = taxNumber;
  }

  public TextExtraction getEoriNumber() {
    return eoriNumber;
  }

  public void setEoriNumber(TextExtraction eoriNumber) {
    this.eoriNumber = eoriNumber;
  }

  /** Commercial register number of the vendor. */
  public TextExtraction getRegisterId() {
    return registerId;
  }

  public void setRegisterId(TextExtraction registerId) {
    this.registerId = registerId;
  }

  /** The number the vendor keeps this customer under. */
  public TextExtraction getCustomerNumber() {
    return customerNumber;
  }

  public void setCustomerNumber(TextExtraction customerNumber) {
    this.customerNumber = customerNumber;
  }

  /** The bank accounts printed on the invoice. */
  public List<BankAccount> getBankingInformation() {
    return bankingInformation;
  }

  public void setBankingInformation(List<BankAccount> bankingInformation) {
    this.bankingInformation = bankingInformation;
  }

  public TextExtraction getPhone() {
    return phone;
  }

  public void setPhone(TextExtraction phone) {
    this.phone = phone;
  }

  public TextExtraction getFax() {
    return fax;
  }

  public void setFax(TextExtraction fax) {
    this.fax = fax;
  }

  public TextExtraction getUrl() {
    return url;
  }

  public void setUrl(TextExtraction url) {
    this.url = url;
  }

  /** The JSON field is named {@code e_mail}. */
  public TextExtraction getEmail() {
    return email;
  }

  public void setEmail(TextExtraction email) {
    this.email = email;
  }
}
