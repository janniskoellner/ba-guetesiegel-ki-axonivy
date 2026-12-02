package kitamura.dealer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The machines installed at the customers of the dealer network - the digital machine file of the
 * PoC, found by serial number.
 *
 * <p>
 * <b>PoC.</b> Nine fixed machines stand in for the installed base. They are spread over the
 * customers of {@link CustomerDirectory} and differ in the state of their warranty, so a service
 * ticket shows both cases: a machine still covered and one that is out. Replacing this class with a
 * real lookup - into Sage 100 or into the machine file in DocuWare - means replacing
 * {@link #forCustomer(String)} and {@link #find(String)}; {@link #underWarranty(Machine)} stays as
 * it is, because the rule does not change with the source of the data.
 * </p>
 */
public final class MachineRegistry {

  private static final List<Machine> MACHINES = registry();

  private MachineRegistry() {}

  /**
   * Answers every machine of the installed base.
   *
   * @return the machines, never {@code null}
   */
  public static List<Machine> all() {
    return new ArrayList<>(MACHINES);
  }

  /**
   * Answers the machines standing at one customer, in the order they are offered in the dialog.
   *
   * @param customerNumber the customer picked in the ticket, may be {@code null} or blank
   * @return the machines of that customer, empty if the customer has none or was not picked yet
   */
  public static List<Machine> forCustomer(String customerNumber) {
    List<Machine> machines = new ArrayList<>();
    if (customerNumber == null || customerNumber.trim().isEmpty()) {
      return machines;
    }
    for (Machine machine : MACHINES) {
      if (customerNumber.equals(machine.getCustomerNumber())) {
        machines.add(machine);
      }
    }
    return machines;
  }

  /**
   * Answers the machine file behind a serial number.
   *
   * @param serialNumber the serial number picked in the ticket, may be {@code null} or blank
   * @return the machine, or {@code null} if no machine carries that serial number
   */
  public static Machine find(String serialNumber) {
    if (serialNumber == null || serialNumber.trim().isEmpty()) {
      return null;
    }
    for (Machine machine : MACHINES) {
      if (serialNumber.equals(machine.getSerialNumber())) {
        return machine;
      }
    }
    return null;
  }

  /**
   * Whether a machine is still under warranty today.
   *
   * <p>
   * The last day of the warranty is included: a fault reported on that day is still covered. A
   * machine without a warranty date is treated as out of warranty - the dealer is told which of the
   * two it is, and service decides what a call costs, so a guess here would be the wrong answer.
   * </p>
   *
   * @param machine the machine, may be {@code null}
   * @return {@code true} if the warranty has not run out yet
   */
  public static boolean underWarranty(Machine machine) {
    if (machine == null || machine.getWarrantyUntil() == null) {
      return false;
    }
    return !machine.getWarrantyUntil().isBefore(LocalDate.now());
  }

  private static List<Machine> registry() {
    return Arrays.asList(
        machine("KM-2019-0431", "Mycenter-HX400iG", "Horizontal machining centre", "Arumatik-Mi",
            "C-1001", "Zurich, hall 2", LocalDate.of(2019, 6, 14), LocalDate.of(2021, 6, 13)),
        machine("KM-2023-1187", "Mycenter-4XiF", "Vertical machining centre", "Arumatik-Mi",
            "C-1001", "Zurich, hall 1", LocalDate.of(2023, 9, 4), LocalDate.of(2026, 9, 3)),
        machine("KM-2024-0902", "Mytrunnion-4G", "5-axis machining centre", "Arumatik-Mi",
            "C-1001", "Zurich, hall 1", LocalDate.of(2024, 11, 18), LocalDate.of(2027, 11, 17)),
        machine("KM-2022-0765", "Mycenter-HX250G", "Horizontal machining centre", "Arumatik-Mi",
            "C-1002", "Bern, works 3", LocalDate.of(2022, 3, 22), LocalDate.of(2025, 3, 21)),
        machine("KM-2025-0114", "Mycenter-3XD", "Vertical machining centre", "Arumatik-Mi",
            "C-1002", "Bern, works 3", LocalDate.of(2025, 2, 10), LocalDate.of(2028, 2, 9)),
        machine("KM-2021-0538", "Bridgecenter-10F", "Bridge type machining centre", "Arumatik-Mi",
            "C-1003", "Freiburg, hall A", LocalDate.of(2021, 8, 30), LocalDate.of(2024, 8, 29)),
        machine("KM-2024-1320", "Supercell-300G", "Machining cell", "Arumatik-Mi",
            "C-1004", "Zug, production", LocalDate.of(2024, 5, 6), LocalDate.of(2027, 5, 5)),
        machine("KM-2020-0287", "Mycenter-HX630G", "Horizontal machining centre", "Arumatik-Mi",
            "C-1005", "Hamburg, hall 4", LocalDate.of(2020, 10, 12), LocalDate.of(2023, 10, 11)),
        machine("KM-2025-0673", "Mytrunnion-5G", "5-axis machining centre", "Arumatik-Mi",
            "C-1005", "Hamburg, hall 4", LocalDate.of(2025, 7, 21), LocalDate.of(2028, 7, 20)));
  }

  private static Machine machine(String serialNumber, String model, String machineType,
      String controlSystem, String customerNumber, String location, LocalDate installedOn,
      LocalDate warrantyUntil) {
    Machine machine = new Machine();
    machine.setSerialNumber(serialNumber);
    machine.setModel(model);
    machine.setMachineType(machineType);
    machine.setControlSystem(controlSystem);
    machine.setCustomerNumber(customerNumber);
    machine.setLocation(location);
    machine.setInstalledOn(installedOn);
    machine.setWarrantyUntil(warrantyUntil);
    return machine;
  }
}
