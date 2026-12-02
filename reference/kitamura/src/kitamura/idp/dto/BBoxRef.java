package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Points at the text box an extracted value was read from. Resolve it against
 * {@link Ocr#getPages()} to highlight the value on the document.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class BBoxRef implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("page_num")
  private Integer pageNum;

  @JsonProperty("bbox_id")
  private Integer bboxId;

  /** One based page number. */
  public Integer getPageNum() {
    return pageNum;
  }

  public void setPageNum(Integer pageNum) {
    this.pageNum = pageNum;
  }

  /** Id of the {@link BBox} on that page. */
  public Integer getBboxId() {
    return bboxId;
  }

  public void setBboxId(Integer bboxId) {
    this.bboxId = bboxId;
  }
}
