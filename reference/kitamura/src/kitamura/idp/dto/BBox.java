package kitamura.idp.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A piece of text on a page and the rectangle it sits in, in page pixels. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class BBox implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("id")
  private Integer id;

  @JsonProperty("x1")
  private Integer x1;

  @JsonProperty("y1")
  private Integer y1;

  @JsonProperty("x2")
  private Integer x2;

  @JsonProperty("y2")
  private Integer y2;

  @JsonProperty("text")
  private String text;

  @JsonProperty("text_entropy")
  private Double textEntropy;

  /** Id a {@link BBoxRef} points at. */
  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  /** Left edge. */
  public Integer getX1() {
    return x1;
  }

  public void setX1(Integer x1) {
    this.x1 = x1;
  }

  /** Top edge. */
  public Integer getY1() {
    return y1;
  }

  public void setY1(Integer y1) {
    this.y1 = y1;
  }

  /** Right edge. */
  public Integer getX2() {
    return x2;
  }

  public void setX2(Integer x2) {
    this.x2 = x2;
  }

  /** Bottom edge. */
  public Integer getY2() {
    return y2;
  }

  public void setY2(Integer y2) {
    this.y2 = y2;
  }

  public String getText() {
    return text;
  }

  public void setText(String text) {
    this.text = text;
  }

  /** How random the characters look; a hint at OCR noise. */
  public Double getTextEntropy() {
    return textEntropy;
  }

  public void setTextEntropy(Double textEntropy) {
    this.textEntropy = textEntropy;
  }
}
