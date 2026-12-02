package kitamura.docuware.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The document DocuWare created for an upload. Only the fields a caller realistically needs are
 * mapped; everything else in the (large) DocuWare response is ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UploadedDocument implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("Id")
  private long id;

  @JsonProperty("FileCabinetId")
  private String fileCabinetId;

  @JsonProperty("Title")
  private String title;

  @JsonProperty("ContentType")
  private String contentType;

  @JsonProperty("FileSize")
  private long fileSize;

  @JsonProperty("TotalPages")
  private int totalPages;

  @JsonProperty("SectionCount")
  private int sectionCount;

  @JsonProperty("CreatedAt")
  private String createdAt;

  @JsonProperty("Sections")
  private List<DocumentSection> sections = new ArrayList<>();

  /** Id of the document inside the file cabinet; store this to reference the document later. */
  public long getId() {
    return id;
  }

  public void setId(long id) {
    this.id = id;
  }

  public String getFileCabinetId() {
    return fileCabinetId;
  }

  public void setFileCabinetId(String fileCabinetId) {
    this.fileCabinetId = fileCabinetId;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getContentType() {
    return contentType;
  }

  public void setContentType(String contentType) {
    this.contentType = contentType;
  }

  public long getFileSize() {
    return fileSize;
  }

  public void setFileSize(long fileSize) {
    this.fileSize = fileSize;
  }

  public int getTotalPages() {
    return totalPages;
  }

  public void setTotalPages(int totalPages) {
    this.totalPages = totalPages;
  }

  public int getSectionCount() {
    return sectionCount;
  }

  public void setSectionCount(int sectionCount) {
    this.sectionCount = sectionCount;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(String createdAt) {
    this.createdAt = createdAt;
  }

  public List<DocumentSection> getSections() {
    return sections;
  }

  public void setSections(List<DocumentSection> sections) {
    this.sections = sections == null ? new ArrayList<>() : sections;
  }

  @Override
  public String toString() {
    return "UploadedDocument[id=" + id + ", fileCabinetId=" + fileCabinetId + ", title=" + title + "]";
  }
}
