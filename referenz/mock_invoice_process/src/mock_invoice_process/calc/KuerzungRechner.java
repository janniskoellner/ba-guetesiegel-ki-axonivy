package mock_invoice_process.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import mock_invoice_process.model.EarlierInvoice;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.InvoicePosition;
import mock_invoice_process.ui.ReviewSummary;

/**
 * Rechenlogik der fachlichen Pruefungen (Nachbau-Paket 03, Teil A; JourFixe 27.11.2026, Nr. 28-30, 38).
 *
 * <p>Je Position wird die gepruefte Menge und der gepruefte Einzelpreis direkt eingetragen; der
 * gepruefte Gesamtpreis ergibt sich daraus oder wird selbst direkt eingetragen (dann gilt er,
 * bis Menge oder Einzelpreis wieder geaendert werden). Ausgangswert der Pruefung ist beim
 * Bauleiter das Original, bei der Geschaeftsfuehrung der Stand des Bauleiters. Weicht die
 * aktuelle Pruefung davon ab, ist ein Kuerzungsgrund Pflicht. Eine Zeile kann als korrekt
 * bestaetigt werden; jede spaetere Eingabe in der Zeile hebt die Bestaetigung auf.
 *
 * <p>Die Kuerzung einer Position wird immer gegen das Original gerechnet. Rundung: 2 Stellen,
 * HALF_UP; {@code null} zaehlt als 0.
 */
public final class KuerzungRechner {

  public static final String BAULEITER = "BAULEITER";
  public static final String GESCHAEFTSFUEHRUNG = "GESCHAEFTSFUEHRUNG";

  private KuerzungRechner() {}

  /** Berechnet alle abgeleiteten Felder der Positionen und die Summen. */
  public static void berechne(Invoice invoice, ReviewSummary review) {
    if (invoice == null || review == null) {
      return;
    }
    boolean gf = istGf(review);
    BigDecimal kuerzungPositionen = BigDecimal.ZERO;
    BigDecimal kuerzungBauleiter = BigDecimal.ZERO;
    int anzahlBauleiter = 0;
    int anzahlGeprueft = 0;
    if (invoice.getPositions() != null) {
      for (InvoicePosition position : invoice.getPositions()) {
        berechne(position, gf);
        kuerzungPositionen = kuerzungPositionen.add(bd(position.getReduction()));
        boolean vomBauleiter = Boolean.TRUE.equals(position.getChangedBySiteManager());
        BigDecimal betragBauleiter = vomBauleiter ? betragBauleiter(position) : bd(position.getTotalPrice());
        kuerzungBauleiter = kuerzungBauleiter.add(bd(position.getTotalPrice()).subtract(betragBauleiter));
        if (vomBauleiter) {
          anzahlBauleiter++;
        }
        if (Boolean.TRUE.equals(position.getConfirmed()) || Boolean.TRUE.equals(position.getChanged())) {
          anzahlGeprueft++;
        }
      }
    }
    BigDecimal pauschalBauleiter = bd(invoice.getLumpSumReductionSiteManager());
    BigDecimal pauschalGf = bd(invoice.getLumpSumReductionManagement());
    BigDecimal summe = runde(kuerzungPositionen.add(pauschalBauleiter).add(pauschalGf));
    BigDecimal nachKuerzung = runde(bd(invoice.getNetAmount()).subtract(summe));

    review.setPositionReduction(runde(kuerzungPositionen).doubleValue());
    review.setNetAfterReduction(nachKuerzung.doubleValue());
    review.setSiteManagerReduction(runde(kuerzungBauleiter.add(pauschalBauleiter)).doubleValue());
    review.setSiteManagerChangedCount(anzahlBauleiter);
    review.setCheckedCount(anzahlGeprueft);
    review.setSiteManagerLumpSumSet(pauschalBauleiter.signum() > 0);
    review.setManagementLumpSumSet(pauschalGf.signum() > 0);
    review.setOtherRetentionSet(bd(invoice.getOtherRetentionAmount()).signum() > 0);

    invoice.setReductionTotal(summe.doubleValue());
    invoice.setSecurityRetentionAmount(runde(nachKuerzung
        .multiply(bd(invoice.getSecurityRetentionPercent()))
        .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)).doubleValue());

    BigDecimal frueher = BigDecimal.ZERO;
    BigDecimal gezahlt = BigDecimal.ZERO;
    if (invoice.getEarlierInvoices() != null) {
      for (EarlierInvoice rechnung : invoice.getEarlierInvoices()) {
        frueher = frueher.add(bd(rechnung.getGrossAmount()));
        gezahlt = gezahlt.add(bd(rechnung.getPaidAmount()));
      }
    }
    review.setEarlierInvoicesTotal(runde(frueher).doubleValue());
    review.setEarlierInvoicesPaid(runde(gezahlt).doubleValue());
  }

  /**
   * Uebergabe Bauleiter an Geschaeftsfuehrung (03 §A.6): Die geprueften Werte des Bauleiters werden
   * je Position als Stand des Bauleiters gesichert und sind der Ausgangswert der 2. fachlichen
   * Pruefung. Ein direkt eingetragener Gesamtpreis des Bauleiters bleibt erhalten; der Grund der
   * Geschaeftsfuehrung beginnt leer.
   */
  public static void uebernehmeStandBauleiter(Invoice invoice) {
    if (invoice == null || invoice.getPositions() == null) {
      return;
    }
    for (InvoicePosition position : invoice.getPositions()) {
      Double menge = position.getCheckedQuantity() != null ? position.getCheckedQuantity() : position.getQuantity();
      Double einzelpreis = position.getCheckedUnitPrice() != null ? position.getCheckedUnitPrice() : position.getUnitPrice();
      position.setQuantitySiteManager(menge);
      position.setUnitPriceSiteManager(einzelpreis);
      position.setTotalPriceSiteManager(Boolean.TRUE.equals(position.getTotalPriceManual())
          ? position.getCheckedTotalPrice()
          : null);
      position.setReductionReasonSiteManager(position.getReductionReason());
      position.setCheckedQuantity(menge);
      position.setCheckedUnitPrice(einzelpreis);
      position.setCheckedTotalPrice(null);
      position.setTotalPriceManual(false);
      position.setConfirmed(false);
      position.setReductionReason(null);
    }
  }

  /** Menge oder Einzelpreis eingegeben: Gesamtpreis wieder aus Menge x Einzelpreis, Bestaetigung aufheben. */
  public static void mengeOderPreisGeaendert(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    if (position != null) {
      position.setTotalPriceManual(false);
      position.setConfirmed(false);
    }
    berechne(invoice, review);
  }

  /** Gesamtpreis direkt eingegeben: er gilt statt Menge x Einzelpreis, Bestaetigung aufheben. */
  public static void betragGeaendert(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    if (position != null) {
      position.setTotalPriceManual(true);
      position.setConfirmed(false);
    }
    berechne(invoice, review);
  }

  /** "Zeile als korrekt bestaetigen" bzw. Bestaetigung aufheben; die Werte bleiben, wie sie sind. */
  public static void zeileBestaetigen(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    if (position != null) {
      position.setConfirmed(!Boolean.TRUE.equals(position.getConfirmed()));
    }
    berechne(invoice, review);
  }

  /**
   * "Zeile kuerzen": setzt die gepruefte Menge und damit den Gesamtpreis auf 0; ist die Zeile
   * schon gestrichen, stellt ein zweiter Aufruf den Ausgangswert (Original bzw. Stand Bauleiter)
   * wieder her - war schon der Ausgangswert gestrichen, das Original.
   */
  public static void zeileUmschalten(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    if (position == null) {
      return;
    }
    boolean gf = istGf(review);
    position.setTotalPriceManual(false);
    position.setConfirmed(false);
    if (Boolean.TRUE.equals(position.getLineReduced())) {
      if (ausgangBetrag(position, gf).signum() == 0) {
        position.setCheckedQuantity(position.getQuantity());
        position.setCheckedUnitPrice(position.getUnitPrice());
      } else {
        position.setCheckedQuantity(ausgangMenge(position, gf));
        position.setCheckedUnitPrice(ausgangEinzelpreis(position, gf));
        if (gf && position.getTotalPriceSiteManager() != null) {
          // Stand Bauleiter inkl. eines dort direkt eingetragenen Gesamtpreises
          position.setCheckedTotalPrice(position.getTotalPriceSiteManager());
          position.setTotalPriceManual(bd(position.getTotalPriceSiteManager())
              .compareTo(betrag(position.getQuantitySiteManager(), einzelpreisBauleiter(position))) != 0);
        }
      }
    } else {
      position.setCheckedQuantity(0.0);
    }
    berechne(invoice, review);
  }

  static void berechne(InvoicePosition position, boolean gf) {
    if (position.getQuantitySiteManager() != null && position.getTotalPriceSiteManager() == null) {
      position.setTotalPriceSiteManager(betragBauleiter(position).doubleValue());
    }
    if (position.getCheckedQuantity() == null) {
      position.setCheckedQuantity(ausgangMenge(position, gf));
    }
    if (position.getCheckedUnitPrice() == null) {
      position.setCheckedUnitPrice(ausgangEinzelpreis(position, gf));
    }
    boolean wieAusgang = gleich(position.getCheckedQuantity(), ausgangMenge(position, gf))
        && gleich(position.getCheckedUnitPrice(), ausgangEinzelpreis(position, gf));
    BigDecimal geprueft;
    if (Boolean.TRUE.equals(position.getTotalPriceManual()) && position.getCheckedTotalPrice() != null) {
      geprueft = runde(bd(position.getCheckedTotalPrice()));
    } else if (wieAusgang) {
      // Unveraendert: Betrag des Ausgangswerts uebernehmen, damit Rundungen der Rechnung bzw. ein vom
      // Bauleiter direkt eingetragener Gesamtpreis erhalten bleiben
      geprueft = ausgangBetrag(position, gf);
    } else {
      geprueft = betrag(position.getCheckedQuantity(), position.getCheckedUnitPrice());
    }
    position.setCheckedTotalPrice(geprueft.doubleValue());
    position.setReduction(runde(bd(position.getTotalPrice()).subtract(geprueft)).doubleValue());
    position.setPriceDeviating(geprueft.compareTo(runde(bd(position.getTotalPrice()))) != 0);
    position.setChanged(!wieAusgang || geprueft.compareTo(ausgangBetrag(position, gf)) != 0);
    position.setChangedBySiteManager(position.getQuantitySiteManager() != null
        && (!gleich(position.getQuantitySiteManager(), position.getQuantity())
            || !gleich(einzelpreisBauleiter(position), position.getUnitPrice())
            || betragBauleiter(position).compareTo(bd(position.getTotalPrice())) != 0));
    position.setLineReduced(geprueft.signum() == 0 && bd(position.getTotalPrice()).signum() != 0);
  }

  private static boolean istGf(ReviewSummary review) {
    return review != null && GESCHAEFTSFUEHRUNG.equals(review.getRole());
  }

  private static Double ausgangMenge(InvoicePosition position, boolean gf) {
    return gf && position.getQuantitySiteManager() != null ? position.getQuantitySiteManager() : position.getQuantity();
  }

  private static Double ausgangEinzelpreis(InvoicePosition position, boolean gf) {
    return gf && position.getQuantitySiteManager() != null ? einzelpreisBauleiter(position) : position.getUnitPrice();
  }

  private static BigDecimal ausgangBetrag(InvoicePosition position, boolean gf) {
    return gf && position.getQuantitySiteManager() != null ? betragBauleiter(position) : bd(position.getTotalPrice());
  }

  private static Double einzelpreisBauleiter(InvoicePosition position) {
    return position.getUnitPriceSiteManager() != null ? position.getUnitPriceSiteManager() : position.getUnitPrice();
  }

  /** Gesamtpreis des Bauleiters: direkt eingetragen oder Menge x Einzelpreis des Bauleiters. */
  private static BigDecimal betragBauleiter(InvoicePosition position) {
    if (position.getTotalPriceSiteManager() != null) {
      return runde(bd(position.getTotalPriceSiteManager()));
    }
    if (gleich(position.getQuantitySiteManager(), position.getQuantity())
        && gleich(einzelpreisBauleiter(position), position.getUnitPrice())) {
      return bd(position.getTotalPrice());
    }
    return betrag(position.getQuantitySiteManager(), einzelpreisBauleiter(position));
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
