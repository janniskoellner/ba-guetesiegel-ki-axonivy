package mock_invoice_process.bean;

import java.util.List;
import java.util.Map;

import ch.ivyteam.ivy.environment.Ivy;
import mock_invoice_process.model.SelectOption;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

/**
 * Feste Ablehnungsgruende je Pruefschritt fuer die Auswahlbox im Entscheidungspanel
 * (JourFixe 04.12.2026: Ablehnungsgrund Pflicht, Begruendung optional; die Gruende entsprechen
 * den Pruefpunkten, damit die E-Mail an den Lieferanten sauber formuliert ist).
 * Gespeichert wird der Code ({@code rejectionReason}); der Text kommt aus dem CMS
 * {@code /Labels/RejectionReason/<CODE>}. Keine Stammdaten, deshalb nicht in {@code MasterData}.
 */
@Named("mockAblehnungsgruende")
@ApplicationScoped
public class Ablehnungsgruende {

  private static final String CMS = "/Labels/RejectionReason/";

  private static final Map<String, List<String>> JE_SCHRITT = Map.of(
      "SachlichPruefen", List.of("DUPLICATE", "IBAN_MISMATCH", "MISSING_MANDATORY", "WRONG_RECIPIENT",
          "CALCULATION_ERROR", "NO_ORDER", "WRONG_PROJECT", "OTHER"),
      "PruefungFreistellung", List.of("NO_EXEMPTION", "OTHER"),
      "FachlichePruefung", List.of("MISSING_POSITIONS", "WRONG_PROJECT", "NOT_PERFORMED", "OTHER"),
      "ZweiteFachlichePruefung", List.of("MISSING_POSITIONS", "NOT_PERFORMED", "NO_EXEMPTION", "OTHER"));

  /** Auswahl fuer den Schritt (Name des Dialogs); unbekannter Schritt: nur "Sonstiges". */
  public List<SelectOption> fuer(String schritt) {
    List<SelectOption> optionen = ch.ivyteam.ivy.scripting.objects.List.create(SelectOption.class);
    for (String code : JE_SCHRITT.getOrDefault(schritt, List.of("OTHER"))) {
      SelectOption option = new SelectOption();
      option.setValue(code);
      option.setLabel(text(code));
      optionen.add(option);
    }
    return optionen;
  }

  /** Text zum Code, z. B. fuer Verlauf oder E-Mail; leerer Code ergibt einen leeren Text. */
  public static String text(String code) {
    return code == null || code.isBlank() ? "" : Ivy.cms().co(CMS + code);
  }
}
