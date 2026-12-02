package pvb_rechnungseingang.bean;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import pvb_rechnungseingang.Pruefergebnis;
import pvb_rechnungseingang.RechnungsPosition;
import pvb_rechnungseingang.pruefung.KuerzungRechner;

/**
 * Rechenlogik der Positionstabelle fuer die XHTML-Includes
 * ({@code webContent/layouts/includes/pruefung-*.xhtml}): typisiert aufrufbar, ohne dass der
 * Include die Methoden des jeweiligen Dialogs ({@code logic}) kennen muss.
 */
@Named("pruefRechner")
@ApplicationScoped
public class PruefRechner {

  public void berechnen(Pruefergebnis pruefung) {
    KuerzungRechner.berechne(pruefung);
  }

  public void zeileUmschalten(Pruefergebnis pruefung, RechnungsPosition position) {
    KuerzungRechner.zeileUmschalten(pruefung, position);
  }

  public void mengeOderPreisGeaendert(Pruefergebnis pruefung, RechnungsPosition position) {
    KuerzungRechner.mengeOderPreisGeaendert(pruefung, position);
  }

  public void betragGeaendert(Pruefergebnis pruefung, RechnungsPosition position) {
    KuerzungRechner.betragGeaendert(pruefung, position);
  }

  public void zeileBestaetigen(Pruefergebnis pruefung, RechnungsPosition position) {
    KuerzungRechner.zeileBestaetigen(pruefung, position);
  }
}
