package kitamura.idp.dto;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;

/**
 * Null safe reads of extracted values.
 *
 * <p>
 * Every field of an {@link InvoiceExtraction} is missing when natif.ai did not find it on the
 * document, so a chain like {@code result.extractions.vendor.name.value} blows up on the first
 * field that is not there. These helpers answer {@code null} instead, which is what an IvyScript
 * step or a mapping wants:
 * </p>
 *
 * <pre>
 * invoice.invoiceNumber = Extractions.text(extractions.number);
 * invoice.grossAmount = Extractions.number(extractions.grossAmount);
 * invoice.invoiceDate = Extractions.date(extractions.date);
 * invoice.supplier.name = Extractions.text(Extractions.party(extractions.vendor).name);
 * </pre>
 */
public final class Extractions {

  /** natif.ai renders every date in this format. */
  private static final String DATE_FORMAT = "yyyy-MM-dd";

  private Extractions() {}

  /**
   * @param extraction any text field, may be {@code null}
   * @return the value, or {@code null} when the field was not found
   */
  public static String text(TextExtraction extraction) {
    return extraction == null ? null : extraction.getValue();
  }

  /**
   * @param extraction any number field, may be {@code null}
   * @return the value, or {@code null} when the field was not found
   */
  public static Double number(NumberExtraction extraction) {
    return extraction == null ? null : extraction.getValue();
  }

  /**
   * Reads a date field, e.g. {@code invoice.date} or {@code invoice.due_date}.
   *
   * @param extraction the date field, may be {@code null}
   * @return the date, or {@code null} when the field was not found or holds no valid date
   */
  public static Date date(TextExtraction extraction) {
    String value = text(extraction);
    if (value == null || value.trim().isEmpty()) {
      return null;
    }
    try {
      return new SimpleDateFormat(DATE_FORMAT).parse(value.trim());
    } catch (ParseException e) {
      Ivy.log().warn("natif.ai answered '" + value + "', which is no " + DATE_FORMAT + " date", e);
      return null;
    }
  }

  /**
   * @param extraction any field, may be {@code null}
   * @return how sure natif.ai is, or {@code 0.0} when the field was not found
   */
  public static double confidence(Extraction extraction) {
    if (extraction == null || extraction.getConfidence() == null) {
      return 0.0;
    }
    return extraction.getConfidence();
  }

  /**
   * Whether a value can be taken over without a human look at it.
   *
   * @param extraction any field, may be {@code null}
   * @param minimumConfidence the confidence the value has to reach, e.g. {@code 0.9}
   * @return {@code true} when the field was found, no rule complained and it is sure enough
   */
  public static boolean isTrustworthy(Extraction extraction, double minimumConfidence) {
    return extraction != null && extraction.isTrustworthy(minimumConfidence);
  }

  /**
   * The value of the first entry of a repeating field, e.g. {@code invoice.order_numbers}.
   *
   * @param extractions the list, may be {@code null} or empty
   * @return the first value, or {@code null}
   */
  public static String firstText(List<? extends TextExtraction> extractions) {
    TextExtraction first = first(extractions);
    return first == null ? null : first.getValue();
  }

  /**
   * The first entry of a repeating field, e.g. {@code vendor.banking_information}.
   *
   * @param <T> type of the entries
   * @param values the list, may be {@code null} or empty
   * @return the first entry, or {@code null}
   */
  public static <T> T first(List<T> values) {
    return values == null || values.isEmpty() ? null : values.get(0);
  }

  /**
   * A party that is never {@code null}, so its fields can be read without another check.
   *
   * @param party {@code vendor} or {@code customer}, may be {@code null}
   * @return the party, or an empty one
   */
  public static Party party(Party party) {
    return party == null ? new Party() : party;
  }

  /**
   * An address that is never {@code null}.
   *
   * @param address the structured address of a party, may be {@code null}
   * @return the address, or an empty one
   */
  public static AddressExtraction address(AddressExtraction address) {
    return address == null ? new AddressExtraction() : address;
  }

  /**
   * The invoice fields of a result, never {@code null}, so a mapping step can read them without
   * checking whether the extraction part was returned at all.
   *
   * @param result the answer of a capturing or result call, may be {@code null}
   * @return the extractions, or an empty set of fields
   */
  public static InvoiceExtraction of(ProcessingResult result) {
    if (result == null || result.getExtractions() == null) {
      return new InvoiceExtraction();
    }
    return result.getExtractions();
  }
}
