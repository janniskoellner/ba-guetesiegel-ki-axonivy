package kitamura.idp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Per-call settings of a capturing or result request. Everything left unset falls back to the
 * {@link IdpConfig} of the client.
 *
 * <p>
 * Typical use:
 * </p>
 *
 * <pre>
 * ProcessingResult result = IdpClient.shared().capture(invoice,
 *     new ProcessingOptions().include(ResultField.EXTRACTIONS).waitForSeconds(60));
 * </pre>
 */
public class ProcessingOptions {

  private final Set<ResultField> include = new LinkedHashSet<>();
  private Integer waitForSeconds;
  private String language;

  /** Options that request the invoice fields only - the smallest useful answer. */
  public static ProcessingOptions extractionsOnly() {
    return new ProcessingOptions().include(ResultField.EXTRACTIONS);
  }

  /**
   * Limits the answer to the given parts. Calling it repeatedly adds to the selection; an empty
   * selection lets natif.ai return every available part.
   *
   * @param fields the parts to return
   * @return this instance
   */
  public ProcessingOptions include(ResultField... fields) {
    if (fields != null) {
      this.include.addAll(Arrays.asList(fields));
      this.include.remove(null);
    }
    return this;
  }

  /**
   * How long the API holds the request open waiting for the processing to finish. {@code 0} answers
   * immediately with a processing id, the API caps the value at
   * {@value IdpConfig#MAX_WAIT_FOR_SECONDS}.
   *
   * @param seconds the wait time
   * @return this instance
   */
  public ProcessingOptions waitForSeconds(int seconds) {
    this.waitForSeconds = seconds;
    return this;
  }

  /**
   * Language of the document, {@code de} or {@code en}. Only used by
   * {@link IdpClient#capture(java.io.File, ProcessingOptions)}.
   *
   * @param value the language code
   * @return this instance
   */
  public ProcessingOptions language(String value) {
    this.language = value;
    return this;
  }

  /** The selected parts, empty when the answer should hold everything. */
  public List<ResultField> getInclude() {
    return new ArrayList<>(include);
  }

  /** The wait time, or {@code null} to use the one of the configuration. */
  public Integer getWaitForSeconds() {
    return waitForSeconds;
  }

  /** The language, or {@code null} to use the one of the configuration. */
  public String getLanguage() {
    return language;
  }
}
