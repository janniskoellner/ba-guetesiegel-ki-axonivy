package mock_invoice_process.demo;

import java.math.BigDecimal;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import mock_invoice_process.model.CheckResult;
import mock_invoice_process.model.Creditor;
import mock_invoice_process.model.ExemptionCheck;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.Order;
import mock_invoice_process.model.TransferResult;
import mock_invoice_process.process.AutomatischePruefung;

/**
 * Gemockte Fremdsysteme des Demo-Prozesses. Im echten Rechnungseingang laufen diese
 * Schritte ueber die Connector-Projekte; hier antwortet jede Methode sofort und ohne Verbindung nach
 * aussen. Das Verhalten haengt vom Szenario der Rechnung ab ({@link Invoice#getInvoiceId()},
 * {@code DEMO-01} bis {@code DEMO-10}):
 *
 * <ul>
 * <li>BZSt/EIBE: DEMO-02 abgelaufen, DEMO-03 gueltig mit neuerem Ablaufdatum als in den Stammdaten,
 * sonst gueltig wie Stammdaten.</li>
 * <li>Stammdaten / ERP (GenImEx): DEMO-04 schlaegt beim ersten Versuch fehl, sonst erfolgreich.</li>
 * <li>Buchhaltung / ERP (FibuBelege): DEMO-06 schlaegt beim ersten Versuch fehl, sonst erfolgreich.</li>
 * </ul>
 */
public final class DemoSysteme {

  private static final String PDS_FEHLER = "DEMO-04";
  private static final String EGECKO_FEHLER = "DEMO-06";

  private DemoSysteme() {}

  /** Bestellabgleich wie im echten Ablauf, aber gegen die Bestellungen an der Demo-Rechnung. */
  public static CheckResult bestellabgleich(Invoice invoice) {
    List<Order> bestellungen = invoice == null ? null : invoice.getOrders();
    if (bestellungen == null || bestellungen.isEmpty()) {
      return AutomatischePruefung.ergebnis("Bestellung", false, Ivy.cms().co("/Process/Checks/NoOrder"));
    }
    BigDecimal offen = BigDecimal.ZERO;
    boolean offenBekannt = false;
    for (Order bestellung : bestellungen) {
      if (bestellung.getOpenAmount() != null) {
        offen = offen.add(BigDecimal.valueOf(bestellung.getOpenAmount()));
        offenBekannt = true;
      }
    }
    if (offenBekannt && invoice.getNetAmount() != null
        && BigDecimal.valueOf(invoice.getNetAmount()).compareTo(offen.add(new BigDecimal("0.01"))) > 0) {
      return AutomatischePruefung.ergebnis("Bestellung", false,
          Ivy.cms().co("/Process/Checks/OrderExceeded", List.<Object>of(AutomatischePruefung.betrag(offen))));
    }
    return AutomatischePruefung.ergebnis("Bestellung", true, null);
  }

  /** Antwort der BZSt-Abfrage (EIBE) als Pruefnachweis an die Rechnung schreiben. */
  public static void bzstPruefen(Invoice invoice) {
    if (invoice == null) {
      return;
    }
    Creditor k = invoice.getCreditor() == null ? new Creditor() : invoice.getCreditor();
    ExemptionCheck p = new ExemptionCheck();
    p.setCheckedAt(new DateTime());
    p.setQueryNumber("DEMO-" + System.currentTimeMillis() % 1000000);
    p.setErrorCode("000");
    p.setTaxNumber(k.getTaxNumber() == null ? null : "26" + k.getTaxNumber().replaceAll("[^0-9]", ""));
    p.setSecurityNumber(k.getExemptionSecurityNumber());
    p.setStateKey("HE");
    p.setHolderName(k.getName());
    p.setHolderStreet(k.getStreet());
    p.setHolderPostalCode(k.getPostalCode());
    p.setHolderCity(k.getCity());
    p.setValidFrom(k.getExemptionValidFrom());
    p.setValidUntil(k.getExemptionValidUntil());
    p.setRestricted(false);
    p.setRetryLater(false);
    String schluessel = invoice.getInvoiceId() == null ? "" : invoice.getInvoiceId();
    switch (schluessel) {
      case "DEMO-02" -> {
        p.setStatus("EXPIRED");
        p.setMessage(Ivy.cms().co("/Demo/Systems/BzstExpired"));
      }
      case "DEMO-03" -> {
        // Das BZSt kennt bereits die Folgebescheinigung: gueltig, aber anderes Datum als in den Stammdaten.
        p.setStatus("VALID");
        p.setValidFrom(DemoRechnungen.tage(-19));
        p.setValidUntil(DemoRechnungen.tage(345));
        p.setMessage(Ivy.cms().co("/Demo/Systems/BzstValid"));
      }
      default -> {
        p.setStatus("VALID");
        p.setMessage(Ivy.cms().co("/Demo/Systems/BzstValid"));
      }
    }
    invoice.setExemptionCheck(p);
  }

  /** Uebergabe des Vorgangs an Stammdaten / ERP (GenImEx). */
  public static TransferResult pdsUebergabe(Invoice invoice) {
    TransferResult ergebnis = neu("PDS");
    boolean ersterVersuch = invoice == null || invoice.getPdsTransfer() == null;
    if (invoice != null && PDS_FEHLER.equals(invoice.getInvoiceId()) && ersterVersuch) {
      ergebnis.setSuccess(false);
      ergebnis.setState("TIMEOUT");
      ergebnis.setRequestId("IMP-" + invoice.getInvoiceId() + "-1");
      ergebnis.setMessage(Ivy.cms().co("/Demo/Systems/PdsFailed"));
      ergebnis.setJournal(Ivy.cms().co("/Demo/Systems/PdsFailed"));
      return ergebnis;
    }
    String id = invoice == null ? "?" : invoice.getInvoiceId();
    ergebnis.setSuccess(true);
    ergebnis.setState("SUCCESS");
    ergebnis.setRequestId("IMP-" + id + (ersterVersuch ? "-1" : "-2"));
    ergebnis.setReference("ER-" + id);
    ergebnis.setMessage(Ivy.cms().co("/Demo/Systems/PdsOk", List.<Object>of("ER-" + id)));
    return ergebnis;
  }

  /** Uebergabe des Buchungsbelegs an Buchhaltung / ERP (FibuBelege); liefert bei Erfolg eine Belegnummer. */
  public static TransferResult egeckoUebergabe(Invoice invoice) {
    TransferResult ergebnis = neu("EGECKO");
    boolean ersterVersuch = invoice == null || invoice.getEgeckoTransfer() == null;
    if (invoice != null && EGECKO_FEHLER.equals(invoice.getInvoiceId()) && ersterVersuch) {
      ergebnis.setSuccess(false);
      ergebnis.setMessage(Ivy.cms().co("/Demo/Systems/EgeckoFailed"));
      return ergebnis;
    }
    String id = invoice == null ? "?" : invoice.getInvoiceId();
    String belegnummer = "2026" + String.format("%06d", Math.abs(id.hashCode()) % 1000000);
    ergebnis.setSuccess(true);
    ergebnis.setReference("FibuBelege_" + id + ".xml");
    ergebnis.setBookingNumber(belegnummer);
    ergebnis.setMessage(Ivy.cms().co("/Demo/Systems/EgeckoOk", List.<Object>of(belegnummer)));
    return ergebnis;
  }

  private static TransferResult neu(String system) {
    TransferResult ergebnis = new TransferResult();
    ergebnis.setSystem(system);
    ergebnis.setTransferredAt(new DateTime());
    ergebnis.setPlaceholder(false);
    ergebnis.setDuplicate(false);
    return ergebnis;
  }
}
