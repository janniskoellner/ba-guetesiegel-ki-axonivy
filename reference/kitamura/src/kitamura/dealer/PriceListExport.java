package kitamura.dealer;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;

/**
 * Turns a price list into the file the dealer downloads.
 *
 * <p>
 * A CSV with a semicolon between the columns, which is what Excel opens without an import wizard in
 * the German and most other European locales. The file starts with a byte order mark so Excel reads
 * it as UTF-8 and does not garble the article texts.
 * </p>
 *
 * <p>
 * <b>PoC.</b> The file is written from the catalogue at the moment of the download. In the finished
 * system the price list is a document in DocuWare and the download hands out that archived original
 * - which is what makes it the same file everybody refers to.
 * </p>
 */
public final class PriceListExport {

  /** Excel opens a UTF-8 CSV correctly only when it starts with this mark. */
  private static final String BOM = "﻿";

  private static final String SEPARATOR = ";";
  private static final String NEW_LINE = "\r\n";

  private PriceListExport() {}

  /**
   * The price list of a dealer as a downloadable CSV file.
   *
   * @param entries the rows of the list, may be {@code null}
   * @param dealer the dealer the prices are for, may be {@code null}
   * @param document the version that is handed out, may be {@code null}
   * @return the file to stream to the browser, never {@code null}
   */
  public static StreamedContent csv(List<PriceListEntry> entries, Dealer dealer,
      PriceListDocument document) {
    byte[] content = (BOM + body(entries, dealer, document)).getBytes(StandardCharsets.UTF_8);
    String fileName = document != null && document.getFileName() != null
        ? document.getFileName()
        : "Kitamura-price-list.csv";
    return DefaultStreamedContent.builder()
        .name(fileName)
        .contentType("text/csv")
        .stream(() -> new ByteArrayInputStream(content))
        .build();
  }

  private static String body(List<PriceListEntry> entries, Dealer dealer,
      PriceListDocument document) {
    StringBuilder csv = new StringBuilder();
    // Who the list belongs to and which version it is, so a printed copy stays identifiable.
    csv.append(header(dealer, document));
    csv.append(columns());
    if (entries != null) {
      for (PriceListEntry entry : entries) {
        csv.append(row(entry, dealer));
      }
    }
    return csv.toString();
  }

  private static String header(Dealer dealer, PriceListDocument document) {
    StringBuilder header = new StringBuilder();
    header.append("Kitamura Machinery GmbH - dealer price list").append(NEW_LINE);
    if (dealer != null) {
      header.append("Dealer").append(SEPARATOR).append(text(dealer.getDealerNumber()))
          .append(SEPARATOR).append(text(dealer.getName())).append(NEW_LINE);
      header.append("Discount").append(SEPARATOR).append(number(dealer.getDiscountPercent()))
          .append(" %").append(NEW_LINE);
      header.append("Currency").append(SEPARATOR).append(text(dealer.getCurrency())).append(NEW_LINE);
    }
    if (document != null) {
      header.append("Version").append(SEPARATOR).append(text(document.getVersion())).append(NEW_LINE);
      header.append("Valid from").append(SEPARATOR).append(text(document.getValidFrom()));
      if (document.getValidTo() != null && !document.getValidTo().isEmpty()) {
        header.append(SEPARATOR).append("until").append(SEPARATOR).append(text(document.getValidTo()));
      }
      header.append(NEW_LINE);
    }
    return header.append(NEW_LINE).toString();
  }

  private static String columns() {
    return String.join(SEPARATOR, "Article no.", "Article", "Description", "Category", "Unit",
        "List price", "Discount %", "Net price", "Currency") + NEW_LINE;
  }

  private static String row(PriceListEntry entry, Dealer dealer) {
    return String.join(SEPARATOR,
        field(entry.getArticleNumber()),
        field(entry.getName()),
        field(entry.getDescription()),
        field(entry.getCategory()),
        field(entry.getUnit()),
        number(entry.getListPrice()),
        number(entry.getDiscountPercent()),
        number(entry.getNetPrice()),
        field(dealer != null ? dealer.getCurrency() : null)) + NEW_LINE;
  }

  /** A value the separator cannot break: quoted whenever it carries a semicolon or a quote. */
  private static String field(String value) {
    String text = text(value);
    if (text.contains(SEPARATOR) || text.contains("\"") || text.contains("\n")) {
      return "\"" + text.replace("\"", "\"\"") + "\"";
    }
    return text;
  }

  /** A number with a comma as the decimal mark, the way Excel expects it in this region. */
  private static String number(Double value) {
    if (value == null) {
      return "";
    }
    return String.format(Locale.GERMANY, "%.2f", value);
  }

  private static String text(String value) {
    return value == null ? "" : value;
  }
}
