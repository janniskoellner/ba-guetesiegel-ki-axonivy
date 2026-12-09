package mock_invoice_process.bean;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import mock_invoice_process.model.Invoice;
import mock_invoice_process.model.StepHistory;
import mock_invoice_process.ui.ProgressStep;
import mock_invoice_process.ui.ProgressSteps;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

/**
 * Liefert die Schritte des Rechnungseingangs fuer die Fortschrittsanzeige in allen Dialogen:
 * {@code <ic:mock_invoice_process.ui.StepProgress steps="#{mockRechnungsSchritte.of(3, data.invoice)}" />}.
 * Zustandslos, Titel kommen aus dem CMS ({@code /Labels/Steps/...}). Benutzer und Zeitpunkt der
 * erledigten Schritte stammen aus dem Verlauf der Rechnung ({@link Invoice#getHistory()}, letzter
 * Eintrag je Schritt).
 */
@Named("mockRechnungsSchritte")
@ApplicationScoped
public class RechnungsSchritte {

  public static final List<String> SCHRITTE = List.of(
      "SachlichPruefen",
      "PruefungFreistellung",
      "FachlichePruefung",
      "ZweiteFachlichePruefung",
      "Vorkontierung");

  /** Alle Schritte mit Zustand; {@code aktuell} ist 1-basiert. */
  public ProgressSteps of(int aktuell, Invoice invoice) {
    List<ProgressStep> steps = new ArrayList<>();
    for (int nummer = 1; nummer <= SCHRITTE.size(); nummer++) {
      String state = nummer < aktuell ? ProgressStep.DONE
          : nummer == aktuell ? ProgressStep.CURRENT : ProgressStep.OPEN;
      StepHistory eintrag = nummer < aktuell ? letzterEintrag(invoice, SCHRITTE.get(nummer - 1)) : null;
      if (eintrag != null) {
        steps.add(new ProgressStep(nummer, titel(nummer), state, eintrag.getUser(), zeit(eintrag)));
      } else {
        steps.add(new ProgressStep(nummer, titel(nummer), state));
      }
    }
    String text = Ivy.cms().co("/Labels/Steps/Text", List.<Object>of(aktuell, SCHRITTE.size(), titel(aktuell)));
    return new ProgressSteps(steps, text);
  }

  private static StepHistory letzterEintrag(Invoice invoice, String schritt) {
    if (invoice == null || invoice.getHistory() == null) {
      return null;
    }
    StepHistory letzter = null;
    for (StepHistory eintrag : invoice.getHistory()) {
      if (schritt.equals(eintrag.getStep())) {
        letzter = eintrag;
      }
    }
    return letzter;
  }

  private static String zeit(StepHistory eintrag) {
    if (eintrag.getFinishedAt() == null) {
      return null;
    }
    return new SimpleDateFormat("dd.MM.yyyy HH:mm").format(eintrag.getFinishedAt().toJavaDate());
  }

  private static String titel(int nummer) {
    return Ivy.cms().co("/Labels/Steps/" + SCHRITTE.get(nummer - 1));
  }
}
