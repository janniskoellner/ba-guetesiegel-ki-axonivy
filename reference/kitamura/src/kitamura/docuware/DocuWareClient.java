package kitamura.docuware;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.ivyteam.ivy.bpm.error.BpmError;
import kitamura.docuware.dto.IndexData;
import kitamura.docuware.dto.IndexField;
import kitamura.docuware.dto.UploadedDocument;
import kitamura.docuware.internal.MultipartBody;

/**
 * Uploads documents to a DocuWare file cabinet.
 *
 * <p>
 * Typical use from a process step or from a managed bean:
 * </p>
 *
 * <pre>
 * UploadedDocument stored = DocuWareClient.shared().upload(
 *     invoice.getDocument(),
 *     List.of(
 *         IndexField.text("DOCUMENT_TYPE", "Incoming Invoice"),
 *         IndexField.text("INVOICE_NUMBER", invoice.getInvoiceNumber()),
 *         IndexField.decimal("GROSS_AMOUNT", invoice.getGrossAmount())));
 * </pre>
 *
 * <p>
 * The document and its index values are sent in a single {@code multipart/form-data} request, which
 * is the variant DocuWare recommends: the document never exists in the cabinet without its index
 * entries.
 * </p>
 *
 * <p>
 * Instances are thread safe and hold an access token cache, so reuse one instead of creating a new
 * client per upload — {@link #shared()} does exactly that.
 * </p>
 */
public class DocuWareClient {

  private static final DateTimeFormatter FILE_MODIFIED_DATE =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

  private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
      Map.entry("pdf", "application/pdf"),
      Map.entry("png", "image/png"),
      Map.entry("jpg", "image/jpeg"),
      Map.entry("jpeg", "image/jpeg"),
      Map.entry("gif", "image/gif"),
      Map.entry("tif", "image/tiff"),
      Map.entry("tiff", "image/tiff"),
      Map.entry("txt", "text/plain"),
      Map.entry("csv", "text/csv"),
      Map.entry("xml", "application/xml"),
      Map.entry("html", "text/html"),
      Map.entry("doc", "application/msword"),
      Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
      Map.entry("xls", "application/vnd.ms-excel"),
      Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
      Map.entry("msg", "application/vnd.ms-outlook"),
      Map.entry("eml", "message/rfc822"));

  private static final String FALLBACK_CONTENT_TYPE = "application/octet-stream";

  private static DocuWareClient shared;

  private final DocuWareConfig config;
  private final HttpClient http;
  private final DocuWareTokenProvider tokens;
  private final DocuWareViewer viewer;
  private final ObjectMapper mapper = new ObjectMapper();

  public DocuWareClient(DocuWareConfig config) {
    this.config = config;
    this.http = HttpClient.newBuilder()
        .connectTimeout(config.getConnectTimeout())
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();
    this.tokens = new DocuWareTokenProvider(config, http);
    this.viewer = new DocuWareViewer(config);
  }

  /**
   * The client for the {@code DocuWare.*} Ivy variables, reused across calls so the access token is
   * shared. A configuration change in the Engine Cockpit is picked up on the next call.
   *
   * @return the shared client
   */
  public static synchronized DocuWareClient shared() {
    DocuWareConfig current = DocuWareConfig.fromVariables();
    if (shared == null || !shared.config.equals(current)) {
      shared = new DocuWareClient(current);
    }
    return shared;
  }

  public DocuWareConfig getConfig() {
    return config;
  }

  /**
   * Web Client integration URLs for the same configuration, e.g. to embed a stored document in an
   * {@code <iframe>}.
   *
   * @return the viewer of this client
   */
  public DocuWareViewer viewer() {
    return viewer;
  }

  /**
   * The URL that shows a stored document in the DocuWare viewer, ready for an {@code <iframe>}.
   * Shorthand for {@code viewer().viewerUrl(document)}.
   *
   * @param document the answer of an {@link #upload(File, List)}
   * @return the URL, or {@code null} when no file cabinet is known
   */
  public String viewerUrl(UploadedDocument document) {
    return viewer.viewerUrl(document);
  }

  /**
   * Stores a file in the file cabinet configured in {@code DocuWare.FileCabinetId}.
   *
   * @param file the document to store
   * @param indexFields the index values of the new document; may be empty
   * @return the document DocuWare created
   * @throws BpmError {@link DocuWareErrors#UPLOAD_FAILED} when DocuWare refuses the document
   */
  public UploadedDocument upload(File file, List<IndexField> indexFields) {
    return upload(config.getFileCabinetId(), file, indexFields);
  }

  /**
   * Stores a file in an explicit file cabinet.
   *
   * @param fileCabinetId GUID of the target file cabinet
   * @param file the document to store
   * @param indexFields the index values of the new document; may be empty
   * @return the document DocuWare created
   */
  public UploadedDocument upload(String fileCabinetId, File file, List<IndexField> indexFields) {
    if (file == null || !file.isFile()) {
      throw BpmError.create(DocuWareErrors.UPLOAD_FAILED)
          .withMessage("The document to upload does not exist")
          .withAttribute("file", String.valueOf(file))
          .build();
    }
    byte[] content = read(file);
    return upload(fileCabinetId, file.getName(), content, contentTypeOf(file.getName()), indexFields);
  }

  /**
   * Stores an in-memory document, e.g. the bytes of a PrimeFaces {@code UploadedFile}.
   *
   * @param fileCabinetId GUID of the target file cabinet
   * @param fileName the file name DocuWare stores the section under
   * @param content the document bytes
   * @param contentType MIME type of the document; {@code null} derives it from the file name
   * @param indexFields the index values of the new document; may be empty
   * @return the document DocuWare created
   */
  public UploadedDocument upload(String fileCabinetId, String fileName, byte[] content,
      String contentType, List<IndexField> indexFields) {

    if (fileCabinetId == null || fileCabinetId.trim().isEmpty()) {
      throw BpmError.create(DocuWareErrors.CONFIG_INCOMPLETE)
          .withMessage("No DocuWare file cabinet given")
          .withAttribute("missingVariables", "DocuWare.FileCabinetId")
          .build();
    }
    if (content == null || content.length == 0) {
      throw BpmError.create(DocuWareErrors.UPLOAD_FAILED)
          .withMessage("The document to upload is empty")
          .withAttribute("fileName", fileName)
          .build();
    }

    MultipartBody body = new MultipartBody()
        .addPart("Document", "Index.json", "application/json", indexJson(indexFields))
        .addPart("File[]", fileName,
            contentType == null ? contentTypeOf(fileName) : contentType, content);

    URI url = documentsUrl(fileCabinetId);
    HttpResponse<String> response = post(url, body, tokens.accessToken());
    if (response.statusCode() == 401) {
      // The token was revoked or the server restarted; one retry with a fresh token.
      tokens.invalidate();
      response = post(url, body, tokens.accessToken());
    }

    if (response.statusCode() / 100 != 2) {
      throw BpmError.create(DocuWareErrors.UPLOAD_FAILED)
          .withMessage("DocuWare answered " + response.statusCode() + " when storing '" + fileName + "'")
          .withAttribute("url", url.toString())
          .withAttribute("fileCabinetId", fileCabinetId)
          .withAttribute("fileName", fileName)
          .withAttribute("statusCode", response.statusCode())
          .withAttribute("responseBody", DocuWareTokenProvider.truncate(response.body()))
          .build();
    }

    try {
      return mapper.readValue(response.body(), UploadedDocument.class);
    } catch (IOException e) {
      throw BpmError.create(DocuWareErrors.RESPONSE_UNREADABLE)
          .withMessage("Cannot read the DocuWare answer of the upload")
          .withAttribute("url", url.toString())
          .withAttribute("responseBody", DocuWareTokenProvider.truncate(response.body()))
          .withCause(e)
          .build();
    }
  }

  private HttpResponse<String> post(URI url, MultipartBody body, String accessToken) {
    HttpRequest request = HttpRequest.newBuilder(url)
        .timeout(config.getRequestTimeout())
        .header("Authorization", "Bearer " + accessToken)
        .header("Accept", "application/json")
        .header("Content-Type", body.contentType())
        .header("X-File-ModifiedDate", FILE_MODIFIED_DATE.format(Instant.now()))
        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
        .build();

    try {
      return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw BpmError.create(DocuWareErrors.CONNECTION_FAILED)
          .withMessage("Cannot reach DocuWare at " + url)
          .withAttribute("url", url.toString())
          .withCause(e)
          .build();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw BpmError.create(DocuWareErrors.CONNECTION_FAILED)
          .withMessage("The upload to DocuWare was interrupted")
          .withAttribute("url", url.toString())
          .withCause(e)
          .build();
    }
  }

  private URI documentsUrl(String fileCabinetId) {
    StringBuilder url = new StringBuilder(config.platformUrl())
        .append("/FileCabinets/")
        .append(URLEncoder.encode(fileCabinetId.trim(), StandardCharsets.UTF_8))
        .append("/Documents");
    String storeDialogId = config.getStoreDialogId();
    if (storeDialogId != null && !storeDialogId.trim().isEmpty()) {
      url.append("?StoreDialogId=")
          .append(URLEncoder.encode(storeDialogId.trim(), StandardCharsets.UTF_8));
    }
    return URI.create(url.toString());
  }

  private byte[] indexJson(List<IndexField> indexFields) {
    try {
      return mapper.writeValueAsBytes(new IndexData(indexFields));
    } catch (JsonProcessingException e) {
      throw BpmError.create(DocuWareErrors.UPLOAD_FAILED)
          .withMessage("Cannot serialise the DocuWare index values")
          .withCause(e)
          .build();
    }
  }

  private static byte[] read(File file) {
    try {
      return Files.readAllBytes(file.toPath());
    } catch (IOException e) {
      throw BpmError.create(DocuWareErrors.UPLOAD_FAILED)
          .withMessage("Cannot read the document to upload")
          .withAttribute("file", file.getAbsolutePath())
          .withCause(e)
          .build();
    }
  }

  static String contentTypeOf(String fileName) {
    if (fileName == null) {
      return FALLBACK_CONTENT_TYPE;
    }
    int dot = fileName.lastIndexOf('.');
    if (dot < 0 || dot == fileName.length() - 1) {
      return FALLBACK_CONTENT_TYPE;
    }
    String extension = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    return CONTENT_TYPES.getOrDefault(extension, FALLBACK_CONTENT_TYPE);
  }
}
