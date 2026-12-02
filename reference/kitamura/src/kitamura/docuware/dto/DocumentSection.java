package kitamura.docuware.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One file of a stored DocuWare document. A document uploaded as a single PDF has exactly one
 * section; clipped documents have several.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentSection implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("Id")
  private String id;

  @JsonProperty("ContentType")
  private String contentType;

  @JsonProperty("PageCount")
  private int pageCount;

  @JsonProperty("FileSize")
  private long fileSize;

  @JsonProperty("OriginalFileName")
  private String originalFileName;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  public String getContentType() {
    return contentType;
  }

  public void setContentType(String contentType) {
    this.contentType = contentType;
  }

  public int getPageCount() {
    return pageCount;
  }

  public void setPageCount(int pageCount) {
    this.pageCount = pageCount;
  }

  public long getFileSize() {
    return fileSize;
  }

  public void setFileSize(long fileSize) {
    this.fileSize = fileSize;
  }

  public String getOriginalFileName() {
    return originalFileName;
  }

  public void setOriginalFileName(String originalFileName) {
    this.originalFileName = originalFileName;
  }
}
