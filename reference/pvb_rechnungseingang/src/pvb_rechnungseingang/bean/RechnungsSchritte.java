package pvb_rechnungseingang.bean;

import java.util.ArrayList;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;
import pvb_rechnungseingang.ui.ProgressStep;
import pvb_rechnungseingang.ui.ProgressSteps;

/**
 * Liefert die Schritte des Rechnungseingangs fuer die Fortschrittsanzeige in allen
 * Dialogen: {@code <ic:ui.StepProgress steps="#{rechnungsSchritte.of(3)}" />}.
 * Zustandslos, Titel kommen aus dem CMS ({@code /Labels/Steps/...}). Benutzer und Zeitpunkt
 * der erledigten Schritte sind Mockwerte, bis der Prozess den Verlauf fuehrt.
 */
@Named("rechnungsSchritte")
@ApplicationScoped
public class RechnungsSchritte {

  private static final List<String> SCHRITTE = List.of(
      "SachlichPruefen",
      "PruefungFreistellung",
      "FachlichePruefung",
      "ZweiteFachlichePruefung",
      "Vorkontierung");

  /** Mock: letzter Benutzer und Zeitpunkt je Schritt. */
  private static final List<String[]> VERLAUF = List.of(
      new String[] {"S. Weber", "23.11.2026 09:14"},
      new String[] {"A. Pulver", "24.11.2026 11:02"},
      new String[] {"Malter", "25.11.2026 15:40"},
      new String[] {"A. Pulver", "26.11.2026 08:55"},
      new String[] {"D. Bayer", "26.11.2026 16:20"});

  /** Alle Schritte mit Zustand; {@code aktuell} ist 1-basiert. */
  public ProgressSteps of(int aktuell) {
    List<ProgressStep> steps = new ArrayList<>();
    for (int nummer = 1; nummer <= SCHRITTE.size(); nummer++) {
      String state = nummer < aktuell ? ProgressStep.DONE
          : nummer == aktuell ? ProgressStep.CURRENT : ProgressStep.OPEN;
      if (nummer < aktuell) {
        String[] verlauf = VERLAUF.get(nummer - 1);
        steps.add(new ProgressStep(nummer, titel(nummer), state, verlauf[0], verlauf[1]));
      } else {
        steps.add(new ProgressStep(nummer, titel(nummer), state));
      }
    }
    String text = Ivy.cms().co("/Labels/Steps/Text", List.<Object>of(aktuell, SCHRITTE.size(), titel(aktuell)));
    return new ProgressSteps(steps, text);
  }

  private static String titel(int nummer) {
    return Ivy.cms().co("/Labels/Steps/" + SCHRITTE.get(nummer - 1));
  }
}
