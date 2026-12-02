package kitamura.dealer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * What a single dealer pays: the list price of the catalogue less the discount that dealer was
 * granted.
 *
 * <p>
 * This is the one place a price is worked out. The price list shows the list price, the discount and
 * the net price side by side; the order dialog only ever sees the net price. Both go through here,
 * so a dealer cannot be shown one price and charged another.
 * </p>
 *
 * <p>
 * <b>PoC.</b> One discount per dealer over the whole catalogue. Real dealer agreements grant
 * different discounts per article group - that is a second lookup in
 * {@link #netPrice(Double, Dealer)} and changes nothing around it.
 * </p>
 */
public final class DealerPricing {

  private DealerPricing() {}

  /**
   * The price one unit costs this dealer.
   *
   * @param listPrice the price of the catalogue, may be {@code null}
   * @param dealer the dealer the price is for, may be {@code null} for no discount
   * @return the net price rounded to cents, or {@code null} if there is no list price
   */
  public static Double netPrice(Double listPrice, Dealer dealer) {
    if (listPrice == null) {
      return null;
    }
    BigDecimal net = BigDecimal.valueOf(listPrice)
        .multiply(BigDecimal.ONE.subtract(discountRate(dealer)))
        .setScale(2, RoundingMode.HALF_UP);
    return net.doubleValue();
  }

  /**
   * The rows of the price list: every article with its list price, the discount and what it costs
   * this dealer.
   *
   * @param articles the articles to price, may be {@code null}
   * @param dealer the dealer the list is for, may be {@code null} for no discount
   * @return the rows, never {@code null}
   */
  public static List<PriceListEntry> entries(List<Article> articles, Dealer dealer) {
    List<PriceListEntry> entries = new ArrayList<>();
    if (articles == null) {
      return entries;
    }
    for (Article article : articles) {
      entries.add(entry(article, dealer));
    }
    return entries;
  }

  /**
   * The same articles, but priced for this dealer instead of priced from the list.
   *
   * <p>
   * The article search of the order dialog runs its result through here, so the dealer picks
   * positions at the price of their own price list. The originals of the catalogue stay untouched.
   * </p>
   *
   * @param articles the articles of the catalogue, may be {@code null}
   * @param dealer the dealer that is ordering, may be {@code null} for no discount
   * @return copies carrying the net price, never {@code null}
   */
  public static List<Article> discounted(List<Article> articles, Dealer dealer) {
    List<Article> priced = new ArrayList<>();
    if (articles == null) {
      return priced;
    }
    for (Article article : articles) {
      priced.add(discounted(article, dealer));
    }
    return priced;
  }

  /**
   * The same article, priced for this dealer.
   *
   * @param article the article of the catalogue, may be {@code null}
   * @param dealer the dealer that is ordering, may be {@code null} for no discount
   * @return a copy carrying the net price, or {@code null} if there is no article
   */
  public static Article discounted(Article article, Dealer dealer) {
    if (article == null) {
      return null;
    }
    Article priced = new Article();
    priced.setArticleNumber(article.getArticleNumber());
    priced.setName(article.getName());
    priced.setDescription(article.getDescription());
    priced.setCategory(article.getCategory());
    priced.setUnit(article.getUnit());
    priced.setUnitPrice(netPrice(article.getUnitPrice(), dealer));
    return priced;
  }

  private static PriceListEntry entry(Article article, Dealer dealer) {
    PriceListEntry entry = new PriceListEntry();
    entry.setArticleNumber(article.getArticleNumber());
    entry.setName(article.getName());
    entry.setDescription(article.getDescription());
    entry.setCategory(article.getCategory());
    entry.setUnit(article.getUnit());
    entry.setListPrice(article.getUnitPrice());
    entry.setDiscountPercent(discountPercent(dealer));
    entry.setNetPrice(netPrice(article.getUnitPrice(), dealer));
    return entry;
  }

  private static double discountPercent(Dealer dealer) {
    if (dealer == null || dealer.getDiscountPercent() == null) {
      return 0.0;
    }
    return dealer.getDiscountPercent();
  }

  private static BigDecimal discountRate(Dealer dealer) {
    return BigDecimal.valueOf(discountPercent(dealer)).divide(BigDecimal.valueOf(100));
  }
}
