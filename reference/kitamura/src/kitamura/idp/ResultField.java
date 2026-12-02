package kitamura.idp;

import java.util.Locale;

/**
 * The result parts a processing request may return, the allowed values of the {@code include}
 * query parameter.
 *
 * <p>
 * Asking only for what is needed keeps the answer small - {@link #EXTRACTIONS} alone is a few
 * kilobytes, while {@link #OCR} carries every text box of every page.
 * </p>
 */
public enum ResultField {

  /** The structured invoice fields. */
  EXTRACTIONS("extractions"),

  /** Full text and text boxes per page. */
  OCR("ocr"),

  /** URLs of the rendered page images. */
  PAGE_IMAGES("page-images"),

  /** URL of the thumbnail of the first page. */
  THUMBNAIL("thumbnail"),

  /** URL of the searchable PDF natif.ai produced. */
  PDF("pdf"),

  /** URL of the hOCR representation. */
  HOCR("hocr");

  private final String wireName;

  ResultField(String wireName) {
    this.wireName = wireName;
  }

  /** The value as it is sent in the {@code include} parameter, e.g. {@code page-images}. */
  public String wireName() {
    return wireName;
  }

  @Override
  public String toString() {
    return wireName;
  }

  /**
   * @param wireName a value of the {@code available_results} list
   * @return the matching field, or {@code null} for an unknown value
   */
  public static ResultField of(String wireName) {
    if (wireName == null) {
      return null;
    }
    String normalized = wireName.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    for (ResultField field : values()) {
      if (field.wireName.equals(normalized)) {
        return field;
      }
    }
    return null;
  }
}
