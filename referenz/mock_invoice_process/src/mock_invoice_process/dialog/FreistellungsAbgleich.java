package mock_invoice_process.dialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.scripting.objects.Date;
import mock_invoice_process.model.Creditor;
import mock_invoice_process.model.ExemptionCheck;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.ui.ExemptionComparisonRow;

/**
 * Gegenüberstellung der Freistellungsdaten aus den Stammdaten (Stammdaten / ERP, {@link Creditor}) mit dem Ergebnis der
 * BZSt-Abfrage (EIBE, {@link ExemptionCheck}) für den Dialog Prüfung Freistellung (§3 Nr. 56).
 *
 * <p>Steuer- und Sicherheitsnummer sind bestätigt, wenn EIBE den Datensatz gefunden hat (Code 000) – EIBE sucht
 * genau nach diesen beiden Werten; die Steuernummer kommt dabei umgewandelt (15-stellig) zurück und ist deshalb
 * nicht zeichenweise vergleichbar. Name und Anschrift werden tolerant verglichen (Groß-/Kleinschreibung,
 * Umlaute, Satzzeichen, „Straße“/„Str.“), die Gültigkeitsdaten exakt. Fehlt ein Vergleichswert, bleibt die
 * Zeile „nicht geprüft“; nur bei „gültig bis“ zählt ein fehlender Wert als Abweichung (Stammdaten leer = keine
 * Freistellung, EIBE leer = unbefristet).
 */
public final class FreistellungsAbgleich {

  private static final String CMS = "/Dialogs/mock_invoice_process/PruefungFreistellung/";

  private FreistellungsAbgleich() {}

  public static List<ExemptionComparisonRow> zeilen(Invoice invoice) {
    List<ExemptionComparisonRow> zeilen = new ArrayList<>();
    Creditor k = invoice == null || invoice.getCreditor() == null ? new Creditor() : invoice.getCreditor();
    ExemptionCheck p = invoice == null || invoice.getExemptionCheck() == null ? new ExemptionCheck()
        : invoice.getExemptionCheck();
    boolean gefunden = "000".equals(p.getErrorCode());
    boolean nichtGefunden = "NOT_FOUND".equals(p.getStatus());
    String nummer = gefunden ? ExemptionComparisonRow.OK
        : nichtGefunden ? ExemptionComparisonRow.DEVIATION : ExemptionComparisonRow.NOT_CHECKED;

    zeilen.add(zeile("TaxNumber", k.getTaxNumber(), p.getTaxNumber(), nummer));
    zeilen.add(zeile("SecurityNumber", k.getExemptionSecurityNumber(), p.getSecurityNumber(), nummer));
    zeilen.add(zeile("State", k.getExemptionState(), p.getStateKey(),
        gefunden ? ExemptionComparisonRow.OK : ExemptionComparisonRow.NOT_CHECKED));
    // Fehlt ein Wert auf einer Seite, ist nichts zu vergleichen: "nicht geprüft" statt "Abweichung".
    String stammAnschrift = anschrift(k.getStreet(), k.getPostalCode(), k.getCity());
    String eibeAnschrift = anschrift(p.getHolderStreet(), p.getHolderPostalCode(), p.getHolderCity());
    zeilen.add(zeile("Holder", k.getName(), p.getHolderName(),
        gefunden && !leer(k.getName()) && !leer(p.getHolderName())
            ? vergleich(aehnlich(k.getName(), p.getHolderName())) : ExemptionComparisonRow.NOT_CHECKED));
    zeilen.add(zeile("Address", stammAnschrift, eibeAnschrift,
        gefunden && !leer(stammAnschrift) && !leer(eibeAnschrift)
            ? vergleich(gleicheAnschrift(k, p)) : ExemptionComparisonRow.NOT_CHECKED));
    zeilen.add(zeile("ValidFrom", datum(k.getExemptionValidFrom()), datum(p.getValidFrom()),
        gefunden && k.getExemptionValidFrom() != null && p.getValidFrom() != null
            ? vergleich(Objects.equals(datum(k.getExemptionValidFrom()), datum(p.getValidFrom())))
            : ExemptionComparisonRow.NOT_CHECKED));
    // Gültig bis: leer bedeutet in den Stammdaten "keine Freistellung", bei EIBE "unbefristet" – zwei leere
    // Werte stimmen deshalb nicht überein. Übereinstimmung nur bei zwei gleichen Daten.
    zeilen.add(zeile("ValidUntil", datum(k.getExemptionValidUntil()),
        gefunden && p.getValidUntil() == null ? Ivy.cms().co(CMS + "Unlimited") : datum(p.getValidUntil()),
        !gefunden ? ExemptionComparisonRow.NOT_CHECKED
            : vergleich(k.getExemptionValidUntil() != null && p.getValidUntil() != null
                && datum(k.getExemptionValidUntil()).equals(datum(p.getValidUntil())))));
    if (Boolean.TRUE.equals(p.getRestricted())) {
      zeilen.add(zeile("Restriction", null, p.getRestriction(), ExemptionComparisonRow.DEVIATION));
    }
    return zeilen;
  }

  /** Farbe der Status-Pill nach Dialog-Standard. */
  public static String statusKlasse(Invoice invoice) {
    String status = status(invoice);
    return switch (status) {
      case "VALID" -> "app-tag-green";
      case "NOT_YET_VALID", "INPUT_ERROR" -> "app-tag-yellow";
      case "EXPIRED", "NOT_FOUND", "REVOKED" -> "app-tag-red";
      case "TECHNICAL_ERROR" -> "app-tag-orange";
      default -> "";
    };
  }

  /** Stufe des Hinweises im Abgleich-Panel: {@code info}, {@code warning} oder {@code error}. */
  public static String hinweisStufe(Invoice invoice) {
    String status = status(invoice);
    return switch (status) {
      case "DISABLED" -> "info";
      case "REVOKED" -> "error";
      case "VALID" -> abweichung(invoice) ? "warning" : "info";
      default -> "warning";
    };
  }

  /** Hinweistext zum Ergebnis (CMS), bei Eingabe-, Zugangs- und technischen Fehlern mit der Meldung des Connectors. */
  public static String hinweis(Invoice invoice) {
    String status = status(invoice);
    String text = Ivy.cms().co(CMS + "CheckHint" + status);
    if ("VALID".equals(status) && abweichung(invoice)) {
      text = Ivy.cms().co(CMS + "CheckHintVALIDDeviation");
    }
    ExemptionCheck p = invoice == null ? null : invoice.getExemptionCheck();
    if (p != null && p.getMessage() != null
        && ("INPUT_ERROR".equals(status) || "CONFIG_ERROR".equals(status) || "TECHNICAL_ERROR".equals(status))) {
      text = text + " " + p.getMessage();
    }
    return text;
  }

  private static boolean abweichung(Invoice invoice) {
    return zeilen(invoice).stream().anyMatch(z -> ExemptionComparisonRow.DEVIATION.equals(z.getState()));
  }

  private static String status(Invoice invoice) {
    ExemptionCheck p = invoice == null ? null : invoice.getExemptionCheck();
    return p == null || p.getStatus() == null ? "TECHNICAL_ERROR" : p.getStatus();
  }

  private static ExemptionComparisonRow zeile(String key, String stamm, String eibe, String zustand) {
    return new ExemptionComparisonRow(key, leer(stamm) ? "—" : stamm.trim(), leer(eibe) ? "—" : eibe.trim(), zustand);
  }

  private static String vergleich(boolean gleich) {
    return gleich ? ExemptionComparisonRow.OK : ExemptionComparisonRow.DEVIATION;
  }

  private static boolean aehnlich(String a, String b) {
    String x = normal(a);
    String y = normal(b);
    if (x.isEmpty() || y.isEmpty()) {
      return false;
    }
    return x.equals(y) || x.contains(y) || y.contains(x);
  }

  private static boolean gleicheAnschrift(Creditor k, ExemptionCheck p) {
    return Objects.equals(normal(k.getPostalCode()), normal(p.getHolderPostalCode()))
        && aehnlich(strasse(k.getStreet()), strasse(p.getHolderStreet()));
  }

  private static String strasse(String text) {
    return text == null ? null : text.toLowerCase(Locale.GERMAN).replace("straße", "str").replace("strasse", "str");
  }

  private static String normal(String text) {
    if (text == null) {
      return "";
    }
    return text.toLowerCase(Locale.GERMAN).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        .replaceAll("[^a-z0-9]", "");
  }

  private static String anschrift(String strasse, String plz, String ort) {
    String ortsteil = ((plz == null ? "" : plz.trim()) + " " + (ort == null ? "" : ort.trim())).trim();
    if (leer(strasse)) {
      return ortsteil;
    }
    return ortsteil.isEmpty() ? strasse.trim() : strasse.trim() + ", " + ortsteil;
  }

  private static String datum(Date datum) {
    return datum == null ? null : String.format("%02d.%02d.%04d", datum.getDay(), datum.getMonth(), datum.getYear());
  }

  private static boolean leer(String text) {
    return text == null || text.isBlank();
  }
}
