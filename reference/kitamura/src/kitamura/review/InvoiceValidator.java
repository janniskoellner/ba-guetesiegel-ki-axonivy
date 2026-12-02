package kitamura.review;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import ch.ivyteam.ivy.environment.Ivy;
import kitamura.IncomingInvoice;
import kitamura.InvoiceItem;
import kitamura.Recipient;
import kitamura.Supplier;

/**
 * Checks an extracted invoice before a person hands it on, and answers with
 * everything that looks
 * off.
 *
 * <p>
 * <b>What is real and what is not.</b> The arithmetic is genuine: every invoice
 * line is recalculated
 * from quantity and unit price, and the totals are recalculated from the lines.
 * Everything else -
 * whether the supplier is already known, whether the invoice is addressed to
 * us, whether the IBAN is
 * a real account - is a <em>stand in</em> for a master data lookup that this
 * proof of concept does
 * not have. Those checks are marked with "PoC" below and are the ones to
 * replace first.
 * </p>
 *
 * <p>
 * The validator never changes the invoice. The reviewer corrects the values in
 * the dialog and runs it
 * again, so a finding disappears exactly when the data is right.
 * </p>
 */
public final class InvoiceValidator {

  /**
   * Rounding slack in the invoice currency. Anything below is not worth a remark.
   */
  private static final double TOLERANCE = 0.01;

  private static final String CMS = "/IncomingInvoiceProcess/Review/Finding/";

  /**
   * PoC: stands in for the supplier master data of the ERP. Matched as lower case
   * substring.
   */
  private static final List<String> KNOWN_SUPPLIERS = Arrays.asList("muster", "office", "logistik", "energie");

  /**
   * PoC: stands in for our own company names an invoice may legitimately be
   * addressed to.
   */
  private static final List<String> OWN_COMPANY_NAMES = Arrays.asList("kitamura");

  /**
   * PoC: shape of an IBAN, not its check digits - two letters, two digits, then
   * 11 to 30 characters.
   */
  private static final Pattern IBAN_SHAPE = Pattern.compile("[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}");

  private static final Pattern ISO_DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

  private InvoiceValidator() {
  }

  /**
   * Runs every check against the invoice.
   *
   * @param invoice the invoice as it currently stands in the dialog; {@code null}
   *                yields an empty
   *                result
   * @return the findings, never {@code null}
   */
  public static InvoiceValidation validate(IncomingInvoice invoice) {
    InvoiceValidation validation = new InvoiceValidation();
    if (invoice == null) {
      return validation;
    }
    checkInvoiceData(invoice, validation);
    checkSupplier(invoice.getSupplier(), validation);
    checkRecipient(invoice.getRecipient(), validation);
    checkItems(items(invoice), validation);
    checkTotals(invoice, validation);
    return validation;
  }

  // --- invoice head
  // ---------------------------------------------------------------------------

  private static void checkInvoiceData(IncomingInvoice invoice, InvoiceValidation validation) {
    if (isBlank(invoice.getInvoiceNumber())) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.INVOICE, "InvoiceNumberMissing");
    }
    if (invoice.getInvoiceDate() == null) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.INVOICE, "InvoiceDateMissing");
    }
    if (invoice.getDeliveryDate() == null) {
      // Not fatal, but German invoices need it - worth pointing at.
      add(validation, FindingSeverity.WARNING, InvoiceSection.INVOICE, "DeliveryDateMissing");
    }
    if (isBlank(invoice.getOrderNumber())) {
      // PoC: a real check would look the order up and compare it with the lines.
      add(validation, FindingSeverity.INFO, InvoiceSection.INVOICE, "OrderNumberMissing");
    }
  }

  // --- supplier
  // -------------------------------------------------------------------------------

  private static void checkSupplier(Supplier supplier, InvoiceValidation validation) {
    if (supplier == null || isBlank(supplier.getName())) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.SUPPLIER, "SupplierNameMissing");
      return;
    }
    // PoC: stands in for "is this supplier in the ERP?".
    if (!containsAny(supplier.getName(), KNOWN_SUPPLIERS)) {
      add(validation, FindingSeverity.WARNING, InvoiceSection.SUPPLIER, "SupplierUnknown",
          supplier.getName());
    }
    if (isBlank(supplier.getIban())) {
      add(validation, FindingSeverity.WARNING, InvoiceSection.SUPPLIER, "IbanMissing");
    } else if (!IBAN_SHAPE.matcher(compact(supplier.getIban())).matches()) {
      // PoC: shape only. The real check is the mod 97 checksum plus the account of
      // the supplier.
      add(validation, FindingSeverity.ERROR, InvoiceSection.SUPPLIER, "IbanInvalid",
          supplier.getIban());
    }
    if (isBlank(supplier.getVatId()) && isBlank(supplier.getTaxNumber())) {
      add(validation, FindingSeverity.WARNING, InvoiceSection.SUPPLIER, "TaxIdMissing");
    }
  }

  // --- recipient
  // ------------------------------------------------------------------------------

  private static void checkRecipient(Recipient recipient, InvoiceValidation validation) {
    if (recipient == null || isBlank(recipient.getName())) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.RECIPIENT, "RecipientNameMissing");
      return;
    }
    // PoC: stands in for a comparison with our own company data.
    if (!containsAny(recipient.getName(), OWN_COMPANY_NAMES)) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.RECIPIENT, "RecipientUnknown",
          recipient.getName());
    }
    if (isBlank(recipient.getDepartment())) {
      // PoC: without a department nobody can be asked for the substantive approval.
      add(validation, FindingSeverity.INFO, InvoiceSection.RECIPIENT, "DepartmentMissing");
    }
  }

  // --- invoice lines
  // --------------------------------------------------------------------------

  /**
   * Recalculates every line. This is the part of the validation that is not a
   * stand in.
   */
  private static void checkItems(List<InvoiceItem> items, InvoiceValidation validation) {
    if (items.isEmpty()) {
      add(validation, FindingSeverity.WARNING, InvoiceSection.ITEMS, "NoItems");
      return;
    }
    for (InvoiceItem item : items) {
      String position = item.getPosition() == null ? "?" : String.valueOf(item.getPosition());

      if (item.getQuantity() != null && item.getUnitPrice() != null && item.getNetAmount() != null) {
        double expected = item.getQuantity() * item.getUnitPrice();
        if (differs(item.getNetAmount(), expected)) {
          validation.markItemInvalid(item.getPosition());
          add(validation, FindingSeverity.ERROR, InvoiceSection.ITEMS, "ItemNetAmount", position,
              money(item.getNetAmount()), money(expected));
        }
      }

      if (item.getNetAmount() != null && item.getTaxRate() != null && item.getTaxAmount() != null) {
        double expected = item.getNetAmount() * item.getTaxRate() / 100;
        if (differs(item.getTaxAmount(), expected)) {
          validation.markItemInvalid(item.getPosition());
          add(validation, FindingSeverity.ERROR, InvoiceSection.ITEMS, "ItemTaxAmount", position,
              money(item.getTaxAmount()), money(expected));
        }
      }

      if (item.getNetAmount() != null && item.getTaxAmount() != null
          && item.getGrossAmount() != null) {
        double expected = item.getNetAmount() + item.getTaxAmount();
        if (differs(item.getGrossAmount(), expected)) {
          validation.markItemInvalid(item.getPosition());
          add(validation, FindingSeverity.ERROR, InvoiceSection.ITEMS, "ItemGrossAmount", position,
              money(item.getGrossAmount()), money(expected));
        }
      }
    }
  }

  // --- totals
  // ---------------------------------------------------------------------------------

  /**
   * Compares the totals of the invoice with the sum of its lines. Genuine
   * arithmetic as well.
   */
  private static void checkTotals(IncomingInvoice invoice, InvoiceValidation validation) {
    List<InvoiceItem> items = items(invoice);
    double itemNet = 0;
    double itemTax = 0;
    double itemGross = 0;
    for (InvoiceItem item : items) {
      itemNet += value(item.getNetAmount());
      itemTax += value(item.getTaxAmount());
      itemGross += value(item.getGrossAmount());
    }
    validation.setItemTotals(itemNet, itemTax, itemGross);

    if (!items.isEmpty() && invoice.getNetAmount() != null
        && differs(invoice.getNetAmount(), itemNet)) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.AMOUNTS, "TotalNetAmount",
          money(invoice.getNetAmount()), money(itemNet));
    }
    if (!items.isEmpty() && invoice.getTaxAmount() != null
        && differs(invoice.getTaxAmount(), itemTax)) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.AMOUNTS, "TotalTaxAmount",
          money(invoice.getTaxAmount()), money(itemTax));
    }
    if (invoice.getNetAmount() != null && invoice.getTaxAmount() != null
        && invoice.getGrossAmount() != null) {
      double expected = invoice.getNetAmount() + invoice.getTaxAmount();
      if (differs(invoice.getGrossAmount(), expected)) {
        add(validation, FindingSeverity.ERROR, InvoiceSection.AMOUNTS, "TotalGrossAmount",
            money(invoice.getGrossAmount()), money(expected));
      }
    }
    if (invoice.getGrossAmount() == null) {
      add(validation, FindingSeverity.ERROR, InvoiceSection.AMOUNTS, "GrossAmountMissing");
    }
    if (isBlank(invoice.getCurrency())) {
      add(validation, FindingSeverity.WARNING, InvoiceSection.AMOUNTS, "CurrencyMissing");
    }
  }

  // --- helpers
  // --------------------------------------------------------------------------------

  private static void add(InvoiceValidation validation, FindingSeverity severity, String section,
      String messageKey, Object... params) {
    String message = Ivy.cms().co(CMS + messageKey, Arrays.asList(params));
    validation.add(new ValidationFinding(severity, section, message));
  }

  private static List<InvoiceItem> items(IncomingInvoice invoice) {
    if (invoice.getItems() == null) {
      return new ArrayList<>();
    }
    return new ArrayList<>(invoice.getItems());
  }

  private static boolean differs(double actual, double expected) {
    return Math.abs(actual - expected) > TOLERANCE;
  }

  private static double value(Double amount) {
    return amount == null ? 0 : amount;
  }

  /** The UI shows amounts with an English separator, so the findings do too. */
  private static String money(double amount) {
    return String.format(Locale.ENGLISH, "%,.2f", amount);
  }

  private static boolean isIsoDate(String date) {
    return date != null && ISO_DATE.matcher(date.trim()).matches();
  }

  private static boolean containsAny(String value, List<String> tokens) {
    String lower = value.toLowerCase(Locale.ENGLISH);
    for (String token : tokens) {
      if (lower.contains(token)) {
        return true;
      }
    }
    return false;
  }

  private static String compact(String value) {
    return value.replace(" ", "").toUpperCase(Locale.ENGLISH);
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
