package kitamura.idp.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** One page of the OCR result. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OcrPage implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("width")
  private Integer width;

  @JsonProperty("height")
  private Integer height;

  @JsonProperty("bboxes")
  private List<BBox> bboxes;

  @JsonProperty("fulltext")
  private String fulltext;

  /** Page width in pixels; the coordinates of the text boxes refer to it. */
  public Integer getWidth() {
    return width;
  }

  public void setWidth(Integer width) {
    this.width = width;
  }

  /** Page height in pixels. */
  public Integer getHeight() {
    return height;
  }

  public void setHeight(Integer height) {
    this.height = height;
  }

  /** The text boxes of this page, referenced by {@link BBoxRef#getBboxId()}. */
  public List<BBox> getBboxes() {
    return bboxes;
  }

  public void setBboxes(List<BBox> bboxes) {
    this.bboxes = bboxes;
  }

  /** The whole page as plain text. */
  public String getFulltext() {
    return fulltext;
  }

  public void setFulltext(String fulltext) {
    this.fulltext = fulltext;
  }
}
