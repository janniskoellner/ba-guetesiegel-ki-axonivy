package pvb_rechnungseingang.pruefung;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import pvb_rechnungseingang.FruehereRechnung;
import pvb_rechnungseingang.Pruefergebnis;
import pvb_rechnungseingang.RechnungsPosition;

/**
 * Rechenlogik der fachlichen Pruefungen (JourFixe 27.11.2026, Nr. 28-30, 38; Nachtrag 30.11.2026).
 *
 * <p>Je Position wird die gepruefte Menge und der gepruefte Einzelpreis direkt eingetragen; der
 * gepruefte Gesamtpreis ergibt sich daraus oder wird selbst direkt eingetragen (dann gilt er,
 * bis Menge oder Einzelpreis wieder geaendert werden). Ausgangswert der Pruefung ist beim
 * Bauleiter das Original, bei der Geschaeftsfuehrung der Stand des Bauleiters. Weicht die
 * aktuelle Pruefung davon ab, ist ein Kuerzungsgrund Pflicht. Eine Zeile kann als korrekt
 * bestaetigt werden; jede spaetere Eingabe in der Zeile hebt die Bestaetigung auf.
 */
public final class KuerzungRechner {

  public static final String BAULEITER = "BAULEITER";
  public static final String GESCHAEFTSFUEHRUNG = "GESCHAEFTSFUEHRUNG";

  private KuerzungRechner() {}

  /** Berechnet alle abgeleiteten Felder der Positionen und Summen. */
  public static void berechne(Pruefergebnis pruefung) {
    if (pruefung == null) {
      return;
    }
    boolean gf = istGf(pruefung);
    BigDecimal kuerzungPositionen = BigDecimal.ZERO;
    BigDecimal kuerzungBauleiter = BigDecimal.ZERO;
    int anzahlBauleiter = 0;
    int anzahlGeprueft = 0;
    if (pruefung.getPositionen() != null) {
      for (RechnungsPosition position : pruefung.getPositionen()) {
        berechne(position, gf);
        kuerzungPositionen = kuerzungPositionen.add(bd(position.getKuerzung()));
        BigDecimal betragBauleiter = Boolean.TRUE.equals(position.getGeaendertBauleiter())
            ? betragBauleiter(position)
            : bd(position.getGesamt());
        kuerzungBauleiter = kuerzungBauleiter.add(bd(position.getGesamt()).subtract(betragBauleiter));
        if (Boolean.TRUE.equals(position.getGeaendertBauleiter())) {
          anzahlBauleiter++;
        }
        if (Boolean.TRUE.equals(position.getBestaetigt()) || Boolean.TRUE.equals(position.getGeaendert())) {
          anzahlGeprueft++;
        }
      }
    }
    BigDecimal pauschalBauleiter = bd(pruefung.getPauschaleKuerzungBauleiter());
    BigDecimal pauschalGf = bd(pruefung.getPauschaleKuerzungGf());
    BigDecimal summe = runde(kuerzungPositionen.add(pauschalBauleiter).add(pauschalGf));
    BigDecimal nachKuerzung = runde(bd(pruefung.getSummeNetto()).subtract(summe));

    pruefung.setKuerzungPositionen(runde(kuerzungPositionen).doubleValue());
    pruefung.setKuerzungSumme(summe.doubleValue());
    pruefung.setSummeNachKuerzung(nachKuerzung.doubleValue());
    pruefung.setKuerzungBauleiter(runde(kuerzungBauleiter.add(pauschalBauleiter)).doubleValue());
    pruefung.setAnzahlGeaendertBauleiter(anzahlBauleiter);
    pruefung.setAnzahlGeprueft(anzahlGeprueft);
    pruefung.setSicherheitseinbehaltBetrag(runde(nachKuerzung
        .multiply(bd(pruefung.getSicherheitseinbehaltProzent()))
        .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)).doubleValue());
    pruefung.setPauschalBauleiterGesetzt(pauschalBauleiter.signum() > 0);
    pruefung.setPauschalGfGesetzt(pauschalGf.signum() > 0);
    pruefung.setSonstigerEinbehaltGesetzt(bd(pruefung.getSonstigerEinbehalt()).signum() > 0);

    BigDecimal frueher = BigDecimal.ZERO;
    BigDecimal gezahlt = BigDecimal.ZERO;
    if (pruefung.getFruehereRechnungen() != null) {
      for (FruehereRechnung rechnung : pruefung.getFruehereRechnungen()) {
        frueher = frueher.add(bd(rechnung.getBetrag()));
        gezahlt = gezahlt.add(bd(rechnung.getGezahlt()));
      }
    }
    pruefung.setSummeFruehereRechnungen(runde(frueher).doubleValue());
    pruefung.setSummeFrueherGezahlt(runde(gezahlt).doubleValue());
  }

  /** Menge oder Einzelpreis eingegeben: Gesamtpreis wieder aus Menge x Einzelpreis, Bestaetigung aufheben. */
  public static void mengeOderPreisGeaendert(Pruefergebnis pruefung, RechnungsPosition position) {
    if (position != null) {
      position.setBetragManuell(false);
      position.setBestaetigt(false);
    }
    berechne(pruefung);
  }

  /** Gesamtpreis direkt eingegeben: er gilt statt Menge x Einzelpreis, Bestaetigung aufheben. */
  public static void betragGeaendert(Pruefergebnis pruefung, RechnungsPosition position) {
    if (position != null) {
      position.setBetragManuell(true);
      position.setBestaetigt(false);
    }
    berechne(pruefung);
  }

  /** "Zeile als korrekt bestaetigen" bzw. Bestaetigung aufheben; die Werte bleiben, wie sie sind. */
  public static void zeileBestaetigen(Pruefergebnis pruefung, RechnungsPosition position) {
    if (position != null) {
      position.setBestaetigt(!Boolean.TRUE.equals(position.getBestaetigt()));
    }
    berechne(pruefung);
  }

  /**
   * "Zeile kuerzen": setzt die gepruefte Menge und damit den Gesamtpreis auf 0; ist die Zeile
   * schon gestrichen, stellt ein zweiter Aufruf den Ausgangswert (Original bzw. Stand Bauleiter)
   * wieder her - war schon der Ausgangswert gestrichen, das Original.
   */
  public static void zeileUmschalten(Pruefergebnis pruefung, RechnungsPosition position) {
    if (position == null) {
      return;
    }
    boolean gf = istGf(pruefung);
    position.setBetragManuell(false);
    position.setBestaetigt(false);
    if (Boolean.TRUE.equals(position.getGestrichen())) {
      if (ausgangBetrag(position, gf).signum() == 0) {
        position.setMengeGeprueft(position.getMenge());
        position.setEinzelpreisGeprueft(position.getEinzelpreis());
      } else {
        position.setMengeGeprueft(ausgangMenge(position, gf));
        position.setEinzelpreisGeprueft(ausgangEinzelpreis(position, gf));
        if (gf && position.getBetragBauleiter() != null) {
          // Stand Bauleiter inkl. eines dort direkt eingetragenen Gesamtpreises
          position.setBetragGeprueft(position.getBetragBauleiter());
          position.setBetragManuell(bd(position.getBetragBauleiter())
              .compareTo(betrag(position.getMengeBauleiter(), einzelpreisBauleiter(position))) != 0);
        }
      }
    } else {
      position.setMengeGeprueft(0.0);
    }
    berechne(pruefung);
  }

  static void berechne(RechnungsPosition position, boolean gf) {
    if (position.getMengeBauleiter() != null && position.getBetragBauleiter() == null) {
      position.setBetragBauleiter(betragBauleiter(position).doubleValue());
    }
    if (position.getMengeGeprueft() == null) {
      position.setMengeGeprueft(ausgangMenge(position, gf));
    }
    if (position.getEinzelpreisGeprueft() == null) {
      position.setEinzelpreisGeprueft(ausgangEinzelpreis(position, gf));
    }
    boolean wieAusgang = gleich(position.getMengeGeprueft(), ausgangMenge(position, gf))
        && gleich(position.getEinzelpreisGeprueft(), ausgangEinzelpreis(position, gf));
    BigDecimal geprueft;
    if (Boolean.TRUE.equals(position.getBetragManuell()) && position.getBetragGeprueft() != null) {
      geprueft = runde(bd(position.getBetragGeprueft()));
    } else if (wieAusgang) {
      // Unveraendert: Betrag des Ausgangswerts uebernehmen, damit Rundungen der Rechnung bzw. ein vom
      // Bauleiter direkt eingetragener Gesamtpreis erhalten bleiben
      geprueft = ausgangBetrag(position, gf);
    } else {
      geprueft = betrag(position.getMengeGeprueft(), position.getEinzelpreisGeprueft());
    }
    position.setBetragGeprueft(geprueft.doubleValue());
    position.setKuerzung(runde(bd(position.getGesamt()).subtract(geprueft)).doubleValue());
    position.setBetragAbweichend(geprueft.compareTo(runde(bd(position.getGesamt()))) != 0);
    position.setGeaendert(!wieAusgang || geprueft.compareTo(ausgangBetrag(position, gf)) != 0);
    position.setGeaendertBauleiter(position.getMengeBauleiter() != null
        && (!gleich(position.getMengeBauleiter(), position.getMenge())
            || !gleich(einzelpreisBauleiter(position), position.getEinzelpreis())
            || betragBauleiter(position).compareTo(bd(position.getGesamt())) != 0));
    position.setGestrichen(geprueft.signum() == 0 && bd(position.getGesamt()).signum() != 0);
  }

  private static boolean istGf(Pruefergebnis pruefung) {
    return pruefung != null && GESCHAEFTSFUEHRUNG.equals(pruefung.getRolle());
  }

  private static Double ausgangMenge(RechnungsPosition position, boolean gf) {
    return gf && position.getMengeBauleiter() != null ? position.getMengeBauleiter() : position.getMenge();
  }

  private static Double ausgangEinzelpreis(RechnungsPosition position, boolean gf) {
    return gf && position.getMengeBauleiter() != null ? einzelpreisBauleiter(position) : position.getEinzelpreis();
  }

  private static BigDecimal ausgangBetrag(RechnungsPosition position, boolean gf) {
    return gf && position.getMengeBauleiter() != null ? betragBauleiter(position) : bd(position.getGesamt());
  }

  private static Double einzelpreisBauleiter(RechnungsPosition position) {
    return position.getEinzelpreisBauleiter() != null ? position.getEinzelpreisBauleiter() : position.getEinzelpreis();
  }

  /** Gesamtpreis des Bauleiters: direkt eingetragen oder Menge x Einzelpreis des Bauleiters. */
  private static BigDecimal betragBauleiter(RechnungsPosition position) {
    if (position.getBetragBauleiter() != null) {
      return runde(bd(position.getBetragBauleiter()));
    }
    if (gleich(position.getMengeBauleiter(), position.getMenge())
        && gleich(einzelpreisBauleiter(position), position.getEinzelpreis())) {
      return bd(position.getGesamt());
    }
    return betrag(position.getMengeBauleiter(), einzelpreisBauleiter(position));
  }

  private static BigDecimal betrag(Double menge, Double einzelpreis) {
    return runde(bd(menge).multiply(bd(einzelpreis)));
  }

  private static boolean gleich(Double a, Double b) {
    if (a == null || b == null) {
      return Objects.equals(a, b);
    }
    return bd(a).compareTo(bd(b)) == 0;
  }

  private static BigDecimal bd(Double wert) {
    return wert == null ? BigDecimal.ZERO : BigDecimal.valueOf(wert);
  }

  private static BigDecimal runde(BigDecimal wert) {
    return wert.setScale(2, RoundingMode.HALF_UP);
  }
}
