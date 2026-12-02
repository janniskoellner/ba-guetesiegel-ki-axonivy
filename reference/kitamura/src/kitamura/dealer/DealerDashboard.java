package kitamura.dealer;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import ch.ivyteam.ivy.environment.Ivy;

/**
 * The figures the dealer dashboard shows: what the dealer ordered, what they claimed under warranty,
 * which machines they have standing at customers and what Kitamura has to say to them.
 *
 * <p>
 * <b>PoC.</b> Everything in this class is made up, but it is made up <em>per dealer</em> and it stays
 * the same from one call to the next: the random numbers are seeded with the dealer number, so
 * signing in as one dealer or the other shows two different companies rather than two shuffles of the
 * same one, and a page reload does not move the figures around. Prices run through
 * {@link DealerPricing}, so the amounts on the dashboard are the amounts of the dealer's own price
 * list.
 * </p>
 *
 * <p>
 * In the finished system the orders come out of Sage, the machines out of the machine file and the
 * claims out of their own process. Replacing this class means replacing the five public lookups -
 * nothing above it knows where the numbers come from.
 * </p>
 */
public final class DealerDashboard {

  /** The periods the dashboard can be narrowed down to. */
  public static final String PERIOD_30_DAYS = "T30";
  public static final String PERIOD_3_MONTHS = "M3";
  public static final String PERIOD_6_MONTHS = "M6";
  public static final String PERIOD_12_MONTHS = "M12";

  /** How far back the made up history reaches. Nothing older than this is ever answered. */
  private static final int HISTORY_MONTHS = 12;

  /** A service that falls due within this many days is worth showing on the dashboard. */
  private static final int SERVICE_HORIZON_DAYS = 60;

  private static final String CMS = "/DealerPortal/Dashboard/";

  /**
   * How a day is written on the dashboard. Ivy replaces the standard JSF date converter and its own
   * one does not know {@code java.time}, so every date the dialog shows is put into words here.
   */
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  // --- order status ------------------------------------------------------------------------------

  public static final String ORDER_SUBMITTED = "submitted";
  public static final String ORDER_CONFIRMED = "confirmed";
  public static final String ORDER_SHIPPED = "shipped";
  public static final String ORDER_DELIVERED = "delivered";

  /** The order statuses in the order an order runs through them - the axis of the status chart. */
  public static final List<String> ORDER_STATUSES =
      Arrays.asList(ORDER_SUBMITTED, ORDER_CONFIRMED, ORDER_SHIPPED, ORDER_DELIVERED);

  // --- claim status ------------------------------------------------------------------------------

  public static final String CLAIM_REPORTED = "reported";
  public static final String CLAIM_IN_REVIEW = "inReview";
  public static final String CLAIM_PARTS_SENT = "partsSent";
  public static final String CLAIM_CLOSED = "closed";

  /** The claim statuses in the order a claim runs through them. */
  public static final List<String> CLAIM_STATUSES =
      Arrays.asList(CLAIM_REPORTED, CLAIM_IN_REVIEW, CLAIM_PARTS_SENT, CLAIM_CLOSED);

  private DealerDashboard() {}

  // --- orders ------------------------------------------------------------------------------------

  /**
   * Every order of the dealer that the dashboard knows about, the newest one first.
   *
   * @param dealer the dealer the orders belong to, may be {@code null}
   * @return the orders of the last {@value #HISTORY_MONTHS} months, never {@code null}
   */
  public static List<DashboardOrder> orders(Dealer dealer) {
    List<DashboardOrder> orders = new ArrayList<>();
    if (dealer == null) {
      return orders;
    }
    LocalDate today = LocalDate.now();
    LocalDate oldest = today.minusMonths(HISTORY_MONTHS);
    Random random = seeded(dealer, "orders");
    List<Article> articles = ArticleCatalog.search(null, null);
    List<Customer> customers = CustomerDirectory.all();
    int number = 1000 + random.nextInt(400);

    // Month by month, so every month of the volume chart is filled and the busier months of a
    // machine tool year (spring and autumn) stand out from the quiet ones.
    for (LocalDate month = oldest.withDayOfMonth(1); !month.isAfter(today); month = month.plusMonths(1)) {
      int count = ordersInMonth(month, random);
      for (int i = 0; i < count; i++) {
        LocalDate placed = dayIn(month, random, today, oldest);
        if (placed == null) {
          continue;
        }
        number += 1 + random.nextInt(3);
        orders.add(order(dealer, "SO-" + number, placed, customers, articles, random, today));
      }
    }
    orders.sort(Comparator.comparing(DashboardOrder::getOrderDate).reversed());
    return orders;
  }

  /**
   * The orders the dealer placed inside a period.
   *
   * @param dealer the dealer the orders belong to, may be {@code null}
   * @param period one of the {@code PERIOD_*} constants, may be {@code null} for twelve months
   * @return the orders, newest first, never {@code null}
   */
  public static List<DashboardOrder> orders(Dealer dealer, String period) {
    return between(orders(dealer), from(period), LocalDate.now());
  }

  /**
   * The orders of a period out of an already read history.
   *
   * @param orders the whole history, may be {@code null}
   * @param from the first day that still counts, may be {@code null} for no lower bound
   * @param to the last day that still counts, may be {@code null} for no upper bound
   * @return the orders in between, never {@code null}
   */
  public static List<DashboardOrder> between(List<DashboardOrder> orders, LocalDate from, LocalDate to) {
    List<DashboardOrder> hits = new ArrayList<>();
    if (orders == null) {
      return hits;
    }
    for (DashboardOrder order : orders) {
      LocalDate date = order.getOrderDate();
      if (date == null || (from != null && date.isBefore(from)) || (to != null && date.isAfter(to))) {
        continue;
      }
      hits.add(order);
    }
    return hits;
  }

  // --- summary -----------------------------------------------------------------------------------

  /**
   * The figures of the tiles at the top of the dashboard.
   *
   * <p>
   * The order figures are the ones of the chosen period, the machine and claim figures are not: how
   * many machines a dealer has standing at customers does not become a different number because the
   * dealer looks at the last 30 days instead of the last year.
   * </p>
   *
   * @param dealer the dealer the figures are for, may be {@code null}
   * @param period one of the {@code PERIOD_*} constants, may be {@code null} for twelve months
   * @return the summary, never {@code null}
   */
  public static DashboardSummary summary(Dealer dealer, String period) {
    DashboardSummary summary = new DashboardSummary();
    summary.setCurrency(dealer != null ? dealer.getCurrency() : "EUR");
    summary.setOpenOrders(0);
    summary.setOrderCount(0);
    summary.setOrderVolume(0.0);
    summary.setOrderVolumeTrendPercent(0.0);
    summary.setAverageOrderValue(0.0);
    summary.setAverageDeliveryDays(0.0);
    summary.setOpenClaims(0);
    summary.setClaimCount(0);
    summary.setInstalledMachines(0);
    summary.setMachinesInWarranty(0);
    summary.setServicesDue(0);
    if (dealer == null) {
      return summary;
    }

    LocalDate today = LocalDate.now();
    LocalDate from = from(period);
    List<DashboardOrder> history = orders(dealer);
    List<DashboardOrder> current = between(history, from, today);

    // The period before this one, of the same length, is what "up" and "down" on the tile mean.
    long days = ChronoUnit.DAYS.between(from, today);
    List<DashboardOrder> previous = between(history, from.minusDays(days), from.minusDays(1));

    double volume = volume(current);
    double previousVolume = volume(previous);
    summary.setOrderCount(current.size());
    summary.setOrderVolume(round(volume));
    summary.setOrderVolumeTrendPercent(trend(volume, previousVolume));
    summary.setAverageOrderValue(current.isEmpty() ? 0.0 : round(volume / current.size()));
    summary.setAverageDeliveryDays(averageDeliveryDays(current));

    // Open orders are counted over the whole history: an order placed four months ago that has not
    // arrived yet is exactly the one the dealer wants to see, whatever period is selected.
    int open = 0;
    for (DashboardOrder order : history) {
      if (!Boolean.TRUE.equals(order.getDelivered())) {
        open++;
      }
    }
    summary.setOpenOrders(open);

    List<DashboardClaim> claims = claims(dealer);
    int openClaims = 0;
    for (DashboardClaim claim : claims) {
      if (Boolean.TRUE.equals(claim.getOpen())) {
        openClaims++;
      }
    }
    summary.setClaimCount(claims.size());
    summary.setOpenClaims(openClaims);

    List<DashboardMachine> machines = machines(dealer);
    int inWarranty = 0;
    int servicesDue = 0;
    for (DashboardMachine machine : machines) {
      if (Boolean.TRUE.equals(machine.getInWarranty())) {
        inWarranty++;
      }
      if (machine.getDaysToService() != null && machine.getDaysToService() <= SERVICE_HORIZON_DAYS) {
        servicesDue++;
      }
    }
    summary.setInstalledMachines(machines.size());
    summary.setMachinesInWarranty(inWarranty);
    summary.setServicesDue(servicesDue);
    return summary;
  }

  // --- warranty claims ---------------------------------------------------------------------------

  /**
   * The warranty claims of the dealer, the newest one first.
   *
   * @param dealer the dealer the claims belong to, may be {@code null}
   * @return the claims, never {@code null}
   */
  public static List<DashboardClaim> claims(Dealer dealer) {
    List<DashboardClaim> claims = new ArrayList<>();
    if (dealer == null) {
      return claims;
    }
    LocalDate today = LocalDate.now();
    Random random = seeded(dealer, "claims");
    List<DashboardMachine> machines = machines(dealer);
    if (machines.isEmpty()) {
      return claims;
    }
    int count = 5 + random.nextInt(4);
    int number = 100 + random.nextInt(80);
    for (int i = 0; i < count; i++) {
      number += 1 + random.nextInt(4);
      DashboardMachine machine = machines.get(random.nextInt(machines.size()));
      LocalDate reported = today.minusDays(3 + random.nextInt(260));
      String status = claimStatus(ChronoUnit.DAYS.between(reported, today), random);

      DashboardClaim claim = new DashboardClaim();
      claim.setClaimNumber("WC-" + number);
      claim.setReportedOn(reported);
      claim.setReportedOnText(day(reported));
      claim.setSerialNumber(machine.getSerialNumber());
      claim.setMachineModel(machine.getModel());
      claim.setCustomerName(machine.getCustomerName());
      claim.setSubject(CLAIM_SUBJECTS.get(random.nextInt(CLAIM_SUBJECTS.size())));
      claim.setStatus(status);
      claim.setStatusLabel(claimStatusLabel(status));
      claim.setStatusSeverity(claimStatusSeverity(status));
      claim.setAgeDays((int) ChronoUnit.DAYS.between(reported, today));
      claim.setOpen(!CLAIM_CLOSED.equals(status));
      claims.add(claim);
    }
    claims.sort(Comparator.comparing(DashboardClaim::getReportedOn).reversed());
    return claims;
  }

  // --- installed machines ------------------------------------------------------------------------

  /**
   * The machines of the installed base, the one whose service is most pressing first.
   *
   * <p>
   * The rows come out of {@link MachineRegistry} - the same machine file the service ticket is
   * written against - so a serial number the dealer reads here is a serial number they can report a
   * fault on. Nothing is invented at this point; only the service date is worked out, because the
   * machine file does not carry one yet.
   * </p>
   *
   * <p>
   * <b>PoC.</b> The registry is not split per dealer, and neither is this list: every dealer sees
   * the whole installed base of the network. A real setup links a machine to the dealer that
   * installed it, and this method would filter on that link - the rest of the dashboard stays as it
   * is.
   * </p>
   *
   * @param dealer the dealer the machines are shown to, may be {@code null}
   * @return the machines, never {@code null}
   */
  public static List<DashboardMachine> machines(Dealer dealer) {
    List<DashboardMachine> machines = new ArrayList<>();
    if (dealer == null) {
      return machines;
    }
    LocalDate today = LocalDate.now();
    for (Machine machine : MachineRegistry.all()) {
      machines.add(row(machine, today));
    }
    machines.sort(Comparator.comparing(DashboardMachine::getDaysToService));
    return machines;
  }

  /** One line of the machine table, out of one machine file. */
  private static DashboardMachine row(Machine machine, LocalDate today) {
    LocalDate nextService = nextServiceOn(machine.getInstalledOn(), today);
    int daysToService = nextService == null
        ? Integer.MAX_VALUE
        : (int) ChronoUnit.DAYS.between(today, nextService);

    Customer customer = CustomerDirectory.find(machine.getCustomerNumber());

    DashboardMachine row = new DashboardMachine();
    row.setSerialNumber(machine.getSerialNumber());
    row.setModel(machine.getModel());
    row.setLocation(machine.getLocation());
    row.setCustomerName(customer != null ? customer.getName() : machine.getCustomerNumber());
    row.setInstalledOn(machine.getInstalledOn());
    row.setInstalledOnText(day(machine.getInstalledOn()));
    row.setWarrantyUntil(machine.getWarrantyUntil());
    row.setWarrantyUntilText(day(machine.getWarrantyUntil()));
    row.setInWarranty(MachineRegistry.underWarranty(machine));
    row.setNextServiceOn(nextService);
    row.setNextServiceOnText(day(nextService));
    row.setDaysToService(daysToService);
    row.setServiceLabel(serviceLabel(daysToService));
    row.setServiceSeverity(serviceSeverity(daysToService));
    return row;
  }

  /**
   * When the next service of a machine falls due.
   *
   * <p>
   * A machining centre is serviced once a year. Counting the yearly dates forward from the handover
   * and stopping a few weeks into the past is what leaves a machine standing as overdue instead of
   * quietly moving its date to next year - the overdue ones are the rows the dealer has to act on.
   * </p>
   */
  private static LocalDate nextServiceOn(LocalDate installedOn, LocalDate today) {
    if (installedOn == null) {
      return null;
    }
    LocalDate service = installedOn.plusYears(1);
    while (service.isBefore(today.minusDays(45))) {
      service = service.plusYears(1);
    }
    return service;
  }

  // --- notices -----------------------------------------------------------------------------------

  /**
   * What Kitamura has to say to its dealers, the newest notice first.
   *
   * <p>
   * The dates are worked out from today, so the notices never read as stale in a demo that is shown
   * months after it was built.
   * </p>
   *
   * @param dealer the dealer the notices are shown to, may be {@code null}
   * @return the notices, never {@code null}
   */
  public static List<DashboardNotice> notices(Dealer dealer) {
    LocalDate today = LocalDate.now();
    List<DashboardNotice> notices = new ArrayList<>();
    notices.add(notice(today.minusDays(4), "PriceList", "si-common-file-text",
        dealer != null ? dealer.getPriceListVersion() : ""));
    notices.add(notice(today.minusDays(12), "Product", "si-cog", ""));
    notices.add(notice(today.minusDays(23), "Service", "si-tools-wench", ""));
    notices.add(notice(today.minusDays(38), "Training", "si-graph-statistics-coffee", ""));
    return notices;
  }

  // --- periods -----------------------------------------------------------------------------------

  /**
   * The first day that still counts for a period.
   *
   * @param period one of the {@code PERIOD_*} constants, may be {@code null} for twelve months
   * @return the day, never {@code null}
   */
  public static LocalDate from(String period) {
    LocalDate today = LocalDate.now();
    if (PERIOD_30_DAYS.equals(period)) {
      return today.minusDays(30);
    }
    if (PERIOD_3_MONTHS.equals(period)) {
      return today.minusMonths(3);
    }
    if (PERIOD_6_MONTHS.equals(period)) {
      return today.minusMonths(6);
    }
    return today.minusMonths(HISTORY_MONTHS);
  }

  /**
   * How many months of the volume chart a period covers. Thirty days are drawn as three months, so
   * the chart keeps a shape the dealer can read instead of collapsing to a single bar.
   *
   * @param period one of the {@code PERIOD_*} constants, may be {@code null} for twelve months
   * @return the number of months, at least three
   */
  public static int chartMonths(String period) {
    if (PERIOD_30_DAYS.equals(period) || PERIOD_3_MONTHS.equals(period)) {
      return 3;
    }
    if (PERIOD_6_MONTHS.equals(period)) {
      return 6;
    }
    return HISTORY_MONTHS;
  }

  // --- how one order is made up ------------------------------------------------------------------

  private static DashboardOrder order(Dealer dealer, String number, LocalDate placed,
      List<Customer> customers, List<Article> articles, Random random, LocalDate today) {
    int positions = 1 + random.nextInt(6);
    double amount = 0.0;
    String category = null;
    for (int i = 0; i < positions; i++) {
      Article article = articles.get(random.nextInt(articles.size()));
      if (category == null) {
        category = article.getCategory();
      }
      Double net = DealerPricing.netPrice(article.getUnitPrice(), dealer);
      amount += (net != null ? net : 0.0) * (1 + random.nextInt(4));
    }

    // Spare parts leave Kitamura within a fortnight or so; the exact day is what the dealer is
    // told when the order is confirmed.
    int leadDays = 7 + random.nextInt(15);
    LocalDate delivery = placed.plusDays(leadDays);
    boolean delivered = !delivery.isAfter(today);
    String status = orderStatus(placed, delivery, today);

    DashboardOrder order = new DashboardOrder();
    order.setOrderNumber(number);
    order.setOrderDate(placed);
    order.setOrderDateText(day(placed));
    order.setCustomerName(customers.get(random.nextInt(customers.size())).getName());
    order.setCategory(category);
    order.setPositions(positions);
    order.setAmount(round(amount));
    order.setStatus(status);
    order.setStatusLabel(orderStatusLabel(status));
    order.setStatusSeverity(orderStatusSeverity(status));
    order.setDeliveryDate(delivery);
    order.setDeliveryDateText(day(delivery));
    order.setDelivered(delivered);
    return order;
  }

  private static String orderStatus(LocalDate placed, LocalDate delivery, LocalDate today) {
    if (!delivery.isAfter(today)) {
      return ORDER_DELIVERED;
    }
    long since = ChronoUnit.DAYS.between(placed, today);
    if (since >= 7) {
      return ORDER_SHIPPED;
    }
    if (since >= 2) {
      return ORDER_CONFIRMED;
    }
    return ORDER_SUBMITTED;
  }

  private static String claimStatus(long ageDays, Random random) {
    if (ageDays > 120) {
      return CLAIM_CLOSED;
    }
    if (ageDays > 45) {
      return random.nextInt(4) == 0 ? CLAIM_PARTS_SENT : CLAIM_CLOSED;
    }
    if (ageDays > 14) {
      return random.nextInt(2) == 0 ? CLAIM_PARTS_SENT : CLAIM_IN_REVIEW;
    }
    return random.nextInt(3) == 0 ? CLAIM_IN_REVIEW : CLAIM_REPORTED;
  }

  // --- labels and severities ---------------------------------------------------------------------

  /**
   * The status of an order in the language of the portal.
   *
   * @param status one of the {@code ORDER_*} constants, may be {@code null}
   * @return the text, never {@code null}
   */
  public static String orderStatusLabel(String status) {
    return status == null ? "" : Ivy.cms().co(CMS + "OrderStatus/" + capitalize(status));
  }

  /**
   * The severity the tag of an order status is drawn in.
   *
   * @param status one of the {@code ORDER_*} constants, may be {@code null}
   * @return one of info, warning, success or danger
   */
  public static String orderStatusSeverity(String status) {
    if (ORDER_DELIVERED.equals(status)) {
      return "success";
    }
    if (ORDER_SHIPPED.equals(status)) {
      return "info";
    }
    if (ORDER_CONFIRMED.equals(status)) {
      return "warning";
    }
    return "secondary";
  }

  /**
   * The status of a warranty claim in the language of the portal.
   *
   * @param status one of the {@code CLAIM_*} constants, may be {@code null}
   * @return the text, never {@code null}
   */
  public static String claimStatusLabel(String status) {
    return status == null ? "" : Ivy.cms().co(CMS + "ClaimStatus/" + capitalize(status));
  }

  /**
   * The severity the tag of a claim status is drawn in.
   *
   * @param status one of the {@code CLAIM_*} constants, may be {@code null}
   * @return one of info, warning, success or danger
   */
  public static String claimStatusSeverity(String status) {
    if (CLAIM_CLOSED.equals(status)) {
      return "success";
    }
    if (CLAIM_PARTS_SENT.equals(status)) {
      return "info";
    }
    if (CLAIM_IN_REVIEW.equals(status)) {
      return "warning";
    }
    return "danger";
  }

  private static String serviceLabel(int daysToService) {
    if (daysToService < 0) {
      return Ivy.cms().co(CMS + "Machines/ServiceOverdue",
          Arrays.asList((Object) String.valueOf(-daysToService)));
    }
    if (daysToService <= SERVICE_HORIZON_DAYS) {
      return Ivy.cms().co(CMS + "Machines/ServiceDue",
          Arrays.asList((Object) String.valueOf(daysToService)));
    }
    return Ivy.cms().co(CMS + "Machines/ServicePlanned");
  }

  private static String serviceSeverity(int daysToService) {
    if (daysToService < 0) {
      return "danger";
    }
    if (daysToService <= SERVICE_HORIZON_DAYS) {
      return "warning";
    }
    return "secondary";
  }

  private static DashboardNotice notice(LocalDate published, String key, String icon, String param) {
    DashboardNotice notice = new DashboardNotice();
    notice.setPublishedOn(published);
    notice.setPublishedOnText(day(published));
    notice.setIcon(icon);
    notice.setCategory(Ivy.cms().co(CMS + "Notices/" + key + "/Category"));
    notice.setTitle(Ivy.cms().co(CMS + "Notices/" + key + "/Title"));
    notice.setText(Ivy.cms().co(CMS + "Notices/" + key + "/Text", Arrays.asList((Object) param)));
    return notice;
  }

  // --- arithmetic ----------------------------------------------------------------------------------

  /**
   * What a list of orders adds up to.
   *
   * @param orders the orders to add up, may be {@code null}
   * @return the sum, never negative
   */
  public static double volume(List<DashboardOrder> orders) {
    double sum = 0.0;
    if (orders == null) {
      return sum;
    }
    for (DashboardOrder order : orders) {
      if (order.getAmount() != null) {
        sum += order.getAmount();
      }
    }
    return sum;
  }

  private static double averageDeliveryDays(List<DashboardOrder> orders) {
    long days = 0;
    int delivered = 0;
    for (DashboardOrder order : orders) {
      if (!Boolean.TRUE.equals(order.getDelivered())
          || order.getOrderDate() == null || order.getDeliveryDate() == null) {
        continue;
      }
      days += ChronoUnit.DAYS.between(order.getOrderDate(), order.getDeliveryDate());
      delivered++;
    }
    return delivered == 0 ? 0.0 : Math.round(days * 10.0 / delivered) / 10.0;
  }

  private static double trend(double current, double previous) {
    if (previous <= 0.0) {
      return current > 0.0 ? 100.0 : 0.0;
    }
    return Math.round((current - previous) / previous * 1000.0) / 10.0;
  }

  private static double round(double value) {
    return Math.round(value * 100.0) / 100.0;
  }

  /** A day the way the dashboard writes it. */
  private static String day(LocalDate date) {
    return date == null ? "" : date.format(DAY);
  }

  // --- the shape of a made up year -----------------------------------------------------------------

  /**
   * How many orders a month gets. Machine tool spare parts follow the shifts of the customers:
   * spring and autumn are busy, the holiday months are not.
   */
  private static int ordersInMonth(LocalDate month, Random random) {
    int base;
    switch (month.getMonthValue()) {
      case 3:
      case 4:
      case 9:
      case 10:
        base = 5;
        break;
      case 7:
      case 8:
      case 12:
        base = 2;
        break;
      default:
        base = 4;
    }
    return base + random.nextInt(3);
  }

  /** A day inside that month that is neither in the future nor older than the history reaches. */
  private static LocalDate dayIn(LocalDate month, Random random, LocalDate today, LocalDate oldest) {
    LocalDate day = month.withDayOfMonth(1 + random.nextInt(month.lengthOfMonth()));
    if (day.isAfter(today) || day.isBefore(oldest)) {
      return null;
    }
    return day;
  }

  /**
   * The random numbers of one dealer and one kind of data. Seeding with the dealer number is what
   * makes the dashboard of a dealer the same on every call, and the dashboards of two dealers
   * different from one another.
   */
  private static Random seeded(Dealer dealer, String kind) {
    String number = dealer.getDealerNumber() != null ? dealer.getDealerNumber() : "";
    return new Random(31L * number.hashCode() + kind.hashCode());
  }

  private static String capitalize(String value) {
    if (value == null || value.isEmpty()) {
      return "";
    }
    return Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  /** What a warranty claim of a machining centre is usually about. */
  private static final List<String> CLAIM_SUBJECTS = Arrays.asList(
      "Spindle noise above tolerance after 400 operating hours",
      "Coolant pump loses pressure under load",
      "Tool changer misses the pocket on magazine position 12",
      "Operator panel membrane keypad does not respond",
      "Way lube pump alarm, no oil at the X axis",
      "Chip conveyor jams at the discharge",
      "Spindle encoder signal drops out sporadically",
      "Safety door interlock reports open with the door closed",
      "Ball screw play in the Y axis beyond the acceptance report");
}
