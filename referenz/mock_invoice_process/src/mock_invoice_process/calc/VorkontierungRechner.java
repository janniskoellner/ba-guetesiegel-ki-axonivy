package mock_invoice_process.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import mock_invoice_process.Vorkontierung.VorkontierungData;
import mock_invoice_process.model.BookingPosition;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.InvoicePosition;
import mock_invoice_process.model.TaxPosition;

/**
 * Rechenlogik des Vorkontierungs-Dialogs (Nachbau-Paket 03, Teil B): bildet aus den
 * Kontierungspositionen ({@link Invoice#getAccountingPositions()}) die Buchungen
 * (= FibuBelege-Aufwandspositionen 110, {@link Invoice#getBookingPositions()}) und die
 * Steuerpositionen je Steuerschluessel ({@link Invoice#getTaxPositions()}), fasst markierte
 * Positionen zusammen bzw. loest sie auf und prueft Kontrollsumme und Soll = Haben
 * (Netto + Steuer = Brutto). Nach jeder Aktion wird {@link #berechne} aufgerufen.
 */
public final class VorkontierungRechner {

  private static final int GRUPPEN_FARBEN = 6;
  private static final double STANDARD_STEUERSATZ = 19.0;
  /** Maximale Abweichung zwischen Rechnungs-Steuer und berechneter Steuer (Rundung auf der Rechnung). */
  private static final BigDecimal STEUER_TOLERANZ = new BigDecimal("0.05");

  /**
   * Buchhaltung / ERP-Steuerschluessel je Steuersatz. Laut Fachkonzept ist bisher nur {@code vvoll} = 19 %
   * Vorsteuer bekannt; 7 %, 0 % und Reverse Charge (§13b) sind offen und bleiben bewusst leer.
   */
  private static final Map<Double, String> STEUERSCHLUESSEL = Map.of(19.0, "vvoll");

  private VorkontierungRechner() {}

  /**
   * Dialogstart: Gibt es noch keine Kontierungspositionen, werden sie aus den Rechnungspositionen
   * erzeugt (je Position eine eigene Buchung). Der Kontierungsvorschlag kommt aus den
   * Rechnungspositionen; fehlt der Kostentraeger, gilt die Projektnummer der Rechnung. Fuer
   * "Urspruengliche Kontierung wiederherstellen" wird dieser Ausgangsstand gesichert.
   */
  public static void vorbereiten(VorkontierungData data) {
    Invoice invoice = data.getInvoice();
    if (invoice.getAccountingPositions() == null || invoice.getAccountingPositions().isEmpty()) {
      invoice.setAccountingPositions(ausRechnung(invoice));
    }
    data.setOriginalPositions(ausRechnung(invoice));
    berechne(data);
  }

  /**
   * Leitet Buchungen, Steuerpositionen, Summen, Pruefergebnisse und die Vorbelegung des
   * Zusammenfassen-Popups aus den Kontierungspositionen ab.
   */
  public static void berechne(VorkontierungData data) {
    Invoice invoice = data.getInvoice();
    if (invoice.getAccountingPositions() == null) {
      invoice.setAccountingPositions(neueListe());
    }
    Map<Integer, BookingPosition> index = new LinkedHashMap<>();
    Map<Integer, BigDecimal> nettoJeBuchung = new LinkedHashMap<>();
    int ausgewaehlt = 0;
    InvoicePosition erste = null;
    boolean alleEinheitlich = true;

    for (InvoicePosition position : invoice.getAccountingPositions()) {
      if (position.getBookingPositionNumber() == null) {
        position.setBookingPositionNumber(position.getPositionNumber());
      }
      Integer schluessel = position.getBookingPositionNumber();
      BookingPosition buchung = index.get(schluessel);
      if (buchung == null) {
        buchung = new BookingPosition();
        buchung.setPositionNumber(schluessel);
        buchung.setInvoicePositionNumbers(new ArrayList<>());
        buchung.setCostUnit(leer(position.getCostUnit()));
        buchung.setCostCenter(leer(position.getCostCenter()));
        buchung.setLedgerAccount(leer(position.getLedgerAccount()));
        buchung.setTaxRate(position.getTaxRate());
        buchung.setTaxKey(steuerschluessel(position.getTaxRate()));
        buchung.setBookingText(invoice.getBookingText());
        buchung.setUniform(true);
        index.put(schluessel, buchung);
        nettoJeBuchung.put(schluessel, BigDecimal.ZERO);
      } else if (!gleicheKontierung(buchung, position)) {
        buchung.setUniform(false);
        alleEinheitlich = false;
      }
      buchung.getInvoicePositionNumbers().add(position.getPositionNumber());
      nettoJeBuchung.merge(schluessel, bd(position.getTotalPrice()), BigDecimal::add);
      if (Boolean.TRUE.equals(position.getSelected())) {
        ausgewaehlt++;
        if (erste == null) {
          erste = position;
        }
      }
    }

    List<BookingPosition> buchungen = new ArrayList<>();
    BigDecimal summeNetto = BigDecimal.ZERO;
    Map<Double, BigDecimal> nettoJeSteuersatz = new LinkedHashMap<>();
    for (BookingPosition buchung : index.values()) {
      BigDecimal netto = runde(nettoJeBuchung.get(buchung.getPositionNumber()));
      buchung.setNetAmount(netto.doubleValue());
      buchung.setPositionsText(text(buchung.getInvoicePositionNumbers()));
      summeNetto = summeNetto.add(netto);
      nettoJeSteuersatz.merge(wert(buchung.getTaxRate()), netto, BigDecimal::add);
      buchungen.add(buchung);
    }
    invoice.setBookingPositions(buchungen);

    markiereGruppen(invoice, index);

    BigDecimal nettoRechnung = runde(bd(invoice.getNetAmount()));
    boolean kontrollsummeOk = summeNetto.compareTo(nettoRechnung) == 0;
    BigDecimal summeSteuer = berechneSteuerpositionen(data, nettoJeSteuersatz, kontrollsummeOk);

    data.setBookingsNetTotal(summeNetto.doubleValue());
    data.setBookingsTaxTotal(summeSteuer.doubleValue());
    data.setControlSumOk(kontrollsummeOk);
    BigDecimal summeSoll = summeNetto.add(summeSteuer);
    data.setDebitTotal(summeSoll.doubleValue());
    data.setDebitEqualsCredit(summeSoll.compareTo(runde(bd(invoice.getGrossAmount()))) == 0);
    data.setAccountingUniform(alleEinheitlich);
    data.setSelectedCount(ausgewaehlt);
    if (erste != null) {
      data.setTargetCostUnit(erste.getCostUnit());
      data.setTargetCostCenter(erste.getCostCenter());
      data.setTargetLedgerAccount(erste.getLedgerAccount());
      data.setTargetTaxRate(erste.getTaxRate());
    }

    boolean skonto = wert(invoice.getCashDiscountPercent()) > 0.0;
    data.setCashDiscountPresent(skonto);
    boolean sollGleichHaben = Boolean.TRUE.equals(data.getDebitEqualsCredit());
    boolean schluesselBekannt = Boolean.TRUE.equals(data.getTaxKeysKnown());
    data.setChecksOk(kontrollsummeOk && sollGleichHaben && schluesselBekannt && alleEinheitlich
        && !Boolean.TRUE.equals(invoice.getMultipleBankAccounts()) && skonto);

    // Abschluss nur ohne buchungsrelevante Abweichung; fehlendes Skonto muss bestaetigt sein.
    // "Mehrere Bankverbindungen" ist ein Hinweis und sperrt nicht.
    data.setCompletionPossible(kontrollsummeOk && sollGleichHaben && schluesselBekannt && alleEinheitlich
        && (skonto || Boolean.TRUE.equals(invoice.getNoCashDiscountConfirmed())));

    // Sicherheitseinbehalt: Betrag aus der fachlichen Pruefung (Basis Netto nach Kuerzung, 03 Teil D
    // Nr. 1); ohne fachliche Pruefung (direkte Freigabe) aus dem Nettowarenwert der Rechnung.
    if (invoice.getSecurityRetentionAmount() == null) {
      invoice.setSecurityRetentionAmount(runde(nettoRechnung
          .multiply(bd(invoice.getSecurityRetentionPercent()))
          .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)).doubleValue());
    }
    invoice.setPaymentAmount(runde(bd(invoice.getGrossAmount())
        .subtract(bd(invoice.getReductionTotal()))
        .subtract(bd(invoice.getSecurityRetentionAmount()))
        // Sonstiger Einbehalt (z. B. Maengel) getrennt vom Sicherheitseinbehalt (JourFixe 27.11.2026)
        .subtract(bd(invoice.getOtherRetentionAmount()))).doubleValue());
  }

  /**
   * Eine Steuerposition je Steuersatz/-schluessel (Fachkonzept: Steuer je Schluessel, nicht je Position
   * runden). Gibt es nur einen Steuersatz und passen die Buchungen zum Nettowarenwert, wird der
   * Steuerbetrag der Rechnung uebernommen; sonst wird die Steuer einmal je Schluessel berechnet.
   */
  private static BigDecimal berechneSteuerpositionen(VorkontierungData data,
      Map<Double, BigDecimal> nettoJeSteuersatz, boolean kontrollsummeOk) {
    Invoice invoice = data.getInvoice();
    List<TaxPosition> steuerpositionen = new ArrayList<>();
    boolean einSteuersatz = nettoJeSteuersatz.size() == 1 && kontrollsummeOk && invoice.getTaxAmount() != null;
    boolean alleBekannt = true;
    BigDecimal summe = BigDecimal.ZERO;
    for (Map.Entry<Double, BigDecimal> eintrag : nettoJeSteuersatz.entrySet()) {
      BigDecimal berechnet = runde(eintrag.getValue().multiply(BigDecimal.valueOf(eintrag.getKey()))
          .divide(BigDecimal.valueOf(100)));
      // Rechnungs-Steuer nur uebernehmen, wenn sie zum gewaehlten Steuersatz passt (Cent-Toleranz)
      boolean vonRechnung = einSteuersatz
          && runde(bd(invoice.getTaxAmount())).subtract(berechnet).abs().compareTo(STEUER_TOLERANZ) <= 0;
      BigDecimal steuer = vonRechnung ? runde(bd(invoice.getTaxAmount())) : berechnet;
      TaxPosition position = new TaxPosition();
      position.setTaxRate(eintrag.getKey());
      position.setTaxKey(steuerschluessel(eintrag.getKey()));
      position.setNetAmount(eintrag.getValue().doubleValue());
      position.setTaxAmount(steuer.doubleValue());
      position.setFromInvoice(vonRechnung);
      steuerpositionen.add(position);
      alleBekannt &= position.getTaxKey() != null;
      summe = summe.add(steuer);
    }
    invoice.setTaxPositions(steuerpositionen);
    data.setTaxKeysKnown(alleBekannt);
    return summe;
  }

  /** Buchhaltung / ERP-Steuerschluessel zum Steuersatz oder {@code null}, wenn (noch) nicht bekannt. */
  private static String steuerschluessel(Double steuersatz) {
    return STEUERSCHLUESSEL.get(wert(steuersatz));
  }

  /** Fasst alle markierten Positionen zu der Buchung der ersten markierten Position zusammen. */
  public static void zusammenfassen(VorkontierungData data) {
    Integer ziel = null;
    for (InvoicePosition position : positionen(data)) {
      if (Boolean.TRUE.equals(position.getSelected())) {
        if (ziel == null) {
          ziel = position.getBookingPositionNumber();
        }
        position.setBookingPositionNumber(ziel);
        position.setCostUnit(data.getTargetCostUnit());
        position.setCostCenter(data.getTargetCostCenter());
        position.setLedgerAccount(data.getTargetLedgerAccount());
        position.setTaxRate(data.getTargetTaxRate());
        position.setSelected(false);
      }
    }
  }

  /** Gibt jeder markierten Position wieder eine eigene Buchung. */
  public static void aufloesen(VorkontierungData data) {
    for (InvoicePosition position : positionen(data)) {
      if (Boolean.TRUE.equals(position.getSelected())) {
        position.setBookingPositionNumber(position.getPositionNumber());
        position.setSelected(false);
      }
    }
  }

  /**
   * Fuegt eine manuelle Zeile mit der naechsten freien Positionsnummer an. Die Kontierung wird
   * von der ersten vorhandenen Zeile uebernommen, sonst Kostentraeger = Projektnummer und 19 %.
   */
  public static void hinzufuegen(VorkontierungData data) {
    List<InvoicePosition> positionen = positionen(data);
    int maxNummer = 0;
    InvoicePosition vorlage = null;
    for (InvoicePosition position : positionen) {
      maxNummer = Math.max(maxNummer, position.getPositionNumber() == null ? 0 : position.getPositionNumber());
      if (vorlage == null) {
        vorlage = position;
      }
    }
    int nummer = maxNummer + 1;
    InvoicePosition neu = new InvoicePosition();
    neu.setSelected(false);
    neu.setManual(true);
    neu.setPositionNumber(nummer);
    neu.setDescription("");
    neu.setQuantity(1.0);
    neu.setUnit("Stk");
    neu.setTotalPrice(0.0);
    neu.setCostUnit(vorlage != null ? vorlage.getCostUnit() : projektNummer(data.getInvoice()));
    neu.setCostCenter(vorlage != null ? vorlage.getCostCenter() : null);
    neu.setLedgerAccount(vorlage != null ? vorlage.getLedgerAccount() : null);
    neu.setTaxRate(vorlage != null ? vorlage.getTaxRate() : STANDARD_STEUERSATZ);
    neu.setBookingPositionNumber(nummer);
    positionen.add(neu);
  }

  /** Entfernt die Zeile mit der angegebenen Positionsnummer. */
  public static void entfernen(VorkontierungData data, Integer positionsNummer) {
    if (positionsNummer != null) {
      positionen(data).removeIf(position -> positionsNummer.equals(position.getPositionNumber()));
    }
  }

  /**
   * Stellt die Positionen so wieder her, wie sie aus der Rechnung kamen (macht "Alle entfernen",
   * Entfernen/Hinzufuegen, Zusammenfassen und Kontierungsaenderungen rueckgaengig).
   */
  public static void zuruecksetzen(VorkontierungData data) {
    data.getInvoice().setAccountingPositions(kopie(data.getOriginalPositions()));
  }

  /**
   * Markiert alle Zeilen, damit "Alle zusammenfassen" sie im Popup zu einer Buchung zusammenfasst
   * (JourFixe 04.12.2026: Select All). {@link #berechne} belegt das Popup danach mit der Kontierung
   * der ersten Zeile vor.
   */
  public static void alleMarkieren(VorkontierungData data) {
    for (InvoicePosition position : positionen(data)) {
      position.setSelected(true);
    }
  }

  /** Entfernt alle Zeilen. */
  public static void alleEntfernen(VorkontierungData data) {
    positionen(data).clear();
  }

  private static List<InvoicePosition> positionen(VorkontierungData data) {
    Invoice invoice = data.getInvoice();
    if (invoice.getAccountingPositions() == null) {
      invoice.setAccountingPositions(neueListe());
    }
    return invoice.getAccountingPositions();
  }

  /** Kontierungspositionen aus den Rechnungspositionen: je Position eine eigene Buchung. */
  private static List<InvoicePosition> ausRechnung(Invoice invoice) {
    List<InvoicePosition> ziel = kopie(invoice.getPositions());
    String projekt = projektNummer(invoice);
    for (InvoicePosition position : ziel) {
      position.setBookingPositionNumber(position.getPositionNumber());
      if (leer(position.getCostUnit()) == null) {
        position.setCostUnit(projekt);
      }
    }
    return ziel;
  }

  /** Tiefe Kopie der kontierungsrelevanten Felder, damit spaetere Aenderungen die Quelle nicht beruehren. */
  private static List<InvoicePosition> kopie(List<InvoicePosition> quelle) {
    List<InvoicePosition> ziel = neueListe();
    if (quelle == null) {
      return ziel;
    }
    for (InvoicePosition q : quelle) {
      InvoicePosition k = new InvoicePosition();
      k.setSelected(false);
      k.setManual(q.getManual());
      k.setPositionNumber(q.getPositionNumber());
      k.setArticleNumber(q.getArticleNumber());
      k.setDescription(q.getDescription());
      k.setQuantity(q.getQuantity());
      k.setUnit(q.getUnit());
      k.setUnitPrice(q.getUnitPrice());
      k.setTotalPrice(q.getTotalPrice());
      k.setCostUnit(q.getCostUnit());
      k.setCostCenter(q.getCostCenter());
      k.setLedgerAccount(q.getLedgerAccount());
      k.setTaxRate(q.getTaxRate());
      k.setBookingPositionNumber(q.getBookingPositionNumber());
      ziel.add(k);
    }
    return ziel;
  }

  private static List<InvoicePosition> neueListe() {
    return ch.ivyteam.ivy.scripting.objects.List.create(InvoicePosition.class);
  }

  /** Projektnummer der Rechnung; sonst der Teil vor " - " im Projekttext, z. B. "3969 - Nordring 40" -> "3969". */
  private static String projektNummer(Invoice invoice) {
    if (leer(invoice.getProjectNumber()) != null) {
      return invoice.getProjectNumber();
    }
    String projekt = invoice.getProject();
    if (projekt == null || projekt.isBlank()) {
      return null;
    }
    int trenner = projekt.indexOf(" - ");
    return (trenner > 0 ? projekt.substring(0, trenner) : projekt).trim();
  }

  /**
   * Vergibt zusammengefassten Buchungen (mehr als eine Position) reihum eine von
   * {@value #GRUPPEN_FARBEN} Farbklassen; Positionen und Buchung erhalten dieselbe Klasse.
   */
  private static void markiereGruppen(Invoice invoice, Map<Integer, BookingPosition> index) {
    Map<Integer, String> klassen = new LinkedHashMap<>();
    int gruppe = 0;
    for (BookingPosition buchung : index.values()) {
      String klasse = "";
      if (buchung.getInvoicePositionNumbers().size() > 1) {
        klasse = "app-booking-group-" + (gruppe % GRUPPEN_FARBEN + 1);
        gruppe++;
      }
      buchung.setGroupStyle(klasse);
      klassen.put(buchung.getPositionNumber(), klasse);
    }
    for (InvoicePosition position : invoice.getAccountingPositions()) {
      position.setGroupStyle(klassen.getOrDefault(position.getBookingPositionNumber(), ""));
    }
  }

  private static boolean gleicheKontierung(BookingPosition buchung, InvoicePosition position) {
    return Objects.equals(buchung.getCostUnit(), leer(position.getCostUnit()))
        && Objects.equals(buchung.getCostCenter(), leer(position.getCostCenter()))
        && Objects.equals(buchung.getLedgerAccount(), leer(position.getLedgerAccount()))
        && wert(buchung.getTaxRate()) == wert(position.getTaxRate());
  }

  private static String text(List<Integer> nummern) {
    StringBuilder text = new StringBuilder();
    for (Integer nummer : nummern) {
      if (text.length() > 0) {
        text.append(", ");
      }
      text.append(nummer);
    }
    return text.toString();
  }

  /** Leere Auswahl ("") und null gelten als gleich: beides wird zu null. */
  private static String leer(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  private static double wert(Double value) {
    return value == null ? 0.0 : value;
  }

  private static BigDecimal bd(Double value) {
    return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
  }

  private static BigDecimal runde(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }
}
