package mock_invoice_process.bean;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import mock_invoice_process.calc.KuerzungRechner;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.InvoicePosition;
import mock_invoice_process.ui.ReviewSummary;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

/**
 * Rechenlogik der Positionstabelle fuer die XHTML-Includes
 * ({@code webContent/layouts/includes/pruefung-*.xhtml}): typisiert aufrufbar, ohne dass der
 * Include die Methoden des jeweiligen Dialogs ({@code logic}) kennen muss. Jede Eingabe in einer
 * Zeile vermerkt, wer sie wann geaendert hat (JourFixe 27.11.2026, Nr. 38).
 */
@Named("mockPruefRechner")
@ApplicationScoped
public class PruefRechner {

  public void berechnen(Invoice invoice, ReviewSummary review) {
    KuerzungRechner.berechne(invoice, review);
  }

  public void zeileUmschalten(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    vermerken(review, position);
    KuerzungRechner.zeileUmschalten(invoice, review, position);
  }

  public void mengeOderPreisGeaendert(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    vermerken(review, position);
    KuerzungRechner.mengeOderPreisGeaendert(invoice, review, position);
  }

  public void betragGeaendert(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    vermerken(review, position);
    KuerzungRechner.betragGeaendert(invoice, review, position);
  }

  public void zeileBestaetigen(Invoice invoice, ReviewSummary review, InvoicePosition position) {
    vermerken(review, position);
    KuerzungRechner.zeileBestaetigen(invoice, review, position);
  }

  private static void vermerken(ReviewSummary review, InvoicePosition position) {
    if (position == null) {
      return;
    }
    position.setChangedByRole(review != null ? review.getRole() : null);
    position.setChangedBy(Ivy.session().getSessionUserName());
    position.setChangedAt(new DateTime());
  }
}
