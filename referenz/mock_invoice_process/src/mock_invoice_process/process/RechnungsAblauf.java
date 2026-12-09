package mock_invoice_process.process;

import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.security.ISecurityContext;
import mock_invoice_process.dialog.InvoiceDialogs;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.MasterData;
import mock_invoice_process.model.SelectOption;

/**
 * Entscheidungen und Hilfen des Business-Prozesses {@code InvoiceProcessing}: wer welchen Schritt
 * bekommt, Bauleiter-Ermittlung, Neuzuweisung, Aufgaben- und Fallnamen.
 */
public final class RechnungsAblauf {

  public static final String SUBUNTERNEHMER = "SUBUNTERNEHMER";

  private RechnungsAblauf() {}

  /** Rechnung beim Prozessstart vollstaendig anlegen; ohne Schluessel die Fall-ID verwenden. */
  public static Invoice uebernehmen(Invoice invoice) {
    Invoice rechnung = InvoiceDialogs.vorbereiten(invoice);
    if (rechnung.getInvoiceId() == null || rechnung.getInvoiceId().isBlank()) {
      rechnung.setInvoiceId(String.valueOf(Ivy.wfCase().getId()));
    }
    rechnung.setStatus("SACHLICHE_PRUEFUNG");
    return rechnung;
  }

  /** Subunternehmerrechnung (Kreditor-Schluesselung im ERP, §3 Nr. 1). */
  public static boolean istSubunternehmer(Invoice invoice) {
    return invoice != null && SUBUNTERNEHMER.equals(invoice.getInvoiceType());
  }

  /**
   * Pruefung der Freistellung durch die Geschaeftsfuehrung: nur bei Subunternehmern ohne gueltige
   * Freistellungsbescheinigung und nur, solange die GF noch nicht entschieden hat.
   */
  public static boolean freistellungPruefen(Invoice invoice) {
    return istSubunternehmer(invoice)
        && !InvoiceDialogs.freistellungLiegtVor(invoice)
        && invoice.getExemptionDeductionPercent() == null;
  }

  /**
   * Bauleiter aus den Stammdaten setzen, wenn keiner zugeordnet ist und das Projekt genau einen hat.
   *
   * @return ob ein Bauleiter feststeht
   */
  public static boolean bauleiterErmitteln(Invoice invoice, MasterData masterData) {
    if (invoice == null) {
      return false;
    }
    if (leer(invoice.getSiteManager())) {
      List<SelectOption> bauleiter = InvoiceDialogs.bauleiterDesProjekts(masterData, invoice.getProjectNumber());
      if (bauleiter.size() == 1) {
        invoice.setSiteManager(bauleiter.get(0).getValue());
      }
    }
    return !leer(invoice.getSiteManager());
  }

  /** Bauleiter zugeordnet und als Ivy-Benutzer vorhanden (sonst schlaegt die Aufgabenzuweisung fehl). */
  public static boolean bauleiterBekannt(Invoice invoice) {
    return invoice != null && !leer(invoice.getSiteManager())
        && ISecurityContext.current().users().find(invoice.getSiteManager()) != null;
  }

  /** Aufgabenbeschreibung mit Fehlermeldung, z. B. nach fehlgeschlagener Uebergabe. */
  public static String hinweis(String schluessel, String meldung) {
    return Ivy.cms().co("/Process/Tasks/" + schluessel, List.<Object>of(meldung == null ? "–" : meldung));
  }

  /** Beschreibung der Vorkontierung: Fehlermeldung, wenn die Uebergabe an Buchhaltung / ERP fehlgeschlagen ist. */
  public static String exportFehler(Boolean erfolgreich, String meldung) {
    return Boolean.FALSE.equals(erfolgreich) ? hinweis("ExportEgeckoDescription", meldung) : "";
  }

  /** Neuzuweisung aus der fachlichen Pruefung: Projekt (mit Anzeigetext) und Bauleiter setzen. */
  public static void neuZuweisen(Invoice invoice, MasterData masterData, String projektNummer, String bauleiter) {
    if (invoice == null) {
      return;
    }
    if (!leer(projektNummer)) {
      invoice.setProjectNumber(projektNummer);
      if (masterData != null && masterData.getProjects() != null) {
        for (SelectOption projekt : masterData.getProjects()) {
          if (projektNummer.equals(projekt.getValue())) {
            invoice.setProject(projekt.getLabel());
          }
        }
      }
    }
    invoice.setSiteManager(leer(bauleiter) ? null : bauleiter);
    bauleiterErmitteln(invoice, masterData);
  }

  /**
   * Aufgabenname, z. B. „Fachliche Pruefung: RE-4711 – Muster GmbH“; mit Hinweis, wenn die
   * Aufgabe nach Zurueckstellen oder Ruecklauf erneut entsteht.
   */
  public static String aufgabe(String schritt, Invoice invoice, String letzteEntscheidung) {
    String name = Ivy.cms().co("/Process/Tasks/" + schritt, List.<Object>of(nummer(invoice), kreditor(invoice)));
    if ("ZURUECKGESTELLT".equals(letzteEntscheidung)) {
      return Ivy.cms().co("/Process/Tasks/Postponed", List.<Object>of(name));
    }
    if ("ZURUECK_AN_BAULEITER".equals(letzteEntscheidung)) {
      return Ivy.cms().co("/Process/Tasks/Returned", List.<Object>of(name));
    }
    return name;
  }

  /** Fallname „Rechnung RE-4711 – Muster GmbH“. */
  public static String fallname(Invoice invoice) {
    return Ivy.cms().co("/Process/CaseName", List.<Object>of(nummer(invoice), kreditor(invoice)));
  }

  private static String nummer(Invoice invoice) {
    return invoice == null || leer(invoice.getInvoiceNumber()) ? "–" : invoice.getInvoiceNumber();
  }

  private static String kreditor(Invoice invoice) {
    return invoice == null || invoice.getCreditor() == null || leer(invoice.getCreditor().getName())
        ? "–"
        : invoice.getCreditor().getName();
  }

  private static boolean leer(String text) {
    return text == null || text.isBlank();
  }
}
