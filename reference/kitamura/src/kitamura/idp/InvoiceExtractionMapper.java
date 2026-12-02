package kitamura.idp;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import kitamura.IncomingInvoice;
import kitamura.InvoiceItem;
import kitamura.Recipient;
import kitamura.Supplier;
import kitamura.idp.dto.AddressExtraction;
import kitamura.idp.dto.BankAccount;
import kitamura.idp.dto.EarlyPaymentBenefit;
import kitamura.idp.dto.Extractions;
import kitamura.idp.dto.InvoiceExtraction;
import kitamura.idp.dto.LineItem;
import kitamura.idp.dto.Party;
import kitamura.idp.dto.Period;
import kitamura.idp.dto.ProcessingResult;
import kitamura.idp.dto.TextExtraction;

/**
 * Takes what natif.ai read out of a document over into the invoice the process works with.
 *
 * <p>
 * The answer of the API is a set of extractions - every field carries its value, how sure natif.ai
 * is and where on the page it stood. The process only wants the values, in the shape of a
 * {@link IncomingInvoice}, so that the reviewer sees a filled form and corrects what is wrong:
 * </p>
 *
 * <pre>
 * InvoiceExtractionMapper.apply(in.invoiceExtraction, in.incomingInvoice);
 * </pre>
 *
 * <p>
 * <b>What is taken over and what is not.</b> Everything natif.ai found is written, and a field it
 * did not find stays empty - the review dialog is the place where that is filled in. The document
 * and its DocuWare ids are never touched. Three values are worked out instead of read, because
 * natif.ai only answers what stands on the paper: the missing one of net, tax and gross amount, the
 * net amount of a line when only quantity and unit price were found, and tax and gross amount of a
 * line, which follow from its net amount and tax rate. The validation of the reviewer therefore
 * still checks every number that was really on the invoice.
 * </p>
 */
public final class InvoiceExtractionMapper {

  private InvoiceExtractionMapper() {}

  /**
   * Writes the extracted fields into the invoice.
   *
   * @param result the answer of natif.ai, may be {@code null} or still without extractions
   * @param invoice the invoice of the process; {@code null} yields a new one
   * @return the invoice that was written to
   */
  public static IncomingInvoice apply(ProcessingResult result, IncomingInvoice invoice) {
    IncomingInvoice target = invoice == null ? new IncomingInvoice() : invoice;
    InvoiceExtraction fields = Extractions.of(result);

    applyHead(fields, target);
    applyAmounts(fields, target);
    target.setSupplier(supplier(fields.getVendor(), target.getSupplier()));
    target.setRecipient(recipient(fields.getCustomer(), target.getRecipient()));
    applyItems(fields.getLineItems(), target);
    return target;
  }

  // --- invoice head ---------------------------------------------------------------------------

  private static void applyHead(InvoiceExtraction fields, IncomingInvoice invoice) {
    invoice.setInvoiceNumber(Extractions.text(fields.getNumber()));
    invoice.setInvoiceDate(toDate(Extractions.text(fields.getDate())));
    invoice.setDueDate(toDate(Extractions.text(fields.getDueDate())));
    invoice.setDeliveryDate(toDate(deliveryDate(fields.getServicePeriod())));
    // A document may reference more than one order; the first one is the one the invoice is about.
    invoice.setOrderNumber(Extractions.firstText(fields.getOrderNumbers()));
    invoice.setCurrency(Extractions.text(fields.getCurrency()));
    invoice.setPaymentTerms(paymentTerms(fields));
  }

  /**
   * natif.ai answers dates as ISO text (yyyy-MM-dd). A value that cannot be read stays empty, so the
   * reviewer is asked for it instead of seeing a wrong date.
   */
  private static Date toDate(String isoDate) {
    if (isBlank(isoDate)) {
      return null;
    }
    try {
      return Date.from(LocalDate.parse(isoDate.trim()).atStartOfDay(ZoneId.systemDefault()).toInstant());
    } catch (DateTimeParseException ex) {
      return null;
    }
  }

  /** The day the service was rendered on - the end of the period, or the single day it was. */
  private static String deliveryDate(Period servicePeriod) {
    if (servicePeriod == null) {
      return null;
    }
    TextExtraction day = servicePeriod.end() == null ? servicePeriod.start() : servicePeriod.end();
    return Extractions.text(day);
  }

  /**
   * natif.ai has no field for the payment conditions, but it reads the early payment discount, and
   * that is the part of the conditions worth showing.
   */
  private static String paymentTerms(InvoiceExtraction fields) {
    EarlyPaymentBenefit benefit = Extractions.first(fields.getEarlyPaymentBenefit());
    if (benefit == null) {
      return null;
    }
    Double percentage = Extractions.number(benefit.getDiscountPercentage());
    String until = Extractions.text(benefit.getEarlyPaymentDate());
    if (percentage == null && isBlank(until)) {
      return null;
    }
    if (percentage == null) {
      return "early payment until " + until;
    }
    String discount = String.format(Locale.ENGLISH, "%.2f%% early payment discount", percentage);
    return isBlank(until) ? discount : discount + " until " + until;
  }

  // --- amounts --------------------------------------------------------------------------------

  private static void applyAmounts(InvoiceExtraction fields, IncomingInvoice invoice) {
    Double net = Extractions.number(fields.getNetAmount());
    Double tax = Extractions.number(fields.getTaxAmount());
    Double gross = Extractions.number(fields.getGrossAmount());
    if (gross == null) {
      // Some invoices only carry the amount that is to be paid; for our purpose that is the total.
      gross = Extractions.number(fields.getDuePayableAmount());
    }

    // Exactly one of the three may be worked out. When two are missing the reviewer fills them in.
    if (net == null && gross != null && tax != null) {
      net = round(gross - tax);
    } else if (tax == null && gross != null && net != null) {
      tax = round(gross - net);
    } else if (gross == null && net != null && tax != null) {
      gross = round(net + tax);
    }

    invoice.setNetAmount(net);
    invoice.setTaxAmount(tax);
    invoice.setGrossAmount(gross);
  }

  // --- parties --------------------------------------------------------------------------------

  private static Supplier supplier(Party vendor, Supplier existing) {
    Supplier supplier = existing == null ? new Supplier() : existing;
    Party party = Extractions.party(vendor);
    AddressExtraction address = Extractions.address(party.getAddressStruct());

    supplier.setName(Extractions.text(party.getName()));
    supplier.setStreet(street(address, party));
    supplier.setZipCode(Extractions.text(address.getZip()));
    supplier.setCity(Extractions.text(address.getCity()));
    supplier.setCountry(Extractions.text(address.getCountry()));
    supplier.setVatId(Extractions.text(party.getVatId()));
    supplier.setTaxNumber(Extractions.text(party.getTaxNumber()));
    supplier.setEmail(Extractions.text(party.getEmail()));
    supplier.setPhone(Extractions.text(party.getPhone()));

    // An invoice may name several accounts; the first one is the one it asks to be paid on.
    BankAccount account = Extractions.first(party.getBankingInformation());
    supplier.setIban(account == null ? null : Extractions.text(account.getIban()));
    supplier.setBic(account == null ? null : Extractions.text(account.getBic()));
    return supplier;
  }

  private static Recipient recipient(Party customer, Recipient existing) {
    Recipient recipient = existing == null ? new Recipient() : existing;
    Party party = Extractions.party(customer);
    AddressExtraction address = Extractions.address(party.getAddressStruct());

    recipient.setName(Extractions.text(party.getName()));
    recipient.setStreet(street(address, party));
    recipient.setZipCode(Extractions.text(address.getZip()));
    recipient.setCity(Extractions.text(address.getCity()));
    recipient.setCountry(Extractions.text(address.getCountry()));
    recipient.setVatId(Extractions.text(party.getVatId()));
    recipient.setEmail(Extractions.text(party.getEmail()));
    // The department is not on the document as a field of its own - the reviewer picks it.
    return recipient;
  }

  /**
   * The street of a party. natif.ai answers the address in two shapes: broken into its parts, and
   * as the block of text it read. The parts are the better source, the block is the fallback and
   * starts with the street.
   */
  private static String street(AddressExtraction address, Party party) {
    String line1 = Extractions.text(address.getAddressLine1());
    String line2 = Extractions.text(address.getAddressLine2());
    if (isBlank(line1) && isBlank(line2)) {
      return firstLine(Extractions.text(party.getAddress()));
    }
    if (isBlank(line2)) {
      return line1;
    }
    return isBlank(line1) ? line2 : line1 + " " + line2;
  }

  // --- invoice lines --------------------------------------------------------------------------

  /**
   * The lines of the invoice. They are the list of the data class - an Ivy list, so that the review
   * dialog can add and remove rows the way it does with every other list of the process.
   */
  private static void applyItems(List<LineItem> lineItems, IncomingInvoice invoice) {
    ch.ivyteam.ivy.scripting.objects.List<InvoiceItem> items = invoice.getItems();
    if (items == null) {
      items = ch.ivyteam.ivy.scripting.objects.List.create(InvoiceItem.class);
      invoice.setItems(items);
    }
    items.clear();
    if (lineItems == null) {
      return;
    }
    int position = 0;
    for (LineItem line : lineItems) {
      position++;
      items.add(item(line, position));
    }
  }

  private static InvoiceItem item(LineItem line, int fallbackPosition) {
    InvoiceItem item = new InvoiceItem();
    item.setPosition(position(Extractions.text(line.getPosId()), fallbackPosition));
    item.setArticleNumber(articleNumber(line));
    item.setDescription(Extractions.text(line.getDescription()));
    item.setQuantity(Extractions.number(line.getQuantity()));
    item.setUnit(Extractions.text(line.getUnitOfMeasure()));
    item.setUnitPrice(Extractions.number(line.getUnitPrice()));
    item.setTaxRate(Extractions.number(line.getTaxRate()));

    // The total of a line is its net amount; a discount or an additional cost natif.ai read
    // separately is already in it.
    Double net = Extractions.number(line.getTotalPrice());
    if (net == null && item.getQuantity() != null && item.getUnitPrice() != null) {
      net = round(item.getQuantity() * item.getUnitPrice());
    }
    item.setNetAmount(net);

    if (net != null && item.getTaxRate() != null) {
      double tax = round(net * item.getTaxRate() / 100);
      item.setTaxAmount(tax);
      item.setGrossAmount(round(net + tax));
    }
    return item;
  }

  /** The position as it stands on the invoice, e.g. {@code 10} or {@code Pos. 3}; else the count. */
  private static Integer position(String posId, int fallbackPosition) {
    if (posId != null) {
      String digits = posId.replaceAll("[^0-9]", "");
      if (!digits.isEmpty() && digits.length() <= 9) {
        return Integer.valueOf(digits);
      }
    }
    return Integer.valueOf(fallbackPosition);
  }

  private static String articleNumber(LineItem line) {
    String articleId = Extractions.text(line.getArticleId());
    return isBlank(articleId) ? Extractions.text(line.getEan()) : articleId;
  }

  // --- helpers --------------------------------------------------------------------------------

  /** Keeps a worked out amount at the two decimals an amount has. */
  private static double round(double amount) {
    return Math.round(amount * 100.0) / 100.0;
  }

  private static String firstLine(String text) {
    if (text == null) {
      return null;
    }
    int lineBreak = text.indexOf('\n');
    return lineBreak < 0 ? text.trim() : text.substring(0, lineBreak).trim();
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
