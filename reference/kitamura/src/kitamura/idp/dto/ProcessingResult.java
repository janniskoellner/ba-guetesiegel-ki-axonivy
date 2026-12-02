package kitamura.idp.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import kitamura.idp.ResultField;

/**
 * The answer of a processing request.
 *
 * <p>
 * natif.ai answers a capturing or result call in one of two shapes and both end up here:
 * </p>
 *
 * <ul>
 * <li>the document was processed in time - {@link #isCompleted()} is {@code true} and
 * {@link #getExtractions()} holds the invoice fields</li>
 * <li>the document is still in processing - {@link #isCompleted()} is {@code false} and only
 * {@link #getProcessingId()} is filled; hand it to
 * {@code IdpClient.results(processingId)} later on</li>
 * </ul>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProcessingResult implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("processing_id")
  private String processingId;

  @JsonProperty("workflow_id")
  private String workflowId;

  @JsonProperty("workflow_name")
  private String workflowName;

  @JsonProperty("available_results")
  private List<String> availableResults;

  @JsonProperty("url")
  private String url;

  @JsonProperty("extractions")
  private InvoiceExtraction extractions;

  @JsonProperty("ocr")
  private Ocr ocr;

  @JsonProperty("page_images")
  private List<String> pageImages;

  @JsonProperty("thumbnail")
  private String thumbnail;

  @JsonProperty("pdf")
  private String pdf;

  @JsonProperty("hocr")
  private String hocr;

  @JsonIgnore
  private boolean completed;

  @JsonIgnore
  private int statusCode;

  /** Id of this processing instance, the key of every later result call. */
  public String getProcessingId() {
    return processingId;
  }

  public void setProcessingId(String processingId) {
    this.processingId = processingId;
  }

  public String getWorkflowId() {
    return workflowId;
  }

  public void setWorkflowId(String workflowId) {
    this.workflowId = workflowId;
  }

  public String getWorkflowName() {
    return workflowName;
  }

  public void setWorkflowName(String workflowName) {
    this.workflowName = workflowName;
  }

  /** The result parts this answer carries, e.g. {@code extractions}, {@code ocr}. */
  public List<String> getAvailableResults() {
    return availableResults;
  }

  public void setAvailableResults(List<String> availableResults) {
    this.availableResults = availableResults;
  }

  /** Path the results can be fetched from while the processing is still running. */
  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  /** The invoice fields; {@code null} while the processing runs or when not requested. */
  public InvoiceExtraction getExtractions() {
    return extractions;
  }

  public void setExtractions(InvoiceExtraction extractions) {
    this.extractions = extractions;
  }

  /** The read text per page, if {@link ResultField#OCR} was requested. */
  public Ocr getOcr() {
    return ocr;
  }

  public void setOcr(Ocr ocr) {
    this.ocr = ocr;
  }

  /** Paths of the rendered page images, relative to the API base URL. */
  public List<String> getPageImages() {
    return pageImages;
  }

  public void setPageImages(List<String> pageImages) {
    this.pageImages = pageImages;
  }

  /** Path of the thumbnail of the first page, relative to the API base URL. */
  public String getThumbnail() {
    return thumbnail;
  }

  public void setThumbnail(String thumbnail) {
    this.thumbnail = thumbnail;
  }

  /** Path of the searchable PDF, relative to the API base URL. */
  public String getPdf() {
    return pdf;
  }

  public void setPdf(String pdf) {
    this.pdf = pdf;
  }

  /** Path of the hOCR document, relative to the API base URL. */
  public String getHocr() {
    return hocr;
  }

  public void setHocr(String hocr) {
    this.hocr = hocr;
  }

  /** {@code true} when the processing finished and the requested results are in this answer. */
  public boolean isCompleted() {
    return completed;
  }

  public void setCompleted(boolean completed) {
    this.completed = completed;
  }

  /** {@code true} while natif.ai is still working on the document. */
  @JsonIgnore
  public boolean isPending() {
    return !completed;
  }

  /**
   * HTTP status the answer came with: {@code 201} for an accepted document, {@code 200} for
   * finished results and {@code 202} while the document is still in processing.
   */
  public int getStatusCode() {
    return statusCode;
  }

  public void setStatusCode(int statusCode) {
    this.statusCode = statusCode;
  }

  /**
   * @param field the part to look for
   * @return {@code true} when the finished answer carries that part
   */
  public boolean has(ResultField field) {
    if (field == null || availableResults == null) {
      return false;
    }
    for (String available : availableResults) {
      if (field == ResultField.of(available)) {
        return true;
      }
    }
    return false;
  }

  /** The available parts as enum values; unknown values of a newer API version are dropped. */
  @JsonIgnore
  public List<ResultField> getAvailableFields() {
    List<ResultField> fields = new ArrayList<>();
    if (availableResults != null) {
      for (String available : availableResults) {
        ResultField field = ResultField.of(available);
        if (field != null) {
          fields.add(field);
        }
      }
    }
    return fields;
  }

  @Override
  public String toString() {
    return "ProcessingResult[processingId=" + processingId
        + ", completed=" + completed
        + ", statusCode=" + statusCode
        + ", availableResults=" + availableResults + "]";
  }
}
