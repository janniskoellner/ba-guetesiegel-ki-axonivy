package kitamura.review;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The result of one {@link InvoiceValidator} run: every finding, plus the lookups the review dialog
 * needs to place a finding next to the data it belongs to.
 *
 * <p>
 * The lookups are written as plain methods with a parameter ({@code section("supplier")}) because EL
 * can call them straight from the XHTML, which keeps the dialog data class free of one derived field
 * per section.
 * </p>
 */
public class InvoiceValidation implements Serializable {

  private static final long serialVersionUID = 1L;

  private final List<ValidationFinding> findings = new ArrayList<>();

  /** Positions of the invoice lines that do not add up; used to highlight the table row. */
  private final Set<Integer> invalidItemPositions = new HashSet<>();

  private double itemNetTotal;
  private double itemTaxTotal;
  private double itemGrossTotal;

  void add(ValidationFinding finding) {
    findings.add(finding);
  }

  void markItemInvalid(Integer position) {
    if (position != null) {
      invalidItemPositions.add(position);
    }
  }

  void setItemTotals(double net, double tax, double gross) {
    this.itemNetTotal = net;
    this.itemTaxTotal = tax;
    this.itemGrossTotal = gross;
  }

  /** Net amount of all invoice lines added up, so the dialog can show it next to the invoice total. */
  public double getItemNetTotal() {
    return itemNetTotal;
  }

  /** Tax amount of all invoice lines added up. */
  public double getItemTaxTotal() {
    return itemTaxTotal;
  }

  /** Gross amount of all invoice lines added up. */
  public double getItemGrossTotal() {
    return itemGrossTotal;
  }

  /** All findings, ordered as the validator produced them: invoice, supplier, recipient, items, amounts. */
  public List<ValidationFinding> getFindings() {
    return Collections.unmodifiableList(findings);
  }

  /**
   * The findings of one part of the invoice.
   *
   * @param section one of the {@link InvoiceSection} constants
   */
  public List<ValidationFinding> section(String section) {
    List<ValidationFinding> result = new ArrayList<>();
    for (ValidationFinding finding : findings) {
      if (finding.getSection().equals(section)) {
        result.add(finding);
      }
    }
    return result;
  }

  /** How many findings one part of the invoice has; feeds the badge in the accordion header. */
  public int count(String section) {
    return section(section).size();
  }

  /**
   * The worst severity of a section, as its {@link FindingSeverity#getKey() key}, or an empty String
   * when the section is clean. The dialog turns it into the badge colour.
   */
  public String severityOf(String section) {
    FindingSeverity worst = null;
    for (ValidationFinding finding : section(section)) {
      if (worst == null || finding.getSeverity().ordinal() < worst.ordinal()) {
        worst = finding.getSeverity();
      }
    }
    return worst == null ? "" : worst.getKey();
  }

  /** Whether the invoice line at this position does not add up. */
  public boolean itemInvalid(Integer position) {
    return position != null && invalidItemPositions.contains(position);
  }

  public int getErrorCount() {
    return countOf(FindingSeverity.ERROR);
  }

  public int getWarningCount() {
    return countOf(FindingSeverity.WARNING);
  }

  public int getInfoCount() {
    return countOf(FindingSeverity.INFO);
  }

  public int getCount() {
    return findings.size();
  }

  /** No error left - the reviewer may hand the invoice on. */
  public boolean isValid() {
    return getErrorCount() == 0;
  }

  private int countOf(FindingSeverity severity) {
    int count = 0;
    for (ValidationFinding finding : findings) {
      if (finding.getSeverity() == severity) {
        count++;
      }
    }
    return count;
  }
}
