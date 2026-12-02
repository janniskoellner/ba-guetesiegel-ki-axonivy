package kitamura.docuware.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * One index entry of a DocuWare document, i.e. the value of one file cabinet column.
 *
 * <p>
 * Build them with the static factories so the {@code ItemElementName} and the value format always
 * agree:
 * </p>
 *
 * <pre>
 * IndexField.text("DOCUMENT_TYPE", "Incoming Invoice")
 * IndexField.decimal("GROSS_AMOUNT", invoice.getGrossAmount())
 * IndexField.date("INVOICE_DATE", LocalDate.parse(invoice.getInvoiceDate()))
 * </pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"FieldName", "ItemElementName", "Item"})
public class IndexField implements Serializable {

  private static final long serialVersionUID = 1L;

  /** DocuWare rejects the offset notation, so seconds precision without a zone is used. */
  private static final DateTimeFormatter DOCUWARE_DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  @JsonProperty("FieldName")
  private String fieldName;

  @JsonProperty("ItemElementName")
  private IndexFieldType itemElementName;

  @JsonProperty("Item")
  private Object item;

  public IndexField() {}

  public IndexField(String fieldName, IndexFieldType itemElementName, Object item) {
    this.fieldName = fieldName;
    this.itemElementName = itemElementName;
    this.item = item;
  }

  /** A text or fixed-text column. */
  public static IndexField text(String fieldName, String value) {
    return new IndexField(fieldName, IndexFieldType.STRING, value);
  }

  /** A memo column, i.e. a text column without a length limit. */
  public static IndexField memo(String fieldName, String value) {
    return new IndexField(fieldName, IndexFieldType.MEMO, value);
  }

  /** A numeric column without decimals. */
  public static IndexField integer(String fieldName, Long value) {
    return new IndexField(fieldName, IndexFieldType.INT, value);
  }

  /** A numeric column with decimals; {@code null} clears the column. */
  public static IndexField decimal(String fieldName, BigDecimal value) {
    return new IndexField(fieldName, IndexFieldType.DECIMAL, value);
  }

  /** Convenience overload for the {@code Double} fields of the Ivy data classes. */
  public static IndexField decimal(String fieldName, Double value) {
    return new IndexField(fieldName, IndexFieldType.DECIMAL,
        value == null ? null : BigDecimal.valueOf(value));
  }

  /** A date column; the time part is sent as midnight, as DocuWare expects. */
  public static IndexField date(String fieldName, LocalDate value) {
    return new IndexField(fieldName, IndexFieldType.DATE,
        value == null ? null : value.atStartOfDay().format(DOCUWARE_DATE_TIME));
  }

  /** A date/time column. */
  public static IndexField dateTime(String fieldName, LocalDateTime value) {
    return new IndexField(fieldName, IndexFieldType.DATE_TIME,
        value == null ? null : value.format(DOCUWARE_DATE_TIME));
  }

  /**
   * A keyword column. DocuWare wraps the values in an object, which this factory takes care of.
   */
  public static IndexField keywords(String fieldName, List<String> values) {
    List<String> keywords = values == null ? Collections.<String>emptyList() : values;
    return new IndexField(fieldName, IndexFieldType.KEYWORDS,
        Map.of("Keyword", keywords));
  }

  public String getFieldName() {
    return fieldName;
  }

  public void setFieldName(String fieldName) {
    this.fieldName = fieldName;
  }

  public IndexFieldType getItemElementName() {
    return itemElementName;
  }

  public void setItemElementName(IndexFieldType itemElementName) {
    this.itemElementName = itemElementName;
  }

  public Object getItem() {
    return item;
  }

  public void setItem(Object item) {
    this.item = item;
  }

  @Override
  public String toString() {
    return fieldName + "=" + item + " (" + itemElementName + ")";
  }
}
