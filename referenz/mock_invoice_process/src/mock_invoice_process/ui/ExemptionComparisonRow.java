package mock_invoice_process.ui;

import java.io.Serializable;

/**
 * Eine Zeile der Gegenüberstellung Stammdaten / ERP ↔ BZSt (EIBE) im Dialog Prüfung Freistellung.
 * {@code key} wählt die Beschriftung im CMS ({@code /Dialogs/mock_invoice_process/PruefungFreistellung/Compare<key>}),
 * {@code state} die Pill ({@code OK}, {@code DEVIATION}, {@code NOT_CHECKED}; Text im CMS
 * {@code /Labels/ComparisonState/<state>}).
 */
public class ExemptionComparisonRow implements Serializable {

  private static final long serialVersionUID = 1L;

  public static final String OK = "OK";
  public static final String DEVIATION = "DEVIATION";
  public static final String NOT_CHECKED = "NOT_CHECKED";

  private final String key;
  private final String masterValue;
  private final String eibeValue;
  private final String state;

  public ExemptionComparisonRow(String key, String masterValue, String eibeValue, String state) {
    this.key = key;
    this.masterValue = masterValue;
    this.eibeValue = eibeValue;
    this.state = state;
  }

  public String getKey() {
    return key;
  }

  public String getMasterValue() {
    return masterValue;
  }

  public String getEibeValue() {
    return eibeValue;
  }

  public String getState() {
    return state;
  }

  /** Farbe der Pill nach Dialog-Standard. */
  public String getStateClass() {
    return switch (state) {
      case OK -> "app-tag-green";
      case DEVIATION -> "app-tag-red";
      default -> "";
    };
  }
}
