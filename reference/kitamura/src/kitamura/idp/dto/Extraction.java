package kitamura.idp.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What every extracted field carries besides its value: how sure natif.ai is, whether a validation
 * rule complained and where on the document the value was read.
 *
 * @see TextExtraction
 * @see NumberExtraction
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class Extraction implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("validation_problem")
  private Boolean validationProblem;

  @JsonProperty("note")
  private String note;

  @JsonProperty("confidence")
  private Double confidence;

  @JsonProperty("bbox_refs")
  private List<BBoxRef> bboxRefs;

  /** {@code true} when a validation rule of the workflow complained about the value. */
  public Boolean getValidationProblem() {
    return validationProblem;
  }

  public void setValidationProblem(Boolean validationProblem) {
    this.validationProblem = validationProblem;
  }

  /** Explanation of the validation problem, empty when there is none. */
  public String getNote() {
    return note;
  }

  public void setNote(String note) {
    this.note = note;
  }

  /** How sure natif.ai is about the value, between 0.0 and 1.0. */
  public Double getConfidence() {
    return confidence;
  }

  public void setConfidence(Double confidence) {
    this.confidence = confidence;
  }

  /** The text boxes on the document the value was read from. */
  public List<BBoxRef> getBboxRefs() {
    return bboxRefs;
  }

  public void setBboxRefs(List<BBoxRef> bboxRefs) {
    this.bboxRefs = bboxRefs;
  }

  /** The extracted value, {@code null} when the field was not found. */
  public abstract Object value();

  /**
   * Whether the value can be taken over without a human look at it.
   *
   * @param minimumConfidence the confidence a value has to reach, e.g. {@code 0.9}
   * @return {@code true} when a value was found, no rule complained and the confidence is high
   *         enough
   */
  public boolean isTrustworthy(double minimumConfidence) {
    return value() != null
        && !Boolean.TRUE.equals(validationProblem)
        && confidence != null && confidence >= minimumConfidence;
  }
}
