package mock_invoice_process.demo;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import mock_invoice_process.dialog.InvoiceDialogs;
import mock_invoice_process.model.Attachment;
import mock_invoice_process.model.BankAccount;
import mock_invoice_process.model.CheckResult;
import mock_invoice_process.model.Creditor;
import mock_invoice_process.model.EarlierInvoice;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.InvoiceHeader;
import mock_invoice_process.model.InvoicePosition;
import mock_invoice_process.model.MasterData;
import mock_invoice_process.model.Order;
import mock_invoice_process.model.SelectOption;

/**
 * Demodaten des Mock-Prozesses: zehn Rechnungen nach den anonymisierten Beispielrechnungen
 * ({@code webContent/documents/*.pdf}), jede mit einem festen Szenario, dazu die Stammdaten
 * (Projekte, Bauleiter, Kontierung). Ersetzt alles, was im echten Ablauf aus DocuWare/IDP und aus
 * Stammdaten / ERP kommt. Alle Firmen, Personen, Nummern und Bankverbindungen sind erfunden.
 *
 * <p>Der Schluessel des Szenarios ({@code DEMO-01} bis {@code DEMO-10}) steht in
 * {@link Invoice#getInvoiceId()}; {@link DemoSysteme} leitet daraus das Verhalten der gemockten
 * Fremdsysteme ab. Beschreibungen der Szenarien stehen im CMS unter {@code /Demo/Scenarios}.
 */
public final class DemoRechnungen {

  public static final String DOKUMENT_ORDNER = "documents/";
  /** Eine vorhandene Datei, ueber die der Startdialog die Basis-URL des Ordners ermittelt. */
  public static final String BEISPIEL_DATEI = DOKUMENT_ORDNER + "01_Nachunternehmer_Stundenlohnrechnung_13b.pdf";

  private static final String EMPFAENGER = "Mustermann Baudekoration GmbH & Co. KG";
  private static final String SUB = "SUBUNTERNEHMER";
  private static final String MATERIAL = "MATERIAL";

  private static final List<String> SCHLUESSEL = List.of("DEMO-01", "DEMO-02", "DEMO-03", "DEMO-04", "DEMO-05",
      "DEMO-06", "DEMO-07", "DEMO-08", "DEMO-09", "DEMO-10");

  private DemoRechnungen() {}

  /** Zeilen des Startdialogs: je Rechnung Kopfdaten und Szenariotext. */
  public static List<DemoScenario> szenarien(String dokumentBasis) {
    List<DemoScenario> zeilen = ch.ivyteam.ivy.scripting.objects.List.create(DemoScenario.class);
    for (String schluessel : SCHLUESSEL) {
      Invoice rechnung = rechnung(schluessel, dokumentBasis);
      DemoScenario zeile = new DemoScenario();
      zeile.setKey(schluessel);
      zeile.setNumber(Integer.valueOf(schluessel.substring(5)));
      zeile.setCreditorName(rechnung.getCreditor().getName());
      zeile.setInvoiceNumber(rechnung.getInvoiceNumber());
      zeile.setInvoiceType(rechnung.getInvoiceType());
      zeile.setGrossAmount(rechnung.getGrossAmount());
      zeile.setTitle(Ivy.cms().co("/Demo/Scenarios/" + schluessel + "/Title"));
      zeile.setDescription(Ivy.cms().co("/Demo/Scenarios/" + schluessel + "/Description"));
      zeile.setPath(Ivy.cms().co("/Demo/Scenarios/" + schluessel + "/Path"));
      zeile.setDocumentUrl(rechnung.getDocument().getUrl());
      zeile.setSelected(false);
      zeilen.add(zeile);
    }
    return zeilen;
  }

  /** Schluessel der markierten Zeilen; {@code alle} = alle Zeilen. */
  public static List<String> auswahl(List<DemoScenario> zeilen, boolean alle) {
    List<String> schluessel = ch.ivyteam.ivy.scripting.objects.List.create(String.class);
    if (zeilen != null) {
      for (DemoScenario zeile : zeilen) {
        if (alle || Boolean.TRUE.equals(zeile.getSelected())) {
          schluessel.add(zeile.getKey());
        }
      }
    }
    return schluessel;
  }

  /** Liste ohne ihr erstes Element (Schleife des Hilfsprozesses DemoStart). */
  public static List<String> ohneErste(List<String> schluessel) {
    List<String> rest = ch.ivyteam.ivy.scripting.objects.List.create(String.class);
    if (schluessel != null && schluessel.size() > 1) {
      rest.addAll(schluessel.subList(1, schluessel.size()));
    }
    return rest;
  }

  /** Basis-URL des Dokumentordners aus der URL der Beispieldatei ({@code ivy.html.wr}). */
  public static String dokumentBasis(String urlDerBeispielDatei) {
    if (urlDerBeispielDatei == null) {
      return "";
    }
    int ende = urlDerBeispielDatei.lastIndexOf('/');
    return ende < 0 ? "" : urlDerBeispielDatei.substring(0, ende + 1);
  }

  /** Stammdaten wie aus Stammdaten / ERP: Projekte mit Bauleitern, Kostentraeger, Kostenstellen, Sachkonten. */
  public static MasterData stammdaten() {
    MasterData stamm = InvoiceDialogs.vorbereiten(new MasterData());
    String[][] projekte = {
        {"3712", "3712 — Im Wiesengrund 11, Schotten (Neubau Rettungswache)", "bauleiter1"},
        {"3811", "3811 — Ludwigstr. 40-46, Darmstadt", "bauleiter2"},
        {"3855", "3855 — Kita Am Sonnenhang, Wiesenpfad 23", "bauleiter2"},
        {"3902", "3902 — Südring 40, Groß-Gerau", "bauleiter1"},
        {"3920", "3920 — Marburger Weg 26, Frankfurt", "bauleiter1"},
        {"3930", "3930 — Lindenhof 5, Offenbach", "bauleiter1,bauleiter2"}};
    for (String[] projekt : projekte) {
      stamm.getProjects().add(option(projekt[0], projekt[1], null));
      stamm.getCostUnits().add(option(projekt[0], projekt[1], null));
      for (String bauleiter : projekt[2].split(",")) {
        stamm.getSiteManagers().add(option(bauleiter,
            "bauleiter1".equals(bauleiter) ? "Bernd Bauleiter" : "Bianca Bauleiterin", projekt[0]));
      }
    }
    stamm.getCostUnits().add(option("9000", "9000 — Verwaltung", null));
    stamm.getCostUnits().add(option("9100", "9100 — Fuhrpark", null));
    stamm.getCostUnits().add(option("9200", "9200 — Lager", null));
    stamm.getCostCenters().add(option("100", "100 — Verwaltung", null));
    stamm.getCostCenters().add(option("200", "200 — Bauhof", null));
    stamm.getCostCenters().add(option("300", "300 — Fuhrpark", null));
    stamm.getCostCenters().add(option("400", "400 — Baustellen", null));
    stamm.getLedgerAccounts().add(option("3100", "3100 — Fremdleistungen", null));
    stamm.getLedgerAccounts().add(option("3200", "3200 — Material", null));
    stamm.getLedgerAccounts().add(option("3300", "3300 — Gerätemiete", null));
    stamm.getLedgerAccounts().add(option("4500", "4500 — Fahrzeugkosten", null));
    stamm.getLedgerAccounts().add(option("4920", "4920 — Telefon und Internet", null));
    stamm.getLedgerAccounts().add(option("4980", "4980 — Sonstige Kosten", null));
    return stamm;
  }

  /** Rechnung des Szenarios, vollstaendig wie nach IDP-Auslese und Stammdaten / ERP-Abfragen. */
  public static Invoice rechnung(String schluessel, String dokumentBasis) {
    Invoice r = InvoiceDialogs.vorbereiten(new Invoice());
    r.setInvoiceId(schluessel);
    r.setClientNumber("10");
    r.setCurrency("EUR");
    r.setRecipient(EMPFAENGER);
    r.setPaymentMethod("UEBERWEISUNG");
    r.setReverseCharge(false);
    r.setMultipleBankAccounts(false);
    pruefpunkt(r, "Empfaenger", true, null);
    pruefpunkt(r, "Anschrift", true, null);

    switch (schluessel) {
      case "DEMO-01" -> {
        kopf(r, SUB, "INVOICE", "RE202611-041", datum(2026, 11, 10), "3855", "3855 - Kita Am Sonnenhang, Wiesenpfad 23");
        kreditor(r, "70101", "Nova Wohnbau GmbH", "Industriestr. 6", "64295", "Darmstadt",
            "buero@nova-wohnbau.example", "DE999000101", "007 999 00101", "Sparkasse Musterstadt",
            "DE24900501010080031106", "MUSPDEF1XXX");
        freistellung(r, tage(-165), tage(200), "40011223");
        r.setReverseCharge(true);
        r.setPaymentTerms("7 Tage netto");
        r.setDueDate(datum(2026, 11, 17));
        r.setServiceDate(datum(2026, 10, 31));
        position(r, "Ausgeführte Arbeiten – Pavillons 1 bis 4 (WDVS kleben, dübeln, armieren, filzen, Anstrich)",
            246.5, "h", 32.00, 7888.00, 0, "3100", "400");
        betraege(r, 7888.00, 0.00, 7888.00);
        bestellung(r, "B-3855-014", datum(2026, 8, 20), 8000.00, 8000.00);
        dokument(r, dokumentBasis, "01_Nachunternehmer_Stundenlohnrechnung_13b.pdf");
      }
      case "DEMO-02" -> {
        kopf(r, SUB, "FINAL", "RE26077", datum(2026, 10, 14), "3712", "3712 - Im Wiesengrund 11, 63679 Schotten");
        kreditor(r, "70102", "ARKA Ausbau GmbH", "Am Marktplatz 4", "63450", "Hanau", "info@arka-ausbau.example",
            null, "19 999 0037 3", "Volksbank Musterstadt eG", "DE17906500230010297604", "MUVBDEF1XXX");
        freistellung(r, tage(-425), tage(-60), "40022334");
        r.setReverseCharge(true);
        r.setServiceDate(datum(2026, 9, 30));
        position(r, "Spachtel- und Schleifarbeiten", 1286.40, "m²", 6.00, 7718.40, 0, "3100", "400");
        position(r, "Grundierungsarbeiten – lange Wand im Gebäude", 412.30, "m²", 2.50, 1030.75, 0, "3100", "400");
        position(r, "Tapezier- und Streicharbeiten – Malervlies", 1286.40, "m²", 6.50, 8361.60, 0, "3100", "400");
        position(r, "Anstricharbeiten", 1255.0, "m²", 2.50, 3137.50, 0, "3100", "400");
        position(r, "Zarge lackieren", 52.0, "Stk", 15.00, 780.00, 0, "3100", "400");
        position(r, "Tür lackieren", 14.0, "Stk", 15.00, 210.00, 0, "3100", "400");
        position(r, "Stundenarbeit", 36.0, "h", 36.00, 1296.00, 0, "3100", "400");
        position(r, "abzgl. 1. Abschlagszahlung vom 15.05.2026 (RE26031)", 1.0, "psch", -15800.00, -15800.00, 0,
            "3100", "400");
        betraege(r, 6734.25, 0.00, 6734.25);
        bestellung(r, "B-3712-006", datum(2026, 3, 2), 24000.00, 8200.00);
        frueher(r, "RE26031", "1. Abschlagsrechnung", datum(2026, 5, 13), 15800.00, 15800.00);
        dokument(r, dokumentBasis, "02_Nachunternehmer_Schlussrechnung_13b.pdf");
      }
      case "DEMO-03" -> {
        kopf(r, SUB, "PARTIAL", "25.09.2026/312", datum(2026, 9, 25), "3811", "3811 - Ludwigstr. 40-46, 64283 Darmstadt");
        kreditor(r, "70103", "Trockenbau Luan Berisha", "Am Rebenhang 11", "65929", "Frankfurt am Main",
            "info@trockenbau-berisha.example", null, "014 999 36883", "Musterbank AG",
            "DE71900400000681220000", "MUSBDEFFXXX");
        freistellung(r, tage(-385), tage(-20), "40033445");
        r.setIban("DE38900400000681227500");
        r.setReverseCharge(true);
        r.setPeriod("09/2026");
        position(r, "MiWo kleben, Leibungen schneiden, Eckwinkel, armieren, Putz ziehen", 1.0, "psch", 34000.00,
            34000.00, 0, "3100", "400");
        position(r, "Fensterbänke montieren", 64.0, "Stk", 10.00, 640.00, 0, "3100", "400");
        position(r, "Flur stemmen", 2.5, "h", 32.00, 80.00, 0, "3100", "400");
        position(r, "Rollladenschienen schneiden", 1.0, "psch", 1000.00, 1000.00, 0, "3100", "400");
        position(r, "Leibungen und Fensterbänke abklopfen", 1.0, "psch", 6500.00, 6500.00, 0, "3100", "400");
        position(r, "Gerüst abbauen", 38.0, "h", 32.00, 1216.00, 0, "3100", "400");
        position(r, "abzgl. 1. Abschlagsrechnung 27.08.2026/308", 1.0, "psch", -14000.00, -14000.00, 0, "3100",
            "400");
        betraege(r, 29436.00, 0.00, 29436.00);
        bestellung(r, "B-3811-021", datum(2026, 7, 6), 60000.00, 46000.00);
        frueher(r, "27.08.2026/308", "1. Abschlagsrechnung", datum(2026, 8, 27), 14000.00, 14000.00);
        dokument(r, dokumentBasis, "03_Nachunternehmer_Abschlagsrechnung_Einzelunternehmer.pdf");
      }
      case "DEMO-04" -> {
        kopf(r, SUB, "PARTIAL", "9260188", datum(2026, 10, 7), "3920", "3920 - Marburger Weg 26 Frankfurt");
        kreditor(r, "70104", "Hochmann Gerüstbau GmbH", "Otto-Hahn-Str. 21", "65205", "Wiesbaden",
            "wiesbaden@hochmann-geruestbau.example", "DE999000204", "040 999 45632", "Volksbank Musterstadt eG",
            "DE05967090000095586007", "MUVBDE61XXX");
        freistellung(r, tage(-100), tage(265), "40044556");
        r.setPaymentTerms("18 Werktage netto");
        r.setDueDate(datum(2026, 10, 29));
        r.setServiceDate(datum(2026, 8, 31));
        position(r, "Rahmengerüst W09 – Schutz- und Arbeitsgerüst LK 4 (60 %)", 939.58, "m²", 4.50, 4228.11, 19,
            "3100", "400");
        position(r, "Außenliegender Treppenturm LK 3 (60 %)", 1.0, "Stk", 600.00, 600.00, 19, "3100", "400");
        position(r, "Innengeländer (60 %)", 512.60, "m²", 0.90, 461.34, 19, "3100", "400");
        position(r, "Konsolausleger 0,32 m (60 %)", 64.20, "m", 2.28, 146.38, 19, "3100", "400");
        position(r, "Dachdeckerfangnetz (60 %)", 78.30, "m", 8.40, 657.72, 19, "3100", "400");
        position(r, "Staubschutznetze inkl. Verankerung (60 %)", 836.50, "m²", 1.08, 903.42, 19, "3100", "400");
        betraege(r, 6996.97, 1329.42, 8326.39);
        bestellung(r, "B-3920-003", datum(2026, 8, 3), 12500.00, 12500.00);
        dokument(r, dokumentBasis, "04_Nachunternehmer_Geruestbau_Abschlagsrechnung_Aufmass.pdf");
        anhang(r, "AUFMASS", "Aufmaß 2400253-1", dokumentBasis,
            "04_Nachunternehmer_Geruestbau_Abschlagsrechnung_Aufmass.pdf");
      }
      case "DEMO-05" -> {
        kopf(r, MATERIAL, "INVOICE", "6090377418", datum(2026, 11, 6), "3902", "3902 - Südring 40, Groß-Gerau");
        kreditor(r, "70105", "Ferrum Befestigungstechnik GmbH & Co. KG", "Neckarhafen 12", "74072", "Heilbronn",
            "info@ferrum-befestigung.example", "DE999000305", "76999/00072", "Musterbank Heilbronn",
            "DE11960050100002043058", "MUSBDEST600");
        skonto(r, "10 Tage 2 %, 20 Tage netto", 2.0, datum(2026, 11, 16), datum(2026, 11, 26));
        position(r, "Spanplattenschraube Senkkopf A2 5x50", 500.0, "Stk", 0.119, 59.50, 19, "3200", "400");
        position(r, "Bit-Sortiment gemischt, 17-tlg.", 1.0, "Stk", 17.40, 17.40, 19, "3200", "400");
        position(r, "Kegelsenker HSS 90° D12,4", 1.0, "Stk", 16.90, 16.90, 19, "3200", "400");
        position(r, "Kunststoffreiniger PVC 1 l", 1.0, "Stk", 15.85, 15.85, 19, "3200", "400");
        position(r, "Reinigungstuch 38x42 cm, 100 Blatt", 2.0, "Stk", 18.10, 36.20, 19, "3200", "400");
        position(r, "Lackspray RAL 9016 verkehrsweiß 400 ml", 3.0, "Stk", 7.60, 22.80, 19, "3200", "400");
        position(r, "Entsorgungspauschale", 1.0, "Stk", 0.10, 0.10, 19, "3200", "400");
        betraege(r, 168.75, 32.06, 200.81);
        bestellung(r, "3790", datum(2026, 11, 6), 500.00, 500.00);
        dokument(r, dokumentBasis, "05_Material_Befestigungstechnik_Skonto.pdf");
      }
      case "DEMO-06" -> {
        kopf(r, MATERIAL, "INVOICE", "KSR 2790114", datum(2026, 11, 9), "3902", "3902 - Südring 40, Groß-Gerau");
        kreditor(r, "70106", "Bauzentrum Kinzigtal GmbH", "Am Bahndamm 17-21", "63607", "Wächtersbach",
            "info@bauzentrum-kinzigtal.example", "DE999000406", null, "Sparkasse Musterstadt",
            "DE56907500940000003715", "MUSPDEF1GEL");
        konto(r, "Volksbank Musterstadt eG", "DE15906616390007424027", "MUVBDEF1LSR", false);
        r.setMultipleBankAccounts(true);
        skonto(r, "42 Tage 4 %, 60 Tage netto", 4.0, datum(2026, 12, 21), datum(2027, 1, 8));
        r.setServiceDate(datum(2026, 11, 5));
        position(r, "Sockel-Klebe- und Armiermörtel 25 kg (10 Sack)", 0.25, "t", 1248.00, 312.00, 19, "3200", "400");
        position(r, "Anfuhrpauschale, pro Lieferung", 1.0, "Stk", 19.00, 19.00, 19, "3200", "400");
        position(r, "Maut inkl. CO₂-Steuer, pro Lieferung", 1.0, "Stk", 29.00, 29.00, 19, "3200", "400");
        position(r, "(Kran-)Entladung, pro Hub", 1.0, "Stk", 10.00, 10.00, 19, "3200", "400");
        position(r, "Temporärer Energiekostenzuschlag", 1.0, "Stk", 16.50, 16.50, 19, "3200", "400");
        position(r, "Euro-Paletten", 1.0, "Stk", 25.00, 25.00, 19, "3200", "400");
        betraege(r, 411.50, 78.19, 489.69);
        bestellung(r, "B-3902-031", datum(2026, 10, 28), 300.00, 300.00);
        dokument(r, dokumentBasis, "06_Material_Baustoffhandel_Sammelrechnung_Skonto.pdf");
      }
      case "DEMO-07" -> {
        kopf(r, MATERIAL, "INVOICE", "4039127", datum(2026, 2, 12), null, null);
        kreditor(r, "70107", "Autohaus Rahimi GmbH", "Talweg 8", "60388", "Frankfurt am Main",
            "service@autohaus-rahimi.example", "DE999000507", null, "Volksbank Musterstadt eG",
            "DE14901900006000580358", "MUVBDEFFXXX");
        r.setPaymentTerms("Zahlbar bei Lieferung netto Kasse");
        r.setServiceDate(datum(2026, 2, 12));
        r.setPeriod("02/2026");
        position(r, "AU-Diesel (Kennzeichen F-MB 1180)", 1.0, "Stk", 50.42, 50.42, 19, "4500", "300");
        position(r, "HU-Gebühr Hauptuntersuchung – durchlaufender Posten § 10 Abs. 1 UStG", 1.0, "Stk", 115.00,
            115.00, 0, "4500", "300");
        for (InvoicePosition p : r.getPositions()) {
          p.setCostUnit("9100");
        }
        betraege(r, 165.42, 9.58, 175.00);
        pruefpunkt(r, "Anschrift", false, Ivy.cms().co("/Demo/Checks/AddressDeviation"));
        dokument(r, dokumentBasis, "07_Fahrzeuge_Werkstatt_HU_durchlaufender_Posten.pdf");
      }
      case "DEMO-08" -> {
        kopf(r, MATERIAL, "INVOICE", "3424498117", datum(2026, 10, 27), "3811", "3811 - Ludwigstr. 40-46, Darmstadt");
        kreditor(r, "70108", "Rentaro Mietservice GmbH", "Messestraße 49-51", "85609", "Aschheim",
            "fakturierung@rentaro.example", "DE999000608", null, "Musterbank AG Frankfurt",
            "DE17900210000010120277", "MUSBDEFFXXX");
        r.setPaymentTerms("14 Tage netto");
        r.setDueDate(datum(2026, 11, 10));
        r.setServiceDate(datum(2026, 10, 27));
        position(r, "Bautrockner 30 l / 24 h, 24.10.–27.10.2026", 3.0, "Tag", 18.00, 54.00, 19, "3300", "400");
        position(r, "Servicepauschale Kat. A", 1.0, "Stk", 2.10, 2.10, 19, "3300", "400");
        position(r, "Haftungsbegrenzung A (10,0 %)", 1.0, "Stk", 5.40, 5.40, 19, "3300", "400");
        position(r, "Haftungsbegrenzung B (4,2 %)", 1.0, "Stk", 2.27, 2.27, 19, "3300", "400");
        betraege(r, 63.77, 12.12, 75.89);
        bestellung(r, "B-3811-044", datum(2026, 10, 23), 100.00, 100.00);
        frueher(r, "3424471902", "Miete Heißluftpistole", datum(2026, 9, 14), 45.98, 45.98);
        frueher(r, "3424498117", "Miete Bautrockner", datum(2026, 10, 27), 75.89, 75.89);
        dokument(r, dokumentBasis, "08_Miete_Geraetemiete_Haftungsbegrenzung.pdf");
      }
      case "DEMO-09" -> {
        kopf(r, MATERIAL, "INVOICE", "122640981355", datum(2026, 10, 21), null, null);
        kreditor(r, "70109", "Telvia Deutschland GmbH", "Rheinallee 1", "40549", "Düsseldorf",
            "rechnung@telvia.example", "DE999000709", "103/9999/1789", "Musterbank AG Düsseldorf",
            "DE25930070010250800000", "MUSBDEDDXXX");
        r.setPaymentMethod("LASTSCHRIFT");
        r.setPaymentTerms("fällig am 29.10.2026");
        r.setDueDate(datum(2026, 10, 29));
        r.setPeriod("10/2026");
        position(r, "Basispreise Business Mobil (4 × L, 16 × S), 16.09.–15.10.2026", 1.0, "psch", 660.00, 660.00, 19,
            "4920", "100");
        position(r, "Verbindungspreise und Services", 1.0, "psch", 10.67, 10.67, 19, "4920", "100");
        position(r, "Aktion: 35 % Rabatt auf die Basispreise", 1.0, "psch", -231.00, -231.00, 19, "4920", "100");
        position(r, "Mahnung", 1.0, "Stk", 1.00, 1.00, 0, "4980", "100");
        for (InvoicePosition p : r.getPositions()) {
          p.setCostUnit("9000");
        }
        betraege(r, 440.67, 83.54, 524.21);
        dokument(r, dokumentBasis, "09_Buero_Mobilfunk_Sammelrechnung_Mahngebuehr.pdf");
      }
      case "DEMO-10" -> {
        kopf(r, MATERIAL, "CREDIT_NOTE", "GUK 2016553", datum(2026, 11, 4), null, "Bürgerhaus Am Stadtpark, Parkstr. 1, 63450 Hanau");
        kreditor(r, "70110", "Mainkalk Baustoffe GmbH", "Hafenstr. 120", "63739", "Aschaffenburg",
            "info@mainkalk.example", "DE999000810", null, "Volksbank Musterstadt eG", "DE20901900004500709990",
            "MUVBDEFFXXX");
        r.setRecipient("Hartwig GmbH Malerbetrieb");
        skonto(r, "21 Tage 4 %, 30 Tage netto", 4.0, datum(2026, 11, 25), datum(2026, 12, 4));
        position(r, "PE-Folienhaube für Gipskarton-Palette", 1.0, "Stk", 0.00, 0.00, 19, "3200", "400");
        position(r, "Brandschutzplatte 2000x1250x20 mm (20 Stück)", 50.0, "m²", 18.02, 901.00, 19, "3200", "400");
        position(r, "GKP-Palette leihweise", 4.0, "Stk", 31.00, 124.00, 19, "3200", "400");
        position(r, "Euro-Palette leihweise", 2.0, "Stk", 13.00, 26.00, 19, "3200", "400");
        betraege(r, 1051.00, 199.69, 1250.69);
        pruefpunkt(r, "Empfaenger", false, Ivy.cms().co("/Demo/Checks/RecipientDeviation",
            List.<Object>of("Hartwig GmbH Malerbetrieb", EMPFAENGER)));
        dokument(r, dokumentBasis, "10_Sonderfall_Warengutschrift_fremder_Empfaenger.pdf");
      }
      default -> throw new IllegalArgumentException("Unbekanntes Demo-Szenario: " + schluessel);
    }
    auslese(r);
    return r;
  }

  // ---------------------------------------------------------------- Bausteine

  private static void kopf(Invoice r, String art, String abrechnung, String nummer, Date datum, String projektNr,
      String projekt) {
    r.setInvoiceType(art);
    r.setBillingType(abrechnung);
    r.setInvoiceNumber(nummer);
    r.setInvoiceDate(datum);
    r.setDocumentDate(datum);
    r.setReceivedDate(werktagNach(datum));
    r.setPeriod(String.format("%02d/%04d", datum.getMonth(), datum.getYear()));
    r.setProjectNumber(projektNr);
    r.setProject(projekt);
    r.setBookingText(nummer);
  }

  private static void kreditor(Invoice r, String nummer, String name, String strasse, String plz, String ort,
      String mail, String ustId, String steuerNr, String bank, String iban, String bic) {
    Creditor k = r.getCreditor();
    k.setCreditorNumber(nummer);
    k.setName(name);
    k.setStreet(strasse);
    k.setPostalCode(plz);
    k.setCity(ort);
    k.setCountry("DE");
    k.setEmail(mail);
    k.setVatId(ustId);
    k.setTaxNumber(steuerNr);
    boolean sub = SUB.equals(r.getInvoiceType());
    k.setSubcontractor(sub);
    k.setSupplierGroup(sub ? "Subunternehmer" : "Lieferant");
    k.setIban(iban);
    k.setBic(bic);
    k.setBankName(bank);
    konto(r, bank, iban, bic, true);
    // Bankverbindung laut Rechnung = Hauptbank; ein Szenario ueberschreibt das bei Bedarf danach.
    r.setIban(iban);
  }

  private static void konto(Invoice r, String bank, String iban, String bic, boolean haupt) {
    BankAccount konto = new BankAccount();
    konto.setBankName(bank);
    konto.setIban(iban);
    konto.setBic(bic);
    konto.setMain(haupt);
    r.getCreditor().getBankAccounts().add(konto);
  }

  private static void freistellung(Invoice r, Date von, Date bis, String sicherheitsNr) {
    Creditor k = r.getCreditor();
    k.setExemptionValidFrom(von);
    k.setExemptionValidUntil(bis);
    k.setExemptionSecurityNumber(sicherheitsNr);
    k.setExemptionState("Hessen");
  }

  private static void skonto(Invoice r, String bedingung, double prozent, Date skontoBis, Date faellig) {
    r.setPaymentTerms(bedingung);
    r.setCashDiscountPercent(prozent);
    r.setCashDiscountDate(skontoBis);
    r.setDueDate(faellig);
  }

  private static void position(Invoice r, String text, double menge, String einheit, double einzel, double gesamt,
      double steuersatz, String sachkonto, String kostenstelle) {
    InvoicePosition p = new InvoicePosition();
    p.setPositionNumber(r.getPositions().size() + 1);
    p.setDescription(text);
    p.setQuantity(menge);
    p.setUnit(einheit);
    p.setUnitPrice(einzel);
    p.setTotalPrice(gesamt);
    p.setTaxRate(steuersatz);
    p.setCheckedQuantity(menge);
    p.setCheckedUnitPrice(einzel);
    p.setCheckedTotalPrice(gesamt);
    p.setCostUnit(r.getProjectNumber());
    p.setCostCenter(kostenstelle);
    p.setLedgerAccount(sachkonto);
    r.getPositions().add(p);
  }

  private static void betraege(Invoice r, double netto, double steuer, double brutto) {
    r.setNetAmount(netto);
    r.setTaxAmount(steuer);
    r.setGrossAmount(brutto);
  }

  private static void bestellung(Invoice r, String nummer, Date datum, double wert, double offen) {
    Order b = new Order();
    b.setOrderNumber(nummer);
    b.setOrderDate(datum);
    b.setProjectNumber(r.getProjectNumber());
    b.setNetAmount(wert);
    b.setOpenAmount(offen);
    r.getOrders().add(b);
  }

  private static void frueher(Invoice r, String nummer, String bezeichnung, Date datum, double brutto, double gezahlt) {
    EarlierInvoice f = new EarlierInvoice();
    f.setInvoiceNumber(nummer);
    f.setDescription(bezeichnung);
    f.setInvoiceDate(datum);
    f.setGrossAmount(brutto);
    f.setPaidAmount(gezahlt);
    r.getEarlierInvoices().add(f);
  }

  private static void dokument(Invoice r, String basis, String datei) {
    r.getDocument().setDocuwareId("DW-" + r.getInvoiceId());
    r.getDocument().setCabinetId("Eingangsrechnungen");
    r.getDocument().setFileName(datei);
    r.getDocument().setMimeType("application/pdf");
    r.getDocument().setUrl((basis == null ? "" : basis) + datei);
    r.getDocument().setReceivedAt(new DateTime(r.getReceivedDate().toJavaDate()));
  }

  private static void anhang(Invoice r, String typ, String titel, String basis, String datei) {
    Attachment a = new Attachment();
    a.setType(typ);
    a.setTitle(titel);
    a.setDocuwareId("DW-" + r.getInvoiceId() + "-A" + (r.getDocument().getAttachments().size() + 1));
    a.setFileName(datei);
    a.setMimeType("application/pdf");
    a.setUrl((basis == null ? "" : basis) + datei + "#page=3");
    r.getDocument().getAttachments().add(a);
  }

  /** Ersetzt den Pruefpunkt mit gleichem Code oder haengt ihn an. */
  private static void pruefpunkt(Invoice r, String code, boolean ok, String detail) {
    CheckResult ergebnis = new CheckResult();
    ergebnis.setCode(code);
    ergebnis.setOk(ok);
    ergebnis.setDetail(ok ? null : detail);
    List<CheckResult> vorhanden = new ArrayList<>(r.getChecks());
    for (int i = 0; i < vorhanden.size(); i++) {
      if (code.equals(vorhanden.get(i).getCode())) {
        r.getChecks().set(i, ergebnis);
        return;
      }
    }
    r.getChecks().add(ergebnis);
  }

  /** Kopfdaten, wie die IDP-Auslese sie geliefert hat (hier ohne Abweichung). */
  private static void auslese(Invoice r) {
    InvoiceHeader original = new InvoiceHeader();
    original.setCreditorName(r.getCreditor().getName());
    original.setInvoiceNumber(r.getInvoiceNumber());
    original.setInvoiceDate(r.getInvoiceDate());
    original.setGrossAmount(r.getGrossAmount());
    original.setRecipient(r.getRecipient());
    original.setProject(r.getProject());
    r.setIdpOriginal(original);
  }

  private static SelectOption option(String wert, String text, String uebergeordnet) {
    SelectOption option = new SelectOption();
    option.setValue(wert);
    option.setLabel(text);
    option.setParentValue(uebergeordnet);
    return option;
  }

  private static Date datum(int jahr, int monat, int tag) {
    return new Date(jahr, monat, tag);
  }

  /** Heute plus/minus Tage: Gueltigkeit der Freistellung bleibt unabhaengig vom Tag der Vorfuehrung. */
  static Date tage(int anzahl) {
    Calendar kalender = new GregorianCalendar();
    kalender.add(Calendar.DAY_OF_MONTH, anzahl);
    return new Date(kalender.get(Calendar.YEAR), kalender.get(Calendar.MONTH) + 1, kalender.get(Calendar.DAY_OF_MONTH));
  }

  private static Date werktagNach(Date datum) {
    Calendar kalender = new GregorianCalendar();
    kalender.setTime(datum.toJavaDate());
    kalender.add(Calendar.DAY_OF_MONTH, 1);
    while (kalender.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || kalender.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
      kalender.add(Calendar.DAY_OF_MONTH, 1);
    }
    return new Date(kalender.get(Calendar.YEAR), kalender.get(Calendar.MONTH) + 1, kalender.get(Calendar.DAY_OF_MONTH));
  }
}
