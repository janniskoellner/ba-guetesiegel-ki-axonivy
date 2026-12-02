package kitamura.dealer;

import java.util.ArrayList;
import java.util.List;

/**
 * The price list versions a dealer may fetch: the one in force today and the ones it replaced.
 *
 * <p>
 * <b>PoC.</b> Three fixed versions per dealer. In the finished system this list is the result of a
 * DocuWare search on the file cabinet - one document per dealer and version, indexed by dealer
 * number - and the download hands out the archived original instead of a file built on the fly.
 * Replacing this class means replacing {@link #of(Dealer)} and the download script of the dialog.
 * </p>
 */
public final class PriceListDocuments {

  private PriceListDocuments() {}

  /**
   * The price list versions of one dealer, the current one first.
   *
   * @param dealer the dealer whose lists are asked for, may be {@code null}
   * @return the versions, never {@code null}
   */
  public static List<PriceListDocument> of(Dealer dealer) {
    List<PriceListDocument> documents = new ArrayList<>();
    if (dealer == null) {
      return documents;
    }
    documents.add(document(dealer, dealer.getPriceListVersion(), dealer.getPriceListValidFrom(), "", true));
    documents.add(document(dealer, "2025-07", "01.07.2025", "31.12.2025", false));
    documents.add(document(dealer, "2025-01", "01.01.2025", "30.06.2025", false));
    return documents;
  }

  /**
   * The version that is in force today.
   *
   * @param dealer the dealer whose list is asked for, may be {@code null}
   * @return the current version, or {@code null} if the dealer has none
   */
  public static PriceListDocument current(Dealer dealer) {
    for (PriceListDocument document : of(dealer)) {
      if (Boolean.TRUE.equals(document.getCurrent())) {
        return document;
      }
    }
    return null;
  }

  private static PriceListDocument document(Dealer dealer, String version, String validFrom,
      String validTo, boolean current) {
    PriceListDocument document = new PriceListDocument();
    document.setVersion(version);
    document.setValidFrom(validFrom);
    document.setValidTo(validTo);
    document.setFileName("Kitamura-price-list-" + version + "-" + dealer.getDealerNumber() + ".csv");
    document.setCurrent(current);
    return document;
  }
}
