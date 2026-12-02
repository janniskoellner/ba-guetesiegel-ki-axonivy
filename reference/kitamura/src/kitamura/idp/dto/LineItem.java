package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** One position of the invoice. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LineItem implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("pos_id")
  private TextExtraction posId;

  @JsonProperty("article_id")
  private TextExtraction articleId;

  @JsonProperty("ean")
  private TextExtraction ean;

  @JsonProperty("description")
  private TextExtraction description;

  @JsonProperty("quantity")
  private NumberExtraction quantity;

  @JsonProperty("unit_of_measure")
  private TextExtraction unitOfMeasure;

  @JsonProperty("service_period")
  private Period servicePeriod;

  @JsonProperty("discount")
  private NumberExtraction discount;

  @JsonProperty("additional_cost")
  private NumberExtraction additionalCost;

  @JsonProperty("tax_rate")
  private NumberExtraction taxRate;

  @JsonProperty("tax_code")
  private TextExtraction taxCode;

  @JsonProperty("unit_price")
  private NumberExtraction unitPrice;

  @JsonProperty("total_price")
  private NumberExtraction totalPrice;

  @JsonProperty("order_number")
  private TextExtraction orderNumber;

  @JsonProperty("order_confirmation_number")
  private TextExtraction orderConfirmationNumber;

  @JsonProperty("delivery_note_number")
  private TextExtraction deliveryNoteNumber;

  /** Position number as printed on the invoice. */
  public TextExtraction getPosId() {
    return posId;
  }

  public void setPosId(TextExtraction posId) {
    this.posId = posId;
  }

  /** The vendor's article number. */
  public TextExtraction getArticleId() {
    return articleId;
  }

  public void setArticleId(TextExtraction articleId) {
    this.articleId = articleId;
  }

  public TextExtraction getEan() {
    return ean;
  }

  public void setEan(TextExtraction ean) {
    this.ean = ean;
  }

  public TextExtraction getDescription() {
    return description;
  }

  public void setDescription(TextExtraction description) {
    this.description = description;
  }

  public NumberExtraction getQuantity() {
    return quantity;
  }

  public void setQuantity(NumberExtraction quantity) {
    this.quantity = quantity;
  }

  /** Unit the quantity is counted in, e.g. {@code Stk}. */
  public TextExtraction getUnitOfMeasure() {
    return unitOfMeasure;
  }

  public void setUnitOfMeasure(TextExtraction unitOfMeasure) {
    this.unitOfMeasure = unitOfMeasure;
  }

  public Period getServicePeriod() {
    return servicePeriod;
  }

  public void setServicePeriod(Period servicePeriod) {
    this.servicePeriod = servicePeriod;
  }

  public NumberExtraction getDiscount() {
    return discount;
  }

  public void setDiscount(NumberExtraction discount) {
    this.discount = discount;
  }

  public NumberExtraction getAdditionalCost() {
    return additionalCost;
  }

  public void setAdditionalCost(NumberExtraction additionalCost) {
    this.additionalCost = additionalCost;
  }

  /** Tax rate in percent, e.g. {@code 19.0}. */
  public NumberExtraction getTaxRate() {
    return taxRate;
  }

  public void setTaxRate(NumberExtraction taxRate) {
    this.taxRate = taxRate;
  }

  public TextExtraction getTaxCode() {
    return taxCode;
  }

  public void setTaxCode(TextExtraction taxCode) {
    this.taxCode = taxCode;
  }

  /** Price of a single unit. */
  public NumberExtraction getUnitPrice() {
    return unitPrice;
  }

  public void setUnitPrice(NumberExtraction unitPrice) {
    this.unitPrice = unitPrice;
  }

  /** Price of the whole position. */
  public NumberExtraction getTotalPrice() {
    return totalPrice;
  }

  public void setTotalPrice(NumberExtraction totalPrice) {
    this.totalPrice = totalPrice;
  }

  public TextExtraction getOrderNumber() {
    return orderNumber;
  }

  public void setOrderNumber(TextExtraction orderNumber) {
    this.orderNumber = orderNumber;
  }

  public TextExtraction getOrderConfirmationNumber() {
    return orderConfirmationNumber;
  }

  public void setOrderConfirmationNumber(TextExtraction orderConfirmationNumber) {
    this.orderConfirmationNumber = orderConfirmationNumber;
  }

  public TextExtraction getDeliveryNoteNumber() {
    return deliveryNoteNumber;
  }

  public void setDeliveryNoteNumber(TextExtraction deliveryNoteNumber) {
    this.deliveryNoteNumber = deliveryNoteNumber;
  }
}
