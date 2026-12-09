package mock_invoice_process.bean;

import java.io.IOException;
import java.util.regex.Pattern;

import jakarta.el.ELContext;
import jakarta.el.ELException;
import jakarta.el.ExpressionFactory;
import jakarta.el.MethodExpression;
import jakarta.el.MethodNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ActionEvent;
import jakarta.inject.Named;

import ch.ivyteam.ivy.environment.Ivy;
import ch.ivyteam.ivy.workflow.ITask;

/**
 * Helfer des Seitenrahmens (Dialog-Standard, {@code webContent/layouts/app-page.xhtml}).
 *
 * <p>Der Zurueck-Pfeil loest das Dialog-Ereignis aus, dessen Name der Dialog als
 * {@code <ui:param name="backAction" value="close" />} uebergibt:
 * {@code action="#{mockAppPage.fire(backAction)}"}. Ein direkter Aufruf
 * {@code #{logic[backAction]}} funktioniert zur Laufzeit ebenso, der XHTML-Validator von
 * Axon Ivy kann ihn aber nicht pruefen und meldet ihn als Warnung.
 *
 * <p>Mit {@code <ui:param name="backLeavesTask" value="#{true}" />} verlaesst der Pfeil stattdessen
 * den Task, ohne ihn abzuschliessen: Der Task wird zurueckgesetzt (bleibt offen und kann wieder
 * gestartet werden) und der Benutzer landet in der Aufgabenliste. Ein Dialog-Ereignis mit
 * {@code HtmlDialogExit} wuerde den aufrufenden Prozess fortsetzen (30.11.2026).
 *
 * <p>Der Name kommt nur aus dem Template, nie aus einer Eingabe; trotzdem sind nur
 * Java-Bezeichner erlaubt, damit kein beliebiger EL-Ausdruck entstehen kann.
 */
@Named("mockAppPage")
@ApplicationScoped
public class AppPage {

  private static final Pattern EVENT_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

  /** Zurueck-Pfeil des Rahmens: Task verlassen oder Dialog-Ereignis ausloesen. */
  public void back(String event, Boolean leaveTask) throws IOException {
    if (Boolean.TRUE.equals(leaveTask)) {
      leaveTask();
    } else {
      fire(event);
    }
  }

  /**
   * Verlaesst den aktuellen Task ohne Abschluss: zuruecksetzen, damit er offen bleibt und wieder
   * gestartet werden kann, dann zur Aufgabenliste (Portal bzw. Workflow-Oberflaeche der Engine).
   */
  public void leaveTask() throws IOException {
    ITask task = Ivy.wfTask();
    if (task != null) {
      task.reset();
    }
    FacesContext.getCurrentInstance().getExternalContext().redirect(Ivy.html().taskListLink().getRelative());
  }

  /**
   * Loest {@code #{logic.<event>}} des aktuellen Dialogs aus. Ein Event-Start
   * (HtmlDialogEventStart, z. B. {@code close}) existiert nur als Methode mit
   * {@link ActionEvent}; deshalb wie JSF bei {@code actionListener} zuerst mit
   * ActionEvent aufrufen und nur sonst ohne Parameter (Method-Start ohne Parameter).
   */
  public void fire(String event) {
    if (event == null || !EVENT_NAME.matcher(event).matches()) {
      throw new IllegalArgumentException("Ungueltiger Name eines Dialog-Ereignisses: " + event);
    }
    FacesContext faces = FacesContext.getCurrentInstance();
    ELContext el = faces.getELContext();
    ExpressionFactory factory = faces.getApplication().getExpressionFactory();
    String expression = "#{logic." + event + "}";
    try {
      MethodExpression withEvent = factory.createMethodExpression(el, expression, Void.class,
          new Class<?>[] {ActionEvent.class});
      withEvent.invoke(el, new Object[] {new ActionEvent(faces.getViewRoot())});
    } catch (ELException noEventSignature) {
      if (!isMethodNotFound(noEventSignature)) {
        throw noEventSignature;
      }
      MethodExpression withoutEvent = factory.createMethodExpression(el, expression, Void.class,
          new Class<?>[0]);
      withoutEvent.invoke(el, new Object[0]);
    }
  }

  /** MethodNotFoundException kommt je nach EL-Resolver direkt oder in einer ELException verpackt. */
  private static boolean isMethodNotFound(Throwable error) {
    for (Throwable t = error; t != null; t = t.getCause()) {
      if (t instanceof MethodNotFoundException) {
        return true;
      }
    }
    return false;
  }
}
