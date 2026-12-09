package mock_invoice_process.demo;

import java.util.List;

/**
 * Aufgabenzuweisung der Demo. Beim Start legt der Benutzer fest, ob das Rollenkonzept gilt
 * ({@code useRoles}): mit Rollenkonzept gehen die Aufgaben an die fachliche Rolle bzw. an den
 * Bauleiter der Rechnung, ohne gehen alle Aufgaben an die Rolle {@code Everybody}, damit ein
 * Benutzer den ganzen Ablauf allein durchklicken kann.
 */
public final class DemoRollen {

  /** Ivy-Rolle, die jeder angemeldete Benutzer besitzt. */
  public static final String ALLE = "Everybody";

  private DemoRollen() {}

  /** Rolle der Aufgabe: die fachliche Rolle oder, ohne Rollenkonzept, {@code Everybody}. */
  public static String rolle(Boolean mitRollen, String rolle) {
    return Boolean.FALSE.equals(mitRollen) ? ALLE : rolle;
  }

  /**
   * Zustaendige der fachlichen Pruefung als Ivy-Mitgliedsnamen: der Bauleiter als Benutzer
   * ({@code #benutzername}) oder, ohne Rollenkonzept, {@code Everybody}.
   */
  public static List<String> bauleiter(Boolean mitRollen, String benutzername) {
    List<String> zustaendig = ch.ivyteam.ivy.scripting.objects.List.create(String.class);
    if (Boolean.FALSE.equals(mitRollen) || benutzername == null || benutzername.isBlank()) {
      zustaendig.add(ALLE);
    } else {
      zustaendig.add("#" + benutzername);
    }
    return zustaendig;
  }
}
