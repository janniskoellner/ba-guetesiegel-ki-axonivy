package pvb_rechnungseingang.vorkontierung;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import Vorkontierung.Vorkontierung.Buchungszeile;
import Vorkontierung.Vorkontierung.KontierungsPosition;
import Vorkontierung.Vorkontierung.Steuerposition;
import Vorkontierung.Vorkontierung.VorkontierungData;

/**
 * Rechenlogik des Vorkontierungs-Dialogs: bildet aus den Rechnungspositionen die Buchungen
 * (= FibuBelege-Aufwandspositionen, Schluessel 110) und die Steuerpositionen je Steuerschluessel,
 * fasst markierte Positionen zusammen bzw. loest sie auf und prueft Kontrollsumme und
 * Soll = Haben (Netto + Steuer = Brutto, PVB-A-8).
 */
public final class VorkontierungRechner {

  private static final int GRUPPEN_FARBEN = 6;
  private static final String STANDARD_SACHKONTO = "3400";
  private static final String STANDARD_KOSTENSTELLE = "200";
  private static final double STANDARD_STEUERSATZ = 19.0;
  /** Maximale Abweichung zwischen Rechnungs-Steuer und berechneter Steuer (Rundung auf der Rechnung). */
  private static final BigDecimal STEUER_TOLERANZ = new BigDecimal("0.05");

  /**
   * eGecko-Steuerschluessel je Steuersatz. Laut PVB-A-8 ist bisher nur {@code vvoll} = 19 %
   * Vorsteuer bekannt; 7 %, 0 % und Reverse Charge (§13b) sind offen und bleiben bewusst leer.
   */
  private static final Map<Double, String> STEUERSCHLUESSEL = Map.of(19.0, "vvoll");

  private VorkontierungRechner() {}

  /**
   * Leitet Buchungen, Steuerpositionen, Summen, Pruefergebnisse und Auswahl-Vorbelegung aus den
   * Positionen ab. Beim ersten Aufruf (Dialogstart) wird zusaetzlich der Ursprungszustand der
   * Positionen gesichert.
   */
  public static void berechne(VorkontierungData data) {
    if (data.getUrsprungsPositionen() == null) {
      data.setUrsprungsPositionen(kopie(data.getPositionen()));
    }
    Map<String, Buchungszeile> index = new LinkedHashMap<>();
    int ausgewaehlt = 0;
    KontierungsPosition erste = null;
    boolean alleEinheitlich = true;

    for (KontierungsPosition position : data.getPositionen()) {
      Buchungszeile buchung = index.get(position.getBuchung());
      if (buchung == null) {
        buchung = new Buchungszeile();
        buchung.setBuchung(position.getBuchung());
        buchung.setPositionen(position.getPosition());
        buchung.setKostentraeger(position.getKostentraeger());
        buchung.setKostenstelle(position.getKostenstelle());
        buchung.setSachkonto(position.getSachkonto());
        buchung.setSteuersatz(position.getSteuersatz());
        buchung.setSteuerschluessel(steuerschluessel(position.getSteuersatz()));
        buchung.setNetto(0.0);
        buchung.setEinheitlich(true);
        index.put(position.getBuchung(), buchung);
      } else {
        buchung.setPositionen(buchung.getPositionen() + ", " + position.getPosition());
        if (!gleicheKontierung(buchung, position)) {
          buchung.setEinheitlich(false);
          alleEinheitlich = false;
        }
      }
      buchung.setNetto(buchung.getNetto() + wert(position.getBetrag()));
      if (Boolean.TRUE.equals(position.getAuswahl())) {
        ausgewaehlt++;
        if (erste == null) {
          erste = position;
        }
      }
    }

    if (data.getBuchungen() == null) {
      data.setBuchungen(ch.ivyteam.ivy.scripting.objects.List.create(Buchungszeile.class));
    }
    data.getBuchungen().clear();
    BigDecimal summeNetto = BigDecimal.ZERO;
    Map<Double, BigDecimal> nettoJeSteuersatz = new LinkedHashMap<>();
    for (Buchungszeile buchung : index.values()) {
      BigDecimal netto = runde(BigDecimal.valueOf(buchung.getNetto()));
      buchung.setNetto(netto.doubleValue());
      summeNetto = summeNetto.add(netto);
      nettoJeSteuersatz.merge(wert(buchung.getSteuersatz()), netto, BigDecimal::add);
      data.getBuchungen().add(buchung);
    }

    markiereGruppen(data, index);

    BigDecimal nettoRechnung = runde(BigDecimal.valueOf(wert(data.getNettobetrag())));
    boolean kontrollsummeOk = summeNetto.compareTo(nettoRechnung) == 0;
    BigDecimal summeSteuer = berechneSteuerpositionen(data, nettoJeSteuersatz, kontrollsummeOk);

    data.setSummeBuchungenNetto(summeNetto.doubleValue());
    data.setSummeBuchungenSteuer(summeSteuer.doubleValue());
    data.setKontrollsummeOk(kontrollsummeOk);
    BigDecimal summeSoll = summeNetto.add(summeSteuer);
    data.setSummeSoll(summeSoll.doubleValue());
    data.setSollGleichHaben(summeSoll
        .compareTo(runde(BigDecimal.valueOf(wert(data.getRechnungsbetrag())))) == 0);
    data.setKontierungEinheitlich(alleEinheitlich);
    data.setAnzahlAusgewaehlt(ausgewaehlt);
    if (erste != null) {
      data.setZielKostentraeger(erste.getKostentraeger());
      data.setZielKostenstelle(erste.getKostenstelle());
      data.setZielSachkonto(erste.getSachkonto());
      data.setZielSteuersatz(erste.getSteuersatz());
    }

    data.setSkontoVorhanden(wert(data.getSkontoProzent()) > 0.0);
    data.setPruefpunkteOk(kontrollsummeOk
        && Boolean.TRUE.equals(data.getSollGleichHaben())
        && Boolean.TRUE.equals(data.getSteuerschluesselBekannt())
        && alleEinheitlich
        && !Boolean.TRUE.equals(data.getMehrereBankverbindungen())
        && data.getSkontoVorhanden());

    // Abschluss nur ohne buchungsrelevante Abweichung; fehlendes Skonto muss bestaetigt sein.
    // "Mehrere Bankverbindungen" ist ein Hinweis und sperrt nicht.
    data.setAbschlussMoeglich(kontrollsummeOk
        && Boolean.TRUE.equals(data.getSollGleichHaben())
        && Boolean.TRUE.equals(data.getSteuerschluesselBekannt())
        && alleEinheitlich
        && (data.getSkontoVorhanden() || Boolean.TRUE.equals(data.getSkontoBestaetigt())));

    BigDecimal einbehalt = runde(nettoRechnung
        .multiply(BigDecimal.valueOf(wert(data.getEinbehaltProzent())))
        .divide(BigDecimal.valueOf(100)));
    data.setEinbehaltBetrag(einbehalt.doubleValue());
    data.setZahlbetrag(runde(BigDecimal.valueOf(wert(data.getRechnungsbetrag()))
        .subtract(BigDecimal.valueOf(wert(data.getKuerzungSumme())))
        .subtract(einbehalt)
        // Sonstiger Einbehalt (z. B. Maengel) getrennt vom Sicherheitseinbehalt (JourFixe 27.11.2026)
        .subtract(BigDecimal.valueOf(wert(data.getSonstigerEinbehalt())))).doubleValue());
  }

  /**
   * Eine Steuerposition je Steuersatz/-schluessel (PVB-A-8: Steuer je Schluessel von der Rechnung
   * uebernehmen, nicht je Position runden). Gibt es nur einen Steuersatz und passen die Buchungen
   * zum Nettowarenwert, wird der Steuerbetrag der Rechnung uebernommen; sonst wird die Steuer
   * einmal je Schluessel aus der Nettosumme berechnet.
   */
  private static BigDecimal berechneSteuerpositionen(VorkontierungData data,
      Map<Double, BigDecimal> nettoJeSteuersatz, boolean kontrollsummeOk) {
    if (data.getSteuerpositionen() == null) {
      data.setSteuerpositionen(ch.ivyteam.ivy.scripting.objects.List.create(Steuerposition.class));
    }
    data.getSteuerpositionen().clear();
    boolean einSteuersatz = nettoJeSteuersatz.size() == 1 && kontrollsummeOk
        && data.getSteuerbetrag() != null;
    boolean alleBekannt = true;
    BigDecimal summe = BigDecimal.ZERO;
    for (Map.Entry<Double, BigDecimal> eintrag : nettoJeSteuersatz.entrySet()) {
      BigDecimal berechnet = runde(eintrag.getValue().multiply(BigDecimal.valueOf(eintrag.getKey()))
          .divide(BigDecimal.valueOf(100)));
      // Rechnungs-Steuer nur uebernehmen, wenn sie zum gewaehlten Steuersatz passt (Cent-Toleranz)
      boolean vonRechnung = einSteuersatz
          && runde(BigDecimal.valueOf(data.getSteuerbetrag())).subtract(berechnet).abs()
              .compareTo(STEUER_TOLERANZ) <= 0;
      BigDecimal steuer = vonRechnung ? runde(BigDecimal.valueOf(data.getSteuerbetrag())) : berechnet;
      Steuerposition position = new Steuerposition();
      position.setProzent(eintrag.getKey());
      position.setSteuerschluessel(steuerschluessel(eintrag.getKey()));
      position.setNetto(eintrag.getValue().doubleValue());
      position.setSteuer(steuer.doubleValue());
      position.setVonRechnung(vonRechnung);
      data.getSteuerpositionen().add(position);
      alleBekannt &= position.getSteuerschluessel() != null;
      summe = summe.add(steuer);
    }
    data.setSteuerschluesselBekannt(alleBekannt);
    return summe;
  }

  /** eGecko-Steuerschluessel zum Steuersatz oder {@code null}, wenn (noch) nicht bekannt. */
  private static String steuerschluessel(Double steuersatz) {
    return STEUERSCHLUESSEL.get(wert(steuersatz));
  }

  /** Fasst alle markierten Positionen zu der Buchung der ersten markierten Position zusammen. */
  public static void zusammenfassen(VorkontierungData data) {
    String ziel = null;
    for (KontierungsPosition position : data.getPositionen()) {
      if (Boolean.TRUE.equals(position.getAuswahl())) {
        if (ziel == null) {
          ziel = position.getBuchung();
        }
        position.setBuchung(ziel);
        position.setKostentraeger(data.getZielKostentraeger());
        position.setKostenstelle(data.getZielKostenstelle());
        position.setSachkonto(data.getZielSachkonto());
        position.setSteuersatz(data.getZielSteuersatz());
        position.setAuswahl(false);
      }
    }
  }

  /** Gibt jeder markierten Position wieder eine eigene Buchung. */
  public static void aufloesen(VorkontierungData data) {
    for (KontierungsPosition position : data.getPositionen()) {
      if (Boolean.TRUE.equals(position.getAuswahl())) {
        position.setBuchung("B" + position.getPosition());
        position.setAuswahl(false);
      }
    }
  }

  /**
   * Fuegt eine manuelle Zeile mit der naechsten freien Positionsnummer an. Die Kontierung wird
   * von der ersten vorhandenen Zeile uebernommen, sonst aus dem Projekt bzw. Standardwerten.
   */
  public static void hinzufuegen(VorkontierungData data) {
    if (data.getPositionen() == null) {
      data.setPositionen(ch.ivyteam.ivy.scripting.objects.List.create(KontierungsPosition.class));
    }
    int maxNummer = 0;
    KontierungsPosition vorlage = null;
    for (KontierungsPosition position : data.getPositionen()) {
      maxNummer = Math.max(maxNummer, nummer(position.getPosition()));
      if (vorlage == null) {
        vorlage = position;
      }
    }
    String nummer = String.valueOf(maxNummer + 1);
    KontierungsPosition neu = new KontierungsPosition();
    neu.setAuswahl(false);
    neu.setManuell(true);
    neu.setPosition(nummer);
    neu.setBeschreibung("");
    neu.setMenge(1.0);
    neu.setEinheit("Stk");
    neu.setBetrag(0.0);
    neu.setKostentraeger(vorlage != null ? vorlage.getKostentraeger() : projektNummer(data));
    neu.setKostenstelle(vorlage != null ? vorlage.getKostenstelle() : STANDARD_KOSTENSTELLE);
    neu.setSachkonto(vorlage != null ? vorlage.getSachkonto() : STANDARD_SACHKONTO);
    neu.setSteuersatz(vorlage != null ? vorlage.getSteuersatz() : STANDARD_STEUERSATZ);
    neu.setBuchung("B" + nummer);
    data.getPositionen().add(neu);
  }

  /** Entfernt die Zeile mit der angegebenen Positionsnummer. */
  public static void entfernen(VorkontierungData data, String positionsNummer) {
    if (data.getPositionen() != null && positionsNummer != null) {
      data.getPositionen().removeIf(position -> positionsNummer.equals(position.getPosition()));
    }
  }

  /**
   * Stellt die Positionen so wieder her, wie sie beim Dialogstart waren (macht "Alle entfernen",
   * Entfernen/Hinzufuegen, Zusammenfassen und Kontierungsaenderungen rueckgaengig).
   */
  public static void zuruecksetzen(VorkontierungData data) {
    if (data.getUrsprungsPositionen() != null) {
      data.setPositionen(kopie(data.getUrsprungsPositionen()));
    }
  }

  /** Entfernt alle Zeilen. */
  public static void alleEntfernen(VorkontierungData data) {
    if (data.getPositionen() != null) {
      data.getPositionen().clear();
    }
  }

  /** Tiefe Kopie der Positionen, damit spaetere Aenderungen den gesicherten Stand nicht beruehren. */
  private static ch.ivyteam.ivy.scripting.objects.List<KontierungsPosition> kopie(
      java.util.List<KontierungsPosition> quelle) {
    ch.ivyteam.ivy.scripting.objects.List<KontierungsPosition> ziel =
        ch.ivyteam.ivy.scripting.objects.List.create(KontierungsPosition.class);
    if (quelle == null) {
      return ziel;
    }
    for (KontierungsPosition q : quelle) {
      KontierungsPosition k = new KontierungsPosition();
      k.setAuswahl(false);
      k.setManuell(q.getManuell());
      k.setPosition(q.getPosition());
      k.setBeschreibung(q.getBeschreibung());
      k.setMenge(q.getMenge());
      k.setEinheit(q.getEinheit());
      k.setBetrag(q.getBetrag());
      k.setKostentraeger(q.getKostentraeger());
      k.setKostenstelle(q.getKostenstelle());
      k.setSachkonto(q.getSachkonto());
      k.setSteuersatz(q.getSteuersatz());
      k.setBuchung(q.getBuchung());
      ziel.add(k);
    }
    return ziel;
  }

  private static int nummer(String position) {
    try {
      return Integer.parseInt(position);
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  /** Projektnummer vor " - " aus dem Projekt-Text, z. B. "3969 - Nordring 40" -> "3969". */
  private static String projektNummer(VorkontierungData data) {
    String projekt = data.getProjekt();
    if (projekt == null || projekt.isBlank()) {
      return "";
    }
    int trenner = projekt.indexOf(" - ");
    return (trenner > 0 ? projekt.substring(0, trenner) : projekt).trim();
  }

  /**
   * Vergibt zusammengefassten Buchungen (mehr als eine Position) reihum eine von
   * {@value #GRUPPEN_FARBEN} Farbklassen; Position und Buchungszeile erhalten dieselbe Klasse.
   */
  private static void markiereGruppen(VorkontierungData data, Map<String, Buchungszeile> index) {
    Map<String, String> klassen = new LinkedHashMap<>();
    int gruppe = 0;
    for (Buchungszeile buchung : index.values()) {
      String klasse = "";
      if (buchung.getPositionen().contains(",")) {
        klasse = "app-booking-group-" + (gruppe % GRUPPEN_FARBEN + 1);
        gruppe++;
      }
      buchung.setGruppe(klasse);
      klassen.put(buchung.getBuchung(), klasse);
    }
    for (KontierungsPosition position : data.getPositionen()) {
      position.setGruppe(klassen.getOrDefault(position.getBuchung(), ""));
    }
  }

  private static boolean gleicheKontierung(Buchungszeile buchung, KontierungsPosition position) {
    return Objects.equals(buchung.getKostentraeger(), position.getKostentraeger())
        && Objects.equals(buchung.getKostenstelle(), position.getKostenstelle())
        && Objects.equals(buchung.getSachkonto(), position.getSachkonto())
        && Objects.equals(buchung.getSteuersatz(), position.getSteuersatz());
  }

  private static double wert(Double value) {
    return value == null ? 0.0 : value;
  }

  private static BigDecimal runde(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }
}
