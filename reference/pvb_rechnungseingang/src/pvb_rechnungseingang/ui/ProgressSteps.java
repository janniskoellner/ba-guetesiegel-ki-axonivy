package pvb_rechnungseingang.ui;

import java.io.Serializable;
import java.util.List;

/**
 * Typisierte Uebergabe an die Komponente {@code ui.StepProgress}: die Schritte und der
 * Kurztext fuer Screenreader und kleine Bildschirme ("Schritt 3 von 5: Fachliche Pruefung").
 * Typisiert, damit der XHTML-Validator die Felder der Schritte pruefen kann.
 */
public class ProgressSteps implements Serializable {

  private static final long serialVersionUID = 1L;

  private final List<ProgressStep> items;
  private final String text;

  public ProgressSteps(List<ProgressStep> items, String text) {
    this.items = List.copyOf(items);
    this.text = text;
  }

  public List<ProgressStep> getItems() {
    return items;
  }

  public String getText() {
    return text;
  }
}
