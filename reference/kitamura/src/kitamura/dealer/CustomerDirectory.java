package kitamura.dealer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The customers a dealer may order for.
 *
 * <p>
 * <b>PoC.</b> Five fixed customers stand in for the customer master data of the ERP. A dealer sells
 * to their own customers and orders at Kitamura for one of them, so the order carries the customer
 * it is meant for and the delivery address it goes to. Replacing this class with a real lookup - one
 * that answers only the customers of the signed in dealer - means replacing {@link #all()} and
 * {@link #find(String)}.
 * </p>
 */
public final class CustomerDirectory {

  private static final List<Customer> CUSTOMERS = directory();

  private CustomerDirectory() {}

  /**
   * Answers every customer, in the order they are offered in the dialog.
   *
   * @return the customers, never {@code null}
   */
  public static List<Customer> all() {
    return new ArrayList<>(CUSTOMERS);
  }

  /**
   * Answers the customer with that number.
   *
   * @param customerNumber the number picked in the order dialog, may be {@code null} or blank
   * @return the customer, or {@code null} if there is none with that number
   */
  public static Customer find(String customerNumber) {
    if (customerNumber == null || customerNumber.trim().isEmpty()) {
      return null;
    }
    for (Customer customer : CUSTOMERS) {
      if (customerNumber.equals(customer.getCustomerNumber())) {
        return customer;
      }
    }
    return null;
  }

  private static List<Customer> directory() {
    return Arrays.asList(
        customer("C-1001", "Muster Maschinenbau GmbH", "Industriestrasse 12", "8005 Zurich"),
        customer("C-1002", "Feinmechanik Weber AG", "Werkstrasse 5", "3008 Bern"),
        customer("C-1003", "Praezision Sued GmbH", "Am Steinbruch 44", "79100 Freiburg"),
        customer("C-1004", "Alpine Tooling AG", "Bahnhofplatz 2", "6300 Zug"),
        customer("C-1005", "Nordwerk Zerspanung GmbH", "Hafenweg 18", "20457 Hamburg"));
  }

  private static Customer customer(String number, String name, String street, String city) {
    Customer customer = new Customer();
    customer.setCustomerNumber(number);
    customer.setName(name);
    customer.setStreet(street);
    customer.setCity(city);
    return customer;
  }
}
