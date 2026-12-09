package mock_invoice_process.dialog;

import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import mock_invoice_process.model.Attachment;
import mock_invoice_process.model.BankAccount;
import mock_invoice_process.model.BookingPosition;
import mock_invoice_process.model.CheckResult;
import mock_invoice_process.model.Creditor;
import mock_invoice_process.model.Document;
import mock_invoice_process.model.EarlierInvoice;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.InvoicePosition;
import mock_invoice_process.model.MasterData;
import mock_invoice_process.model.Order;
import mock_invoice_process.model.SelectOption;
import mock_invoice_process.model.StepHistory;
import mock_invoice_process.model.TaxPosition;
import mock_invoice_process.ui.DocumentView;

/**
 * Gemeinsame Helfer der fuenf Rechnungsdialoge: Rechnung beim Dialogstart vollstaendig anlegen
 * (die Dialoge binden verschachtelte Felder direkt, z. B. {@code data.invoice.creditor.name}),
 * Dokumentvorschau vorbelegen, Pruefergebnisse auswerten und den Verlauf je Schritt schreiben.
 */
public final class InvoiceDialogs {

  /** Bauabzugsteuer nach § 48 EStG: Standardkuerzung bei fehlender Freistellungsbescheinigung. */
  private static final double BAUABZUGSTEUER_PROZENT = 15.0;

  private InvoiceDialogs() {}

  /** Bauabzugsteuer in Prozent (Methode statt Konstante, damit IvyScript sie aufrufen kann). */
  public static Double bauabzugsteuerProzent() {
    return BAUABZUGSTEUER_PROZENT;
  }

  /** Legt fehlende verschachtelte Objekte und Listen an; gibt die Rechnung zurueck. */
  public static Invoice vorbereiten(Invoice invoice) {
    Invoice rechnung = invoice != null ? invoice : new Invoice();
    if (rechnung.getCreditor() == null) {
      rechnung.setCreditor(new Creditor());
    }
    if (rechnung.getCreditor().getBankAccounts() == null) {
      rechnung.getCreditor().setBankAccounts(liste(BankAccount.class));
    }
    if (rechnung.getDocument() == null) {
      rechnung.setDocument(new Document());
    }
    if (rechnung.getDocument().getAttachments() == null) {
      rechnung.getDocument().setAttachments(liste(Attachment.class));
    }
    if (rechnung.getPositions() == null) {
      rechnung.setPositions(liste(InvoicePosition.class));
    }
    if (rechnung.getAccountingPositions() == null) {
      rechnung.setAccountingPositions(liste(InvoicePosition.class));
    }
    if (rechnung.getBookingPositions() == null) {
      rechnung.setBookingPositions(liste(BookingPosition.class));
    }
    if (rechnung.getTaxPositions() == null) {
      rechnung.setTaxPositions(liste(TaxPosition.class));
    }
    if (rechnung.getChecks() == null) {
      rechnung.setChecks(liste(CheckResult.class));
    }
    if (rechnung.getEarlierInvoices() == null) {
      rechnung.setEarlierInvoices(liste(EarlierInvoice.class));
    }
    if (rechnung.getOrders() == null) {
      rechnung.setOrders(liste(Order.class));
    }
    if (rechnung.getHistory() == null) {
      rechnung.setHistory(liste(StepHistory.class));
    }
    return rechnung;
  }

  /** Legt fehlende Listen der Stammdaten an; gibt die Stammdaten zurueck. */
  public static MasterData vorbereiten(MasterData masterData) {
    MasterData stamm = masterData != null ? masterData : new MasterData();
    if (stamm.getProjects() == null) {
      stamm.setProjects(liste(SelectOption.class));
    }
    if (stamm.getSiteManagers() == null) {
      stamm.setSiteManagers(liste(SelectOption.class));
    }
    if (stamm.getCostUnits() == null) {
      stamm.setCostUnits(liste(SelectOption.class));
    }
    if (stamm.getCostCenters() == null) {
      stamm.setCostCenters(liste(SelectOption.class));
    }
    if (stamm.getLedgerAccounts() == null) {
      stamm.setLedgerAccounts(liste(SelectOption.class));
    }
    return stamm;
  }

  /** Dokumentvorschau: zuerst die Rechnung selbst. */
  public static DocumentView dokumentAnsicht(Invoice invoice) {
    DocumentView ansicht = new DocumentView();
    if (invoice != null && invoice.getDocument() != null) {
      ansicht.setCurrentUrl(invoice.getDocument().getUrl());
      ansicht.setCurrentFileName(invoice.getDocument().getFileName());
    }
    return ansicht;
  }

  /** Alle automatischen Pruefpunkte ohne Abweichung (ohne Pruefpunkte: bestanden). */
  public static boolean pruefungBestanden(Invoice invoice) {
    if (invoice == null || invoice.getChecks() == null) {
      return true;
    }
    for (CheckResult check : invoice.getChecks()) {
      if (!Boolean.TRUE.equals(check.getOk())) {
        return false;
      }
    }
    return true;
  }

  /** Freistellungsbescheinigung liegt vor: gueltig bis heute oder spaeter. */
  public static boolean freistellungLiegtVor(Invoice invoice) {
    Date gueltigBis = invoice != null && invoice.getCreditor() != null
        ? invoice.getCreditor().getExemptionValidUntil()
        : null;
    return gueltigBis != null && gueltigBis.compareTo(new Date()) >= 0;
  }

  /** Ablaufdatum einer abgelaufenen Freistellung, sonst {@code null}. */
  public static Date freistellungAbgelaufenSeit(Invoice invoice) {
    if (freistellungLiegtVor(invoice) || invoice == null || invoice.getCreditor() == null) {
      return null;
    }
    return invoice.getCreditor().getExemptionValidUntil();
  }

  /** Bauleiter des gewaehlten Projekts (Stammdaten, Projekt in {@code parentValue}). */
  public static List<SelectOption> bauleiterDesProjekts(MasterData masterData, String projektNummer) {
    List<SelectOption> bauleiter = liste(SelectOption.class);
    if (masterData == null || masterData.getSiteManagers() == null) {
      return bauleiter;
    }
    for (SelectOption option : masterData.getSiteManagers()) {
      if (projektNummer != null && projektNummer.equals(option.getParentValue())) {
        bauleiter.add(option);
      }
    }
    return bauleiter;
  }

  /** Schreibt die Entscheidung des Schritts mit Benutzer und Zeitpunkt in den Verlauf der Rechnung. */
  public static void protokollieren(Invoice invoice, String schritt, String entscheidung, String begruendung) {
    protokollieren(invoice, schritt, entscheidung, begruendung, null);
  }

  /**
   * Wie {@link #protokollieren(Invoice, String, String, String)}, zusaetzlich mit dem Ablehnungsgrund
   * (Code, Text im CMS {@code /Labels/RejectionReason/<CODE>}; JourFixe 04.12.2026).
   */
  public static void protokollieren(Invoice invoice, String schritt, String entscheidung, String begruendung,
      String ablehnungsgrund) {
    if (invoice == null) {
      return;
    }
    if (invoice.getHistory() == null) {
      invoice.setHistory(liste(StepHistory.class));
    }
    StepHistory eintrag = new StepHistory();
    eintrag.setStep(schritt);
    eintrag.setDecision(entscheidung);
    eintrag.setReason(ablehnungsgrund);
    eintrag.setComment(begruendung);
    eintrag.setUser(Ivy.session().getSessionUserName());
    eintrag.setFinishedAt(new DateTime());
    invoice.getHistory().add(eintrag);
  }

  private static <T> List<T> liste(Class<T> typ) {
    return ch.ivyteam.ivy.scripting.objects.List.create(typ);
  }
}
