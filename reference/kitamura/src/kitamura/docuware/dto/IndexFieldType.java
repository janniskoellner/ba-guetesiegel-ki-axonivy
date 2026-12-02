package kitamura.docuware.dto;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * The {@code ItemElementName} DocuWare expects for an index field. It tells the platform how to
 * interpret the {@code Item} value and must match the field type in the file cabinet.
 */
public enum IndexFieldType {

  STRING("String"),
  INT("Int"),
  DECIMAL("Decimal"),
  DATE("Date"),
  DATE_TIME("DateTime"),
  MEMO("Memo"),
  KEYWORDS("Keywords");

  private final String wireName;

  IndexFieldType(String wireName) {
    this.wireName = wireName;
  }

  @JsonValue
  public String getWireName() {
    return wireName;
  }
}
