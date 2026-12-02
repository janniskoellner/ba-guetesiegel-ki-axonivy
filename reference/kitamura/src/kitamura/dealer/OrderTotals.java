package kitamura.dealer;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Works out what an order costs.
 *
 * <p>
 * The dealer picks articles and changes quantities; every other amount in the dialog is calculated
 * here, so that the position table and the order total can never disagree with each other. The
 * arithmetic runs over {@link BigDecimal} and rounds to cents, otherwise a price like 74.90 times
 * three would show up as 224.70000000000002.
 * </p>
 */
public final class OrderTotals {

  private OrderTotals() {}

  /**
   * Writes the sum of every position and the total of the order.
   *
   * <p>
   * A position without a price or without a quantity counts as zero rather than being left out - the
   * dealer sees it in the table and would wonder where its line went.
   * </p>
   *
   * @param order the order to work out, {@code null} is ignored
   */
  public static void recalculate(Order order) {
    if (order == null) {
      return;
    }
    BigDecimal total = BigDecimal.ZERO;
    if (order.getItems() != null) {
      for (OrderItem item : order.getItems()) {
        BigDecimal line = lineTotal(item);
        item.setTotalPrice(line.doubleValue());
        total = total.add(line);
      }
    }
    order.setTotalAmount(total.doubleValue());
  }

  private static BigDecimal lineTotal(OrderItem item) {
    if (item.getUnitPrice() == null || item.getQuantity() == null) {
      return BigDecimal.ZERO;
    }
    return BigDecimal.valueOf(item.getUnitPrice())
        .multiply(BigDecimal.valueOf(item.getQuantity()))
        .setScale(2, RoundingMode.HALF_UP);
  }
}
