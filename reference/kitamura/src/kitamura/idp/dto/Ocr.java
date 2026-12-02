package kitamura.idp.dto;

import java.io.Serializable;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The text natif.ai read from the document, page by page. Only present when
 * {@link kitamura.idp.ResultField#OCR} was requested.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Ocr implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("pages")
  private List<OcrPage> pages;

  public List<OcrPage> getPages() {
    return pages;
  }

  public void setPages(List<OcrPage> pages) {
    this.pages = pages;
  }
}
