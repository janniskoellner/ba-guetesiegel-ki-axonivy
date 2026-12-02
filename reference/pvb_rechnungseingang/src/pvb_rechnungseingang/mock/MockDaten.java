package pvb_rechnungseingang.mock;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.List;
import pvb_rechnungseingang.Anhang;
import pvb_rechnungseingang.DokumentAnsicht;
import pvb_rechnungseingang.FruehereRechnung;
import pvb_rechnungseingang.Pruefergebnis;
import pvb_rechnungseingang.RechnungsPosition;
import pvb_rechnungseingang.pruefung.KuerzungRechner;

/**
 * Mockdaten der Dialoge bis zur Anbindung von IDP, PDS und DocuWare: Beispielrechnung
 * Bauzentrum Rueppel, Sammelrechnung KSR 2841269 (06.11.2026, netto 415,40 EUR).
 * Zentral in Java, damit alle Dialoge dieselben Werte zeigen und Maven sie prueft.
 */
public final class MockDaten {

  private static final String RECHNUNG = "documents/sammelrechnung-ksr-2841269.pdf";

  private MockDaten() {}

  /** Rechnung und Anhaenge (Anhaenge sind Beispiel-PDFs anderer Rechnungen). */
  public static DokumentAnsicht dokumente() {
    List<Anhang> dokumente = List.create(Anhang.class);
    dokumente.add(anhang("Sammelrechnung KSR 2841269", "RECHNUNG", RECHNUNG));
    dokumente.add(anhang("Aufmaß 2606103", "AUFMASS", "documents/aufmass-2606103.pdf"));
    dokumente.add(anhang("Stundenzettel 29-2026", "STUNDENZETTEL", "documents/stundenzettel-29-2026.pdf"));
    dokumente.add(anhang("Fotos Baustelle 14.10.2026", "FOTO", "documents/fotos-baustelle-14-10-2026.pdf"));
    DokumentAnsicht ansicht = new DokumentAnsicht();
    ansicht.setDokumente(dokumente);
    ansicht.setAktuell(RECHNUNG);
    ansicht.setAktuellDateiname(dateiname(RECHNUNG));
    return ansicht;
  }

  /** Fachliche Pruefung: Positionen im Original, noch nichts gekuerzt. */
  public static Pruefergebnis pruefergebnisBauleiter() {
    Pruefergebnis pruefung = basis(KuerzungRechner.BAULEITER);
    pruefung.setPauschaleKuerzungBauleiter(0.0);
    pruefung.setPauschaleKuerzungBauleiterGrund("");
    pruefung.setSicherheitseinbehaltProzent(0.0);
    pruefung.setSonstigerEinbehalt(0.0);
    pruefung.setSonstigerEinbehaltGrund("");
    KuerzungRechner.berechne(pruefung);
    return pruefung;
  }

  /**
   * 2. fachliche Pruefung: Stand nach dem Bauleiter (Position 1 Menge gekuerzt, Position 6
   * gestrichen, 5 % Sicherheitseinbehalt); die Geschaeftsfuehrung startet mit diesen Werten.
   */
  public static Pruefergebnis pruefergebnisGeschaeftsfuehrung() {
    Pruefergebnis pruefung = basis(KuerzungRechner.GESCHAEFTSFUEHRUNG);
    for (RechnungsPosition position : pruefung.getPositionen()) {
      position.setMengeBauleiter(position.getMenge());
      position.setEinzelpreisBauleiter(position.getEinzelpreis());
      position.setKuerzungsgrundBauleiter("");
      if ("1".equals(position.getPosition())) {
        position.setMengeBauleiter(0.2);
        position.setKuerzungsgrundBauleiter("Laut Lieferschein KLS 2743784 nur 200 kg geliefert");
      }
      if ("6".equals(position.getPosition())) {
        position.setMengeBauleiter(0.0);
        position.setKuerzungsgrundBauleiter("Paletten bereits an den Lieferanten zurückgegeben");
      }
      position.setMengeGeprueft(position.getMengeBauleiter());
      position.setEinzelpreisGeprueft(position.getEinzelpreisBauleiter());
    }
    pruefung.setPauschaleKuerzungBauleiter(0.0);
    pruefung.setPauschaleKuerzungBauleiterGrund("");
    pruefung.setPauschaleKuerzungGf(0.0);
    pruefung.setPauschaleKuerzungGfGrund("");
    pruefung.setSicherheitseinbehaltProzent(5.0);
    pruefung.setSonstigerEinbehalt(0.0);
    pruefung.setSonstigerEinbehaltGrund("");
    KuerzungRechner.berechne(pruefung);
    return pruefung;
  }

  private static Pruefergebnis basis(String rolle) {
    Pruefergebnis pruefung = new Pruefergebnis();
    pruefung.setRolle(rolle);
    pruefung.setPositionen(positionen());
    pruefung.setSummeNetto(415.40);
    pruefung.setFruehereRechnungen(fruehereRechnungen());
    return pruefung;
  }

  private static List<RechnungsPosition> positionen() {
    List<RechnungsPosition> positionen = List.create(RechnungsPosition.class);
    positionen.add(position("1", "Knauf Sockel-SM Pro 25 kg (Klebe-, Armier-, Oberputz)", 0.25, "t", 1263.6, 315.9));
    positionen.add(position("2", "Anfuhrpauschale, pro Lieferung", 1.0, "Stk", 19.0, 19.0));
    positionen.add(position("3", "Maut inkl. CO2-Steuer, pro Lieferung", 1.0, "Stk", 29.0, 29.0));
    positionen.add(position("4", "(Kran-) Entladung, pro Hub (ebenerdig)", 1.0, "Stk", 10.0, 10.0));
    positionen.add(position("5", "Temporärer Energiekostenzuschlag, pro Lieferung", 1.0, "Stk", 16.5, 16.5));
    positionen.add(position("6", "Euro-Paletten (Vergütung abz. Nutzungspauschale)", 1.0, "Stk", 25.0, 25.0));
    positionen.add(position("7", "Interner Stellplatzfaktor", 1.0, "AW", 0.0, 0.0));
    return positionen;
  }

  /** Fruehere Rechnungen desselben Rechnungsstellers fuer das Projekt (Link auf ein Beispiel-PDF). */
  private static List<FruehereRechnung> fruehereRechnungen() {
    List<FruehereRechnung> rechnungen = List.create(FruehereRechnung.class);
    rechnungen.add(frueher("KSR 2790114", "Lieferung Sockelputz", new Date(2026, 10, 12), 1250.00, 1250.00));
    rechnungen.add(frueher("KSR 2815530", "Lieferung Armierungsgewebe", new Date(2026, 10, 26), 830.40, 0.0));
    return rechnungen;
  }

  private static RechnungsPosition position(String nummer, String beschreibung, double menge, String einheit,
      double einzelpreis, double gesamt) {
    RechnungsPosition position = new RechnungsPosition();
    position.setPosition(nummer);
    position.setBeschreibung(beschreibung);
    position.setMenge(menge);
    position.setEinheit(einheit);
    position.setEinzelpreis(einzelpreis);
    position.setGesamt(gesamt);
    position.setMengeGeprueft(menge);
    position.setEinzelpreisGeprueft(einzelpreis);
    position.setKuerzungsgrund("");
    position.setBetragManuell(false);
    position.setBestaetigt(false);
    return position;
  }

  private static FruehereRechnung frueher(String nummer, String bezeichnung, Date datum, double betrag,
      double gezahlt) {
    FruehereRechnung rechnung = new FruehereRechnung();
    rechnung.setRechnungsnummer(nummer);
    rechnung.setBezeichnung(bezeichnung);
    rechnung.setDatum(datum);
    rechnung.setBetrag(betrag);
    rechnung.setGezahlt(gezahlt);
    rechnung.setDatei("documents/eingangsrechnung-047-2026.pdf");
    return rechnung;
  }

  private static Anhang anhang(String titel, String typ, String datei) {
    Anhang anhang = new Anhang();
    anhang.setTitel(titel);
    anhang.setTyp(typ);
    anhang.setDatei(datei);
    anhang.setDateiname(dateiname(datei));
    return anhang;
  }

  private static String dateiname(String datei) {
    return datei.substring(datei.lastIndexOf('/') + 1);
  }
}
