package kitamura.dealer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ch.ivyteam.ivy.environment.Ivy;

/**
 * The dealers of the EMEA network, and the one behind the signed in user.
 *
 * <p>
 * <b>PoC.</b> Two fixed dealers stand in for the dealer master data. They differ in the discount
 * they were granted, so signing in as the one or the other shows what the dealer portal is about:
 * every dealer sees their own prices and nobody else's. The user name of the sign in is what links
 * a session to a dealer.
 * </p>
 *
 * <p>
 * Replacing this class with a real lookup means replacing {@link #find(String)} - {@link #current()}
 * stays as it is, because who is signed in does not change with the source of the data.
 * </p>
 */
public final class DealerDirectory {

  private static final List<Dealer> DEALERS = directory();

  private DealerDirectory() {}

  /**
   * The dealer the signed in user works for.
   *
   * <p>
   * A dealer must never see the price list of another dealer, so the dealer is taken from the
   * session and never from anything the browser sent. An unknown user answers the first dealer of
   * the directory, which keeps the page reachable in the Designer without a dealer login.
   * </p>
   *
   * @return the dealer, never {@code null}
   */
  public static Dealer current() {
    Dealer dealer = find(Ivy.session().getSessionUserName());
    return dealer != null ? dealer : DEALERS.get(0);
  }

  /**
   * The dealer a user name belongs to.
   *
   * @param userName the name of the signed in user, may be {@code null}
   * @return the dealer, or {@code null} if no dealer belongs to that user
   */
  public static Dealer find(String userName) {
    if (userName == null || userName.trim().isEmpty()) {
      return null;
    }
    for (int i = 0; i < DEALERS.size(); i++) {
      if (userName.equalsIgnoreCase(USERS.get(i))) {
        return DEALERS.get(i);
      }
    }
    return null;
  }

  /**
   * Every dealer of the directory.
   *
   * @return the dealers, never {@code null}
   */
  public static List<Dealer> all() {
    return new ArrayList<>(DEALERS);
  }

  /**
   * The user names the dealers sign in with, in the order of {@link #DEALERS}. In a real setup this
   * link is an attribute of the user, not a list in the code.
   */
  private static final List<String> USERS = Arrays.asList("dealer", "dealer2");

  private static List<Dealer> directory() {
    return Arrays.asList(
        dealer("D-2001", "Alpine Machine Tools AG", "Switzerland", "EUR", 22.0, "2026-01", "01.01.2026"),
        dealer("D-2007", "Nordic Precision Systems AB", "Sweden", "EUR", 15.0, "2026-01", "01.01.2026"));
  }

  private static Dealer dealer(String number, String name, String country, String currency,
      double discountPercent, String priceListVersion, String priceListValidFrom) {
    Dealer dealer = new Dealer();
    dealer.setDealerNumber(number);
    dealer.setName(name);
    dealer.setCountry(country);
    dealer.setCurrency(currency);
    dealer.setDiscountPercent(discountPercent);
    dealer.setPriceListVersion(priceListVersion);
    dealer.setPriceListValidFrom(priceListValidFrom);
    return dealer;
  }
}
