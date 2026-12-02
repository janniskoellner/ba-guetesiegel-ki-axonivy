package kitamura.review;

import java.io.Serializable;

/**
 * One remark about the invoice the reviewer is looking at - a wrong sum, a supplier nobody knows, a
 * missing IBAN.
 *
 * <p>
 * A finding carries an already translated {@link #getMessage() message}: it is produced by
 * {@link InvoiceValidator} out of the CMS and only rendered by the dialog, which keeps the XHTML free
 * of validation knowledge.
 * </p>
 *
 * <p>
 * {@link #getSection() section} is the part of the invoice the finding belongs to. The review dialog
 * groups its accordion by exactly these keys, see the constants in {@link InvoiceSection}.
 * </p>
 */
public class ValidationFinding implements Serializable {

  private static final long serialVersionUID = 1L;

  private final FindingSeverity severity;
  private final String section;
  private final String message;

  public ValidationFinding(FindingSeverity severity, String section, String message) {
    this.severity = severity;
    this.section = section;
    this.message = message;
  }

  public FindingSeverity getSeverity() {
    return severity;
  }

  /** Part of the invoice this finding belongs to, one of the {@link InvoiceSection} constants. */
  public String getSection() {
    return section;
  }

  /** Ready to display text, already taken from the CMS. */
  public String getMessage() {
    return message;
  }

  public boolean isError() {
    return severity == FindingSeverity.ERROR;
  }

  @Override
  public String toString() {
    return "ValidationFinding[" + severity + ", " + section + ": " + message + "]";
  }
}
