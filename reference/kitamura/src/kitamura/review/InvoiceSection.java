package kitamura.review;

/**
 * The parts an incoming invoice is reviewed in. Each constant matches one accordion tab of the
 * InitialInvoiceReview dialog, so a finding can be shown right where the data it complains about is
 * edited.
 */
public final class InvoiceSection {

  /** Invoice number, dates, order reference, payment terms. */
  public static final String INVOICE = "invoice";

  /** Everything about the company that sent the invoice. */
  public static final String SUPPLIER = "supplier";

  /** Everything about the company the invoice is addressed to. */
  public static final String RECIPIENT = "recipient";

  /** The invoice lines. */
  public static final String ITEMS = "items";

  /** Net, tax and gross total of the invoice. */
  public static final String AMOUNTS = "amounts";

  private InvoiceSection() {}
}
