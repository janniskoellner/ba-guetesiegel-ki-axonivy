package kitamura.docuware;

import ch.ivyteam.ivy.environment.Ivy;
import kitamura.docuware.dto.UploadedDocument;

/**
 * Builds DocuWare Web Client "URL integration" links that show a single document in the DocuWare
 * viewer, ready to be used as the {@code src} of an {@code <iframe>}.
 *
 * <p>
 * The generated URL looks like
 * </p>
 *
 * <pre>
 * https://myorg.docuware.cloud/DocuWare/Platform/WebClient/Integration
 *     ?p=V                 viewer only, a single document, no result list and no toolbar
 *     &amp;fc=&lt;GUID&gt;           file cabinet the document lives in
 *     &amp;did=&lt;id&gt;            id of the document inside that cabinet
 * </pre>
 *
 * <p>
 * The link carries no login. DocuWare refuses credentials in the URL - the {@code lc} parameter
 * answers with <em>"Integrations do not support cleartext authentication parameters (lc) anymore"</em>
 * - so the frame uses the DocuWare session of the browser: the user signs in to DocuWare once and
 * every viewer frame afterwards opens straight away.
 * </p>
 *
 * <p>
 * Addressing the document by {@code did} keeps the link independent of a result list: DocuWare only
 * needs a result list ({@code rl}) when it has to <em>search</em> for the document with a query.
 * </p>
 */
public final class DocuWareViewer {

  /** Path of the URL integration endpoint, relative to the platform URL. */
  private static final String INTEGRATION_PATH = "/WebClient/Integration";

  /** Integration type "viewer": show one document, nothing else. */
  private static final String VIEWER_ONLY = "V";

  private final DocuWareConfig config;

  public DocuWareViewer(DocuWareConfig config) {
    this.config = config;
  }

  /**
   * The viewer URL of a freshly stored document.
   *
   * @param document the answer of an upload; {@code null} yields {@code null}
   * @return the URL, or {@code null} when no file cabinet is known
   */
  public String viewerUrl(UploadedDocument document) {
    if (document == null) {
      return null;
    }
    return viewerUrl(document.getFileCabinetId(), document.getId());
  }

  /**
   * The viewer URL of a document that is already stored, e.g. one referenced by
   * {@code IncomingInvoice.docuWareDocumentId}.
   *
   * @param fileCabinetId GUID of the file cabinet; blank falls back to {@code DocuWare.FileCabinetId}
   * @param documentId id of the document inside that cabinet
   * @return the URL, or {@code null} when no file cabinet is known
   */
  public String viewerUrl(String fileCabinetId, long documentId) {
    String cabinet = isBlank(fileCabinetId) ? config.getFileCabinetId() : fileCabinetId;
    if (isBlank(cabinet)) {
      // The dialog falls back to its placeholder instead of showing a broken frame.
      Ivy.log().warn("No DocuWare viewer URL: neither the document nor the variable "
          + "DocuWare.FileCabinetId names a file cabinet.");
      return null;
    }

    return new StringBuilder(config.platformUrl())
        .append(INTEGRATION_PATH)
        .append("?p=").append(VIEWER_ONLY)
        .append("&fc=").append(urlSafe(cabinet.trim()))
        .append("&did=").append(documentId)
        .toString();
  }

  /** GUIDs contain no character that needs escaping; this only guards against surprises. */
  private static String urlSafe(String value) {
    return value.replace("&", "%26").replace("#", "%23").replace(" ", "%20");
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
