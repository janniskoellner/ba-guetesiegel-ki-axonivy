package pvb_rechnungseingang.ui;

import java.io.Serializable;

/**
 * Ein Schritt der Fortschrittsanzeige (Komponente {@code ui.StepProgress}).
 * Zustand {@code done}, {@code current} oder {@code open} steuert die CSS-Klasse
 * {@code step-progress-<state>}. Erledigte Schritte zeigen, wer sie wann bearbeitet hat
 * (JourFixe 27.11.2026, Nr. 31).
 */
public class ProgressStep implements Serializable {

  private static final long serialVersionUID = 1L;

  public static final String DONE = "done";
  public static final String CURRENT = "current";
  public static final String OPEN = "open";

  private final int number;
  private final String title;
  private final String state;
  private final String user;
  private final String time;

  public ProgressStep(int number, String title, String state) {
    this(number, title, state, null, null);
  }

  public ProgressStep(int number, String title, String state, String user, String time) {
    this.number = number;
    this.title = title;
    this.state = state;
    this.user = user;
    this.time = time;
  }

  public int getNumber() {
    return number;
  }

  public String getTitle() {
    return title;
  }

  public String getState() {
    return state;
  }

  /** Letzter Benutzer des Schritts, leer bei offenen Schritten. */
  public String getUser() {
    return user;
  }

  /** Zeitpunkt der Bearbeitung, formatiert (dd.MM.yyyy HH:mm). */
  public String getTime() {
    return time;
  }

  public boolean isEdited() {
    return user != null && !user.isBlank();
  }

  public boolean isDone() {
    return DONE.equals(state);
  }
}
