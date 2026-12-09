package mock_invoice_process.process;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ch.ivyteam.ivy.environment.Ivy;
import mock_invoice_process.model.BankAccount;
import mock_invoice_process.model.CheckResult;
import mock_invoice_process.model.EarlierInvoice;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.MasterData;
import mock_invoice_process.model.SelectOption;

/**
 * Automatische sachliche Pruefung (Analyse Schritt 3, Bestellabgleich Schritt 4): schreibt die
 * Pruefpunkte nach {@link Invoice#getChecks()}. Pruefpunkte, die hier nicht berechnet werden
 * koennen ({@code Empfaenger}, {@code Anschrift}), bleiben so, wie sie mit der Rechnung geliefert
 * wurden (Auslese/DocuWare).
 */
public final class AutomatischePruefung {

  private static final BigDecimal TOLERANZ = new BigDecimal("0.01");

  private AutomatischePruefung() {}

  public static void pruefen(Invoice invoice, MasterData masterData, CheckResult bestellabgleich) {
    setze(invoice, pflichtangaben(invoice));
    CheckResult iban = iban(invoice);
    if (iban != null) {
      setze(invoice, iban);
    }
    setze(invoice, dublette(invoice));
    setze(invoice, rechnerisch(invoice));
    setze(invoice, baustelle(invoice, masterData));
    if (bestellabgleich != null) {
      setze(invoice, bestellabgleich);
    }
  }

  /** Baustelle erneut pruefen, z. B. wenn nach der sachlichen Pruefung kein Bauleiter feststeht. */
  public static void baustellePruefen(Invoice invoice, MasterData masterData) {
    setze(invoice, baustelle(invoice, masterData));
  }

  public static CheckResult ergebnis(String code, boolean ok, String detail) {
    CheckResult ergebnis = new CheckResult();
    ergebnis.setCode(code);
    ergebnis.setOk(ok);
    ergebnis.setDetail(ok ? null : detail);
    return ergebnis;
  }

  /** Betrag im deutschen Format mit zwei Nachkommastellen, z. B. 1.234,50. */
  public static String betrag(BigDecimal wert) {
    NumberFormat format = NumberFormat.getNumberInstance(Locale.GERMANY);
    format.setMinimumFractionDigits(2);
    format.setMaximumFractionDigits(2);
    return format.format(wert == null ? BigDecimal.ZERO : wert);
  }

  private static CheckResult pflichtangaben(Invoice invoice) {
    List<String> fehlend = new ArrayList<>();
    if (leer(invoice.getInvoiceNumber())) {
      fehlend.add(feld("InvoiceNumber"));
    }
    if (invoice.getInvoiceDate() == null) {
      fehlend.add(feld("InvoiceDate"));
    }
    if (invoice.getCreditor() == null || leer(invoice.getCreditor().getName())) {
      fehlend.add(feld("Creditor"));
    }
    if (invoice.getNetAmount() == null) {
      fehlend.add(feld("NetAmount"));
    }
    if (invoice.getGrossAmount() == null) {
      fehlend.add(feld("GrossAmount"));
    }
    return ergebnis("Pflichtangaben", fehlend.isEmpty(),
        Ivy.cms().co("/Process/Checks/MissingFields", List.<Object>of(String.join(", ", fehlend))));
  }

  /** IBAN der Rechnung gegen die Bankverbindungen des Kreditors; ohne IBAN auf der Rechnung kein Pruefpunkt. */
  private static CheckResult iban(Invoice invoice) {
    String iban = normalisiert(invoice.getIban());
    if (iban.isEmpty()) {
      return null;
    }
    List<BankAccount> konten = invoice.getCreditor() != null ? invoice.getCreditor().getBankAccounts() : null;
    if (konten == null || konten.isEmpty()) {
      return ergebnis("Iban", false, Ivy.cms().co("/Process/Checks/NoBankAccounts"));
    }
    for (BankAccount konto : konten) {
      if (iban.equals(normalisiert(konto.getIban()))) {
        return ergebnis("Iban", true, null);
      }
    }
    return ergebnis("Iban", false, Ivy.cms().co("/Process/Checks/IbanUnknown", List.<Object>of(invoice.getIban())));
  }

  /** Gleiche Rechnungsnummer bei den frueheren Rechnungen des Kreditors (Stammdaten / ERP). */
  private static CheckResult dublette(Invoice invoice) {
    String nummer = invoice.getInvoiceNumber();
    if (!leer(nummer) && invoice.getEarlierInvoices() != null) {
      for (EarlierInvoice frueher : invoice.getEarlierInvoices()) {
        if (nummer.trim().equalsIgnoreCase(frueher.getInvoiceNumber() == null ? "" : frueher.getInvoiceNumber().trim())) {
          return ergebnis("Dublette", false, Ivy.cms().co("/Process/Checks/Duplicate", List.<Object>of(nummer)));
        }
      }
    }
    return ergebnis("Dublette", true, null);
  }

  /** Netto + Steuer = Brutto (Cent-Toleranz); ohne Steuerangabe gilt 0 % (§3 Nr. 9). */
  private static CheckResult rechnerisch(Invoice invoice) {
    if (invoice.getNetAmount() == null || invoice.getGrossAmount() == null) {
      return ergebnis("Rechnerisch", true, null);
    }
    BigDecimal netto = BigDecimal.valueOf(invoice.getNetAmount());
    BigDecimal steuer = invoice.getTaxAmount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(invoice.getTaxAmount());
    BigDecimal brutto = BigDecimal.valueOf(invoice.getGrossAmount());
    boolean ok = netto.add(steuer).subtract(brutto).abs().setScale(2, RoundingMode.HALF_UP).compareTo(TOLERANZ) <= 0;
    return ergebnis("Rechnerisch", ok,
        Ivy.cms().co("/Process/Checks/Arithmetic", List.<Object>of(betrag(netto), betrag(steuer), betrag(brutto))));
  }

  /** Projekt zugeordnet, in den Stammdaten vorhanden und Bauleiter ermittelt. */
  private static CheckResult baustelle(Invoice invoice, MasterData masterData) {
    if (leer(invoice.getProjectNumber())) {
      return ergebnis("Baustelle", false, Ivy.cms().co("/Process/Checks/NoProject"));
    }
    List<SelectOption> projekte = masterData != null ? masterData.getProjects() : null;
    if (projekte == null || projekte.isEmpty()) {
      return ergebnis("Baustelle", false, Ivy.cms().co("/Process/Checks/NoMasterData"));
    }
    boolean bekannt = false;
    for (SelectOption projekt : projekte) {
      bekannt |= invoice.getProjectNumber().equals(projekt.getValue());
    }
    if (!bekannt) {
      return ergebnis("Baustelle", false,
          Ivy.cms().co("/Process/Checks/ProjectUnknown", List.<Object>of(invoice.getProjectNumber())));
    }
    if (leer(invoice.getSiteManager())) {
      return ergebnis("Baustelle", false, Ivy.cms().co("/Process/Checks/NoSiteManager"));
    }
    return ergebnis("Baustelle", true, null);
  }

  /** Ersetzt das Ergebnis mit gleichem Code oder haengt es an. */
  private static void setze(Invoice invoice, CheckResult ergebnis) {
    if (invoice.getChecks() == null) {
      invoice.setChecks(ch.ivyteam.ivy.scripting.objects.List.create(CheckResult.class));
    }
    List<CheckResult> checks = invoice.getChecks();
    for (int i = 0; i < checks.size(); i++) {
      if (ergebnis.getCode().equals(checks.get(i).getCode())) {
        checks.set(i, ergebnis);
        return;
      }
    }
    checks.add(ergebnis);
  }

  private static String feld(String name) {
    return Ivy.cms().co("/Process/Checks/Fields/" + name);
  }

  private static String normalisiert(String iban) {
    return iban == null ? "" : iban.replace(" ", "").toUpperCase(Locale.ROOT);
  }

  private static boolean leer(String text) {
    return text == null || text.isBlank();
  }
}
