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
 * The service tickets of a dealer, read as a list: what was reported, on which machine, and where
 * each ticket stands.
 *
 * <p>
 * <b>PoC.</b> The tickets are made up, but they are made up <em>per dealer</em> and they stay the
 * same from one call to the next: the random numbers are seeded with the dealer number, so signing
 * in as one dealer or the other shows two different service histories rather than two shuffles of
 * the same one, and a page reload does not move the rows around. The machines come out of
 * {@link MachineRegistry} - the same machine file a fault is reported against - so a serial number
 * read here is a serial number that exists.
 * </p>
 *
 * <p>
 * In the finished system the tickets come out of the running cases of {@code ServiceTicketProcess}.
 * Replacing this class means replacing {@link #forDealer(Dealer)}; everything above it - the status
 * vocabulary, the filter and the labels - stays as it is, because none of that changes with the
 * source of the data.
 * </p>
 */
public final class ServiceTicketRegistry {

  // --- ticket status -----------------------------------------------------------------------------

  /** Reported by the dealer, nobody in service has looked at it yet. */
  public static final String SUBMITTED = "submitted";
  /** Service sent it back: something is missing before it can be taken on. */
  public static final String MORE_INFO = "moreInfo";
  /** Service took it on and put a technician or coordinator on it. */
  public static final String ACCEPTED = "accepted";
  /** Someone is working on it. */
  public static final String IN_PROGRESS = "inProgress";
  /** The fault is understood, the machine waits for a part. */
  public static final String WAITING_FOR_PARTS = "waitingForParts";
  /** The machine runs again, the ticket is not closed off yet. */
  public static final String RESOLVED = "resolved";
  /** Done and closed off. */
  public static final String CLOSED = "closed";
  /** Withdrawn by the dealer. */
  public static final String CANCELLED = "cancelled";

  /** The statuses in the order a ticket runs through them - the order of the filter buttons. */
  public static final List<String> STATUSES = Arrays.asList(SUBMITTED, MORE_INFO, ACCEPTED,
      IN_PROGRESS, WAITING_FOR_PARTS, RESOLVED, CLOSED, CANCELLED);

  /** The statuses a ticket is still being worked on in. */
  private static final List<String> OPEN_STATUSES =
      Arrays.asList(SUBMITTED, MORE_INFO, ACCEPTED, IN_PROGRESS, WAITING_FOR_PARTS);

  private static final String CMS = "/DealerPortal/ServiceTickets/";
  private static final String TICKET_CMS = "/DealerPortal/ServiceTicket/";

  /**
   * How a day is written in the list. Ivy replaces the standard JSF date converter and its own one
   * does not know {@code java.time}, so every date the dialog shows is put into words here.
   */
  private static final String DAY_PATTERN = "dd.MM.yyyy";
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern(DAY_PATTERN);

  private ServiceTicketRegistry() {}

  // --- the list ----------------------------------------------------------------------------------

  /**
   * The service tickets of a dealer, the newest one first.
   *
   * @param dealer the dealer the tickets belong to, may be {@code null}
   * @return the tickets as rows of the list, never {@code null}
   */
  public static List<ServiceTicketRow> forDealer(Dealer dealer) {
    List<ServiceTicketRow> rows = new ArrayList<>();
    if (dealer == null) {
      return rows;
    }
    List<Machine> machines = MachineRegistry.all();
    if (machines.isEmpty()) {
      return rows;
    }

    LocalDate today = LocalDate.now();
    Random random = seeded(dealer);
    int number = 400 + random.nextInt(200);

    // One ticket per status first, so the list shows every state a ticket can stand in even on a
    // dealer the random numbers were unkind to - that is the point of this page in the demo.
    List<String> plan = new ArrayList<>(STATUSES);
    int extra = 6 + random.nextInt(5);
    for (int i = 0; i < extra; i++) {
      plan.add(STATUSES.get(random.nextInt(STATUSES.size())));
    }

    for (String status : plan) {
      number += 1 + random.nextInt(4);
      Machine machine = machines.get(random.nextInt(machines.size()));
      LocalDate reported = today.minusDays(daysBack(status, random));
      rows.add(row(ticket(dealer, "SRV-" + number, reported, machine, status, random), today));
    }
    rows.sort(Comparator.comparing(ServiceTicketRow::getReportedOn).reversed());
    return rows;
  }

  /**
   * The service tickets of the whole dealer network, the newest one first.
   *
   * <p>
   * This is what the Kitamura side reads: service coordinates across dealers, so their list is not
   * one dealer's list but every dealer's, in one order. A dealer never reaches this - the internal
   * process is the only caller, and it is the process that decides, not the browser.
   * </p>
   *
   * @return the tickets as rows of the list, never {@code null}
   */
  public static List<ServiceTicketRow> all() {
    List<ServiceTicketRow> rows = new ArrayList<>();
    for (Dealer dealer : DealerDirectory.all()) {
      rows.addAll(forDealer(dealer));
    }
    rows.sort(Comparator.comparing(ServiceTicketRow::getReportedOn).reversed());
    return rows;
  }

  /**
   * The rows that are left over when the list is narrowed down.
   *
   * <p>
   * Filtering happens here and not in the table, because the counts above the table have to agree
   * with what is under them: both read the same two rules.
   * </p>
   *
   * @param rows the whole list, may be {@code null}
   * @param status one of the status constants, {@code null} or blank for every status
   * @param search a word looked for in ticket number, machine, customer or subject, may be
   *        {@code null} or blank
   * @return the rows that match, never {@code null}
   */
  public static List<ServiceTicketRow> filter(List<ServiceTicketRow> rows, String status,
      String search) {
    List<ServiceTicketRow> hits = new ArrayList<>();
    if (rows == null) {
      return hits;
    }
    boolean everyStatus = status == null || status.trim().isEmpty();
    String needle = search == null ? "" : search.trim().toLowerCase();
    for (ServiceTicketRow row : rows) {
      ServiceTicket ticket = row.getTicket();
      if (ticket == null) {
        continue;
      }
      if (!everyStatus && !status.equals(ticket.getStatus())) {
        continue;
      }
      if (!needle.isEmpty() && !matches(ticket, needle)) {
        continue;
      }
      hits.add(row);
    }
    return hits;
  }

  /**
   * How many of the rows stand in one status.
   *
   * @param rows the list to count in, may be {@code null}
   * @param status one of the status constants, may be {@code null}
   * @return the number of rows, never negative
   */
  public static int count(List<ServiceTicketRow> rows, String status) {
    int count = 0;
    if (rows == null) {
      return count;
    }
    for (ServiceTicketRow row : rows) {
      if (row.getTicket() != null && row.getTicket().getStatus() != null
          && row.getTicket().getStatus().equals(status)) {
        count++;
      }
    }
    return count;
  }

  /**
   * How many of the rows are still being worked on.
   *
   * @param rows the list to count in, may be {@code null}
   * @return the number of open tickets, never negative
   */
  public static int openCount(List<ServiceTicketRow> rows) {
    int count = 0;
    if (rows == null) {
      return count;
    }
    for (ServiceTicketRow row : rows) {
      if (Boolean.TRUE.equals(row.getOpen())) {
        count++;
      }
    }
    return count;
  }

  /**
   * How many of the rows are about a machine that cannot produce - the figure service acts on first.
   *
   * @param rows the list to count in, may be {@code null}
   * @return the number of standing machines, never negative
   */
  public static int machineDownCount(List<ServiceTicketRow> rows) {
    int count = 0;
    if (rows == null) {
      return count;
    }
    for (ServiceTicketRow row : rows) {
      ServiceTicket ticket = row.getTicket();
      if (ticket != null && Boolean.TRUE.equals(ticket.getMachineDown())
          && Boolean.TRUE.equals(row.getOpen())) {
        count++;
      }
    }
    return count;
  }

  // --- labels and severities ---------------------------------------------------------------------

  /**
   * The status of a ticket in the language of the portal.
   *
   * @param status one of the status constants, may be {@code null}
   * @return the text, never {@code null}
   */
  public static String statusLabel(String status) {
    return status == null || status.isEmpty() ? "" : Ivy.cms().co(CMS + "Status/" + capitalize(status));
  }

  /**
   * The severity the tag of a status is drawn in.
   *
   * <p>
   * A ticket nobody has looked at yet is the loud one, not the closed one: red means "waiting for
   * us", green means "the machine runs again".
   * </p>
   *
   * @param status one of the status constants, may be {@code null}
   * @return one of danger, warning, info, success or secondary
   */
  public static String statusSeverity(String status) {
    if (SUBMITTED.equals(status)) {
      return "danger";
    }
    if (MORE_INFO.equals(status) || WAITING_FOR_PARTS.equals(status)) {
      return "warning";
    }
    if (ACCEPTED.equals(status) || IN_PROGRESS.equals(status)) {
      return "info";
    }
    if (RESOLVED.equals(status)) {
      return "success";
    }
    return "secondary";
  }

  /**
   * The kind of fault in the language of the portal.
   *
   * @param category one of the category keys of the report dialog, may be {@code null}
   * @return the text, never {@code null}
   */
  public static String categoryLabel(String category) {
    return category == null || category.isEmpty() ? "" : Ivy.cms().co(TICKET_CMS + "Category/" + category);
  }

  /**
   * The urgency in the language of the portal.
   *
   * @param priority one of the priority keys of the report dialog, may be {@code null}
   * @return the text, never {@code null}
   */
  public static String priorityLabel(String priority) {
    return priority == null || priority.isEmpty() ? "" : Ivy.cms().co(TICKET_CMS + "Priority/" + priority);
  }

  // --- one row out of one ticket -----------------------------------------------------------------

  /**
   * One line of the list out of one ticket.
   *
   * <p>
   * This is the only place a ticket is turned into a row, so a ticket that comes from a running case
   * one day is drawn exactly like a made up one today.
   * </p>
   *
   * @param ticket the ticket, may be {@code null}
   * @param today the day the age is counted against, may be {@code null} for today
   * @return the row, or {@code null} if there was no ticket
   */
  public static ServiceTicketRow row(ServiceTicket ticket, LocalDate today) {
    if (ticket == null) {
      return null;
    }
    LocalDate now = today != null ? today : LocalDate.now();
    LocalDate reported = parse(ticket.getReportedDate());
    Machine machine = ticket.getMachine();

    ServiceTicketRow row = new ServiceTicketRow();
    row.setTicket(ticket);
    row.setReportedOn(reported != null ? reported : now);
    row.setReportedOnText(day(reported));
    row.setAgeDays(reported == null ? 0 : (int) ChronoUnit.DAYS.between(reported, now));
    row.setOpen(OPEN_STATUSES.contains(ticket.getStatus()));
    row.setStatusLabel(statusLabel(ticket.getStatus()));
    row.setStatusSeverity(statusSeverity(ticket.getStatus()));
    row.setCategoryLabel(categoryLabel(ticket.getCategory()));
    row.setPriorityLabel(priorityLabel(ticket.getPriority()));
    row.setInstalledOnText(machine != null ? day(machine.getInstalledOn()) : "");
    row.setWarrantyUntilText(machine != null ? day(machine.getWarrantyUntil()) : "");
    row.setPreferredVisitDateText(visitDay(ticket.getPreferredVisitDate()));
    return row;
  }

  // --- how one made up ticket is put together ----------------------------------------------------

  private static ServiceTicket ticket(Dealer dealer, String number, LocalDate reported,
      Machine machine, String status, Random random) {
    Customer customer = CustomerDirectory.find(machine.getCustomerNumber());
    Fault fault = FAULTS.get(random.nextInt(FAULTS.size()));
    boolean down = fault.down && random.nextInt(4) != 0;

    ServiceTicket ticket = new ServiceTicket();
    ticket.setTicketNumber(number);
    ticket.setReportedDate(reported.toString());
    ticket.setDealerNumber(dealer.getDealerNumber());
    ticket.setDealerName(dealer.getName());
    ticket.setDealerUser(Ivy.session().getSessionUserName());
    ticket.setCustomerNumber(machine.getCustomerNumber());
    ticket.setCustomerName(customer != null ? customer.getName() : machine.getCustomerNumber());
    ticket.setMachineSerialNumber(machine.getSerialNumber());
    ticket.setMachine(machine);
    // Whether the call was covered is decided on the day it was reported, not today: a ticket from
    // last year does not become chargeable because the warranty has run out in the meantime.
    ticket.setUnderWarranty(machine.getWarrantyUntil() != null
        && !machine.getWarrantyUntil().isBefore(reported));
    ticket.setCategory(fault.category);
    ticket.setPriority(down ? (random.nextInt(3) == 0 ? "critical" : "high") : PRIORITIES.get(random.nextInt(PRIORITIES.size())));
    ticket.setMachineDown(down);
    ticket.setErrorCode(fault.errorCode);
    ticket.setSubject(fault.subject);
    ticket.setDescription(fault.description);
    ticket.setStepsTaken(fault.stepsTaken);
    ticket.setContactName(CONTACTS.get(random.nextInt(CONTACTS.size())));
    ticket.setContactPhone("+41 44 555 " + (10 + random.nextInt(89)) + " " + (10 + random.nextInt(89)));
    ticket.setContactEmail(email(ticket.getContactName(), dealer));
    ticket.setStatus(status);
    // A wished visit is only worth showing while somebody can still act on it.
    if (OPEN_STATUSES.contains(status) && random.nextInt(3) != 0) {
      ticket.setPreferredVisitDate(visitDate(reported.plusDays(3 + random.nextInt(12))));
    }
    if (MORE_INFO.equals(status)) {
      ticket.setServiceNote(NOTES.get(random.nextInt(NOTES.size())));
    }
    if (!SUBMITTED.equals(status) && !MORE_INFO.equals(status) && !CANCELLED.equals(status)) {
      ticket.setAssignedTo(TECHNICIANS.get(random.nextInt(TECHNICIANS.size())));
    }
    return ticket;
  }

  /**
   * How far back a ticket in a given status was reported. A ticket that is closed off is an old one,
   * a ticket nobody has looked at yet is from this week - otherwise the list would show tickets
   * standing untouched for half a year and read as a broken service organisation.
   */
  private static int daysBack(String status, Random random) {
    if (SUBMITTED.equals(status)) {
      return random.nextInt(5);
    }
    if (MORE_INFO.equals(status)) {
      return 2 + random.nextInt(8);
    }
    if (ACCEPTED.equals(status) || IN_PROGRESS.equals(status)) {
      return 3 + random.nextInt(14);
    }
    if (WAITING_FOR_PARTS.equals(status)) {
      return 7 + random.nextInt(25);
    }
    if (RESOLVED.equals(status)) {
      return 14 + random.nextInt(30);
    }
    if (CANCELLED.equals(status)) {
      return 10 + random.nextInt(120);
    }
    return 40 + random.nextInt(280);
  }

  private static boolean matches(ServiceTicket ticket, String needle) {
    return contains(ticket.getTicketNumber(), needle)
        || contains(ticket.getMachineSerialNumber(), needle)
        || contains(ticket.getCustomerName(), needle)
        // The dealer only matters on the internal list, where every dealer stands in the same
        // table - on a dealer's own list every row would match anyway.
        || contains(ticket.getDealerName(), needle)
        || contains(ticket.getDealerNumber(), needle)
        || contains(ticket.getSubject(), needle)
        || contains(ticket.getErrorCode(), needle)
        || contains(ticket.getAssignedTo(), needle)
        || (ticket.getMachine() != null && contains(ticket.getMachine().getModel(), needle));
  }

  private static boolean contains(String value, String needle) {
    return value != null && value.toLowerCase().contains(needle);
  }

  private static String email(String contact, Dealer dealer) {
    String host = dealer.getName() == null ? "dealer" : dealer.getName().toLowerCase()
        .replaceAll("[^a-z0-9]+", "");
    if (host.isEmpty()) {
      host = "dealer";
    }
    String local = contact == null ? "service" : contact.toLowerCase().replace(' ', '.')
        .replaceAll("[^a-z0-9.]+", "");
    return local + "@" + host + ".example";
  }

  /** A day the way the list writes it. */
  private static String day(LocalDate date) {
    return date == null ? "" : date.format(DAY);
  }

  /**
   * The same, for the one date the ticket carries as an Ivy date. The report dialog binds the wished
   * visit to a date picker, and a date picker in an Ivy dialog works on
   * {@link ch.ivyteam.ivy.scripting.objects.Date} - so this is where that type stops.
   */
  private static String visitDay(ch.ivyteam.ivy.scripting.objects.Date date) {
    if (date == null || ch.ivyteam.ivy.scripting.objects.Date.UNINITIALIZED_DATE.equals(date)) {
      return "";
    }
    return date.format(DAY_PATTERN);
  }

  /** The wished visit as the ticket carries it, out of a day. */
  private static ch.ivyteam.ivy.scripting.objects.Date visitDate(LocalDate date) {
    return new ch.ivyteam.ivy.scripting.objects.Date(date.getYear(), date.getMonthValue(),
        date.getDayOfMonth());
  }

  /**
   * The reported date off a ticket. It is carried as a string, because that is what the report
   * dialog writes; a date that cannot be read is answered as none rather than throwing the list away.
   */
  private static LocalDate parse(String isoDate) {
    if (isoDate == null || isoDate.trim().isEmpty()) {
      return null;
    }
    try {
      return LocalDate.parse(isoDate.trim());
    } catch (RuntimeException ex) {
      Ivy.log().debug("Service ticket carries an unreadable reported date: " + isoDate, ex);
      return null;
    }
  }

  /**
   * The random numbers of one dealer. Seeding with the dealer number is what makes the list of a
   * dealer the same on every call, and the lists of two dealers different from one another.
   */
  private static Random seeded(Dealer dealer) {
    String number = dealer.getDealerNumber() != null ? dealer.getDealerNumber() : "";
    return new Random(31L * number.hashCode() + "serviceTickets".hashCode());
  }

  private static String capitalize(String value) {
    if (value == null || value.isEmpty()) {
      return "";
    }
    return Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  // --- what a fault on a machining centre looks like ---------------------------------------------

  /** One made up fault, held together so subject, code and category do not contradict each other. */
  private static final class Fault {
    private final String category;
    private final String errorCode;
    private final String subject;
    private final String description;
    private final String stepsTaken;
    private final boolean down;

    private Fault(String category, String errorCode, String subject, String description,
        String stepsTaken, boolean down) {
      this.category = category;
      this.errorCode = errorCode;
      this.subject = subject;
      this.description = description;
      this.stepsTaken = stepsTaken;
      this.down = down;
    }
  }

  private static final List<Fault> FAULTS = Arrays.asList(
      new Fault("mechanical", "", "Spindle noise above tolerance after 400 operating hours",
          "The spindle runs loud from 6000 rpm upwards and the noise rises with the speed. The"
              + " surface finish on the last three parts is outside the drawing.",
          "Speed run recorded, spindle warmed up for 30 minutes, tool holder swapped - the noise"
              + " stays.",
          false),
      new Fault("control", "ALM-3021", "Tool changer stops on magazine position 12",
          "During a tool change the arm stops halfway and the control reports ALM-3021. The"
              + " magazine can be moved by hand without resistance.",
          "Control restarted, magazine referenced, position 12 emptied - the alarm comes back on"
              + " the next change.",
          true),
      new Fault("electrical", "ALM-1140", "Way lube pump alarm, no oil at the X axis",
          "The control reports the lubrication alarm right after the machine is switched on. No"
              + " oil arrives at the guideway of the X axis.",
          "Oil level checked and topped up, pump switched by hand - it runs, but no pressure"
              + " builds up.",
          true),
      new Fault("mechanical", "", "Coolant pump loses pressure under load",
          "As soon as the coolant is switched to the through-spindle line the pressure falls off"
              + " and the chips are no longer flushed out of the pocket.",
          "Filter cleaned, tank filled, nozzle checked for blockage.",
          false),
      new Fault("software", "", "Operator panel freezes when a program is loaded over the network",
          "Loading a program from the network share freezes the operator panel for about a minute."
              + " Loading the same file from a USB stick works.",
          "Network cable swapped, share re-mounted, program loaded from USB as a test.",
          false),
      new Fault("electrical", "ALM-2207", "Safety door interlock reports open with the door closed",
          "The control refuses to start the cycle and reports the door as open although it is"
              + " closed and locked.",
          "Switch cleaned, door adjusted, contact measured - it opens sporadically.",
          true),
      new Fault("control", "ALM-4502", "Spindle encoder signal drops out sporadically",
          "Once or twice a shift the control reports an encoder fault and stops the spindle. The"
              + " machine can be restarted and runs on for hours.",
          "Cable checked at both ends, connector re-seated, alarm history exported.",
          true),
      new Fault("mechanical", "", "Chip conveyor jams at the discharge",
          "The conveyor blocks at the discharge and stops. Long chips wrap around the shaft.",
          "Conveyor emptied and freed by hand twice this week.",
          false),
      new Fault("control", "ALM-1008", "Y axis reports a following error during rapid traverse",
          "In rapid traverse the Y axis reports a following error and the machine stops. In feed"
              + " the axis moves without a fault.",
          "Axis referenced, rapid traverse reduced to 50 percent - the fault comes back at full"
              + " speed.",
          true),
      new Fault("other", "", "Acceptance report asked for after the annual service",
          "The customer asks for a new geometry acceptance report after the annual service. Nothing"
              + " is wrong with the machine.",
          "Service report of the last visit handed over to the customer.",
          false),
      new Fault("mechanical", "", "Ball screw play in the Y axis beyond the acceptance report",
          "The measured play in the Y axis is above what the acceptance report of the handover"
              + " states. The part is out of tolerance in the second operation.",
          "Play measured with a dial gauge and recorded, compensation checked in the parameters.",
          false),
      new Fault("software", "", "Tool data lost after a control update",
          "After the control update the tool table is empty. The backup of the tool data is older"
              + " than the last set-up.",
          "Update log secured, backup of the previous week restored as a test.",
          false));

  private static final List<String> PRIORITIES = Arrays.asList("low", "normal", "normal", "high");

  private static final List<String> CONTACTS = Arrays.asList("Martin Keller", "Anna Brunner",
      "Peter Vogt", "Sandra Meier", "Thomas Widmer", "Julia Frei");

  private static final List<String> TECHNICIANS = Arrays.asList("R. Fischer", "M. Steiner",
      "L. Hofmann", "D. Baumann", "S. Kern");

  private static final List<String> NOTES = Arrays.asList(
      "Please send the alarm history of the control and a photo of the operator panel.",
      "We need the operating hours and the exact program that was running when it stopped.",
      "Say whether the machine still runs at reduced speed - that decides whether we come this week.",
      "Please confirm the serial number, the one given does not match the model you describe.");
}
