package kitamura.idp.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The invoice fields natif.ai read from the document - the {@code extractions} part of a
 * {@link ProcessingResult}.
 *
 * <p>
 * Every field is an {@link Extraction} that may be {@code null} when it was not found on the
 * document, so read the values through {@link Extractions} instead of chaining getters:
 * </p>
 *
 * <pre>
 * String number = Extractions.text(invoice.getNumber());
 * Double gross = Extractions.number(invoice.getGrossAmount());
 * Date date = Extractions.date(invoice.getDate());
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InvoiceExtraction implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("schema_version")
  private Integer schemaVersion;

  @JsonProperty("document_type")
  private String documentType;

  @JsonProperty("vendor")
  private Party vendor;

  @JsonProperty("customer")
  private Party customer;

  @JsonProperty("number")
  private TextExtraction number;

  @JsonProperty("date")
  private TextExtraction date;

  @JsonProperty("due_date")
  private TextExtraction dueDate;

  @JsonProperty("service_period")
  private Period servicePeriod;

  @JsonProperty("currency")
  private TextExtraction currency;

  @JsonProperty("order_numbers")
  private List<TextExtraction> orderNumbers;

  @JsonProperty("order_confirmation_numbers")
  private List<TextExtraction> orderConfirmationNumbers;

  @JsonProperty("delivery_note_numbers")
  private List<TextExtraction> deliveryNoteNumbers;

  @JsonProperty("payment_methods")
  private List<PaymentMethodExtraction> paymentMethods;

  @JsonProperty("payment_reference")
  private TextExtraction paymentReference;

  @JsonProperty("net_amount")
  private NumberExtraction netAmount;

  @JsonProperty("tax_amount")
  private NumberExtraction taxAmount;

  @JsonProperty("gross_amount")
  private NumberExtraction grossAmount;

  @JsonProperty("additional_cost")
  private NumberExtraction additionalCost;

  @JsonProperty("discount_amount")
  private NumberExtraction discountAmount;

  @JsonProperty("due_payable_amount")
  private NumberExtraction duePayableAmount;

  @JsonProperty("number_of_line_items")
  private NumberExtraction numberOfLineItems;

  @JsonProperty("tax_calculation")
  private List<TaxCalculation> taxCalculation;

  @JsonProperty("early_payment_benefit")
  private List<EarlyPaymentBenefit> earlyPaymentBenefit;

  @JsonProperty("line_item")
  private List<LineItem> lineItems;

  @JsonProperty("barcodes")
  private List<TextExtraction> barcodes;

  @JsonProperty("key_value_pairs")
  private List<KeyValuePair> keyValuePairs;

  /** Version of the extraction schema natif.ai answered with. */
  public Integer getSchemaVersion() {
    return schemaVersion;
  }

  public void setSchemaVersion(Integer schemaVersion) {
    this.schemaVersion = schemaVersion;
  }

  /** Kind of document that was recognised, e.g. {@code invoice}. */
  public String getDocumentType() {
    return documentType;
  }

  public void setDocumentType(String documentType) {
    this.documentType = documentType;
  }

  /** The party that issued the invoice - the supplier. */
  public Party getVendor() {
    return vendor;
  }

  public void setVendor(Party vendor) {
    this.vendor = vendor;
  }

  /** The party the invoice is addressed to. */
  public Party getCustomer() {
    return customer;
  }

  public void setCustomer(Party customer) {
    this.customer = customer;
  }

  /** The invoice number given by the vendor. */
  public TextExtraction getNumber() {
    return number;
  }

  public void setNumber(TextExtraction number) {
    this.number = number;
  }

  /** Date of the invoice, {@code yyyy-MM-dd}. */
  public TextExtraction getDate() {
    return date;
  }

  public void setDate(TextExtraction date) {
    this.date = date;
  }

  /** Date the payment is due, {@code yyyy-MM-dd}. */
  public TextExtraction getDueDate() {
    return dueDate;
  }

  public void setDueDate(TextExtraction dueDate) {
    this.dueDate = dueDate;
  }

  /**
   * When the delivery or service was rendered - a single day or a range, see {@link Period}.
   */
  public Period getServicePeriod() {
    return servicePeriod;
  }

  public void setServicePeriod(Period servicePeriod) {
    this.servicePeriod = servicePeriod;
  }

  /** ISO currency code of all amounts, e.g. {@code EUR}. */
  public TextExtraction getCurrency() {
    return currency;
  }

  public void setCurrency(TextExtraction currency) {
    this.currency = currency;
  }

  /** References to the purchase orders. */
  public List<TextExtraction> getOrderNumbers() {
    return orderNumbers;
  }

  public void setOrderNumbers(List<TextExtraction> orderNumbers) {
    this.orderNumbers = orderNumbers;
  }

  public List<TextExtraction> getOrderConfirmationNumbers() {
    return orderConfirmationNumbers;
  }

  public void setOrderConfirmationNumbers(List<TextExtraction> orderConfirmationNumbers) {
    this.orderConfirmationNumbers = orderConfirmationNumbers;
  }

  public List<TextExtraction> getDeliveryNoteNumbers() {
    return deliveryNoteNumbers;
  }

  public void setDeliveryNoteNumbers(List<TextExtraction> deliveryNoteNumbers) {
    this.deliveryNoteNumbers = deliveryNoteNumbers;
  }

  /** How the invoice is meant to be paid. */
  public List<PaymentMethodExtraction> getPaymentMethods() {
    return paymentMethods;
  }

  public void setPaymentMethods(List<PaymentMethodExtraction> paymentMethods) {
    this.paymentMethods = paymentMethods;
  }

  /** The reference to put on the bank transfer. */
  public TextExtraction getPaymentReference() {
    return paymentReference;
  }

  public void setPaymentReference(TextExtraction paymentReference) {
    this.paymentReference = paymentReference;
  }

  /** Total amount without tax. */
  public NumberExtraction getNetAmount() {
    return netAmount;
  }

  public void setNetAmount(NumberExtraction netAmount) {
    this.netAmount = netAmount;
  }

  /** Total tax amount. */
  public NumberExtraction getTaxAmount() {
    return taxAmount;
  }

  public void setTaxAmount(NumberExtraction taxAmount) {
    this.taxAmount = taxAmount;
  }

  /** Total amount to be paid, tax included. */
  public NumberExtraction getGrossAmount() {
    return grossAmount;
  }

  public void setGrossAmount(NumberExtraction grossAmount) {
    this.grossAmount = grossAmount;
  }

  /** Shipping, handling and other surcharges. */
  public NumberExtraction getAdditionalCost() {
    return additionalCost;
  }

  public void setAdditionalCost(NumberExtraction additionalCost) {
    this.additionalCost = additionalCost;
  }

  public NumberExtraction getDiscountAmount() {
    return discountAmount;
  }

  public void setDiscountAmount(NumberExtraction discountAmount) {
    this.discountAmount = discountAmount;
  }

  /** The amount actually due, e.g. after a partial payment. */
  public NumberExtraction getDuePayableAmount() {
    return duePayableAmount;
  }

  public void setDuePayableAmount(NumberExtraction duePayableAmount) {
    this.duePayableAmount = duePayableAmount;
  }

  public NumberExtraction getNumberOfLineItems() {
    return numberOfLineItems;
  }

  public void setNumberOfLineItems(NumberExtraction numberOfLineItems) {
    this.numberOfLineItems = numberOfLineItems;
  }

  /** The amounts broken down per tax rate. */
  public List<TaxCalculation> getTaxCalculation() {
    return taxCalculation;
  }

  public void setTaxCalculation(List<TaxCalculation> taxCalculation) {
    this.taxCalculation = taxCalculation;
  }

  /** The cash discounts offered for an early payment. */
  public List<EarlyPaymentBenefit> getEarlyPaymentBenefit() {
    return earlyPaymentBenefit;
  }

  public void setEarlyPaymentBenefit(List<EarlyPaymentBenefit> earlyPaymentBenefit) {
    this.earlyPaymentBenefit = earlyPaymentBenefit;
  }

  /** The positions of the invoice; the JSON field is named {@code line_item}. */
  public List<LineItem> getLineItems() {
    return lineItems;
  }

  public void setLineItems(List<LineItem> lineItems) {
    this.lineItems = lineItems;
  }

  public List<TextExtraction> getBarcodes() {
    return barcodes;
  }

  public void setBarcodes(List<TextExtraction> barcodes) {
    this.barcodes = barcodes;
  }

  /** Further label / value pairs the workflow picked up. */
  public List<KeyValuePair> getKeyValuePairs() {
    return keyValuePairs;
  }

  public void setKeyValuePairs(List<KeyValuePair> keyValuePairs) {
    this.keyValuePairs = keyValuePairs;
  }
}
