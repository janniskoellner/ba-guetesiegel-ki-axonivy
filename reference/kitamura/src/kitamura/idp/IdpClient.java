package kitamura.idp;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.environment.Ivy;
import kitamura.idp.dto.ProcessingResult;
import kitamura.idp.internal.MultipartBody;

/**
 * Reads invoice data out of a document with the natif.ai Document Capturing API.
 *
 * <p>
 * Two calls of the API are wrapped:
 * </p>
 *
 * <ul>
 * <li>{@link #capture(File)} hands a document to the workflow configured in {@code IDP.WorkflowId}
 * - {@code POST /processing/{workflow}}</li>
 * <li>{@link #results(String)} fetches the results of a processing instance -
 * {@code GET /processing/results/{processing_id}}</li>
 * </ul>
 *
 * <p>
 * The API answers the capturing call with the finished result when the document was processed
 * within {@code wait_for} seconds, and with a processing id only when it takes longer. Most callers
 * therefore want {@link #captureAndWait(File)}, which does both steps:
 * </p>
 *
 * <pre>
 * ProcessingResult result = IdpClient.shared().captureAndWait(invoice.getDocument());
 * InvoiceExtraction fields = result.getExtractions();
 * invoice.setInvoiceNumber(Extractions.text(fields.getNumber()));
 * invoice.setGrossAmount(Extractions.number(fields.getGrossAmount()));
 * </pre>
 *
 * <p>
 * Instances are thread safe and hold an HTTP client, so reuse one instead of creating a new client
 * per document - {@link #shared()} does exactly that.
 * </p>
 */
public class IdpClient {

  private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
      Map.entry("pdf", "application/pdf"),
      Map.entry("png", "image/png"),
      Map.entry("jpg", "image/jpeg"),
      Map.entry("jpeg", "image/jpeg"),
      Map.entry("gif", "image/gif"),
      Map.entry("bmp", "image/bmp"),
      Map.entry("tif", "image/tiff"),
      Map.entry("tiff", "image/tiff"),
      Map.entry("webp", "image/webp"));

  private static final String FALLBACK_CONTENT_TYPE = "application/octet-stream";

  /** Longest excerpt of an error body that is put on a {@link BpmError}. */
  private static final int MAX_BODY_LENGTH = 2000;

  private static IdpClient shared;

  private final IdpConfig config;
  private final HttpClient http;
  private final ObjectMapper mapper = new ObjectMapper()
      .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  public IdpClient(IdpConfig config) {
    this.config = config;
    this.http = HttpClient.newBuilder()
        .connectTimeout(config.getConnectTimeout())
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();
  }

  /**
   * The client for the {@code IDP.*} Ivy variables, reused across calls. A configuration change in
   * the Engine Cockpit is picked up on the next call.
   *
   * @return the shared client
   */
  public static synchronized IdpClient shared() {
    IdpConfig current = IdpConfig.fromVariables();
    if (shared == null || !shared.config.equals(current)) {
      shared = new IdpClient(current);
    }
    return shared;
  }

  public IdpConfig getConfig() {
    return config;
  }

  /**
   * Hands a document to the capturing workflow and waits up to {@code IDP.WaitForSeconds} for the
   * result.
   *
   * @param file the document, a PDF or an image
   * @return the finished result, or a pending one that only carries the processing id
   * @throws BpmError {@link IdpErrors#CAPTURE_FAILED} when natif.ai refuses the document
   */
  public ProcessingResult capture(File file) {
    return capture(file, null);
  }

  /**
   * Hands a document to the capturing workflow.
   *
   * @param file the document, a PDF or an image
   * @param options which result parts to return and how long to wait; {@code null} uses the
   *        configured defaults
   * @return the finished result, or a pending one that only carries the processing id
   * @throws BpmError {@link IdpErrors#CAPTURE_FAILED} when natif.ai refuses the document
   */
  public ProcessingResult capture(File file, ProcessingOptions options) {
    if (file == null || !file.isFile()) {
      throw BpmError.create(IdpErrors.CAPTURE_FAILED)
          .withMessage("The document to capture does not exist")
          .withAttribute("file", String.valueOf(file))
          .build();
    }
    return capture(file.getName(), read(file), contentTypeOf(file.getName()), options);
  }

  /**
   * Hands an in-memory document to the capturing workflow, e.g. a PDF read from a mail attachment.
   *
   * @param fileName name of the document; its extension decides the content type when none is given
   * @param content the document bytes
   * @param contentType MIME type of the document; {@code null} derives it from the file name
   * @param options which result parts to return and how long to wait; {@code null} uses the
   *        configured defaults
   * @return the finished result, or a pending one that only carries the processing id
   * @throws BpmError {@link IdpErrors#CAPTURE_FAILED} when natif.ai refuses the document
   */
  public ProcessingResult capture(String fileName, byte[] content, String contentType,
      ProcessingOptions options) {

    if (content == null || content.length == 0) {
      throw BpmError.create(IdpErrors.CAPTURE_FAILED)
          .withMessage("The document to capture is empty")
          .withAttribute("fileName", fileName)
          .build();
    }

    int waitFor = waitForOf(options);
    String name = fileName == null || fileName.trim().isEmpty() ? "document.pdf" : fileName;
    MultipartBody body = new MultipartBody()
        .addPart("file", name, contentType == null ? contentTypeOf(name) : contentType, content)
        .addField("parameters", parametersJson(options));

    URI url = URI.create(config.processingUrl() + query(options, waitFor));
    HttpRequest request = get(url, waitFor)
        .header("Content-Type", body.contentType())
        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
        .build();

    HttpResponse<String> response = send(request, url);
    return read(response, url, IdpErrors.CAPTURE_FAILED);
  }

  /**
   * Reads the results of a processing instance.
   *
   * @param processingId the id a {@link #capture(File)} answered with
   * @return the finished result, or a pending one when natif.ai is still working on the document
   * @throws BpmError {@link IdpErrors#RESULT_NOT_FOUND} when no such processing instance exists
   */
  public ProcessingResult results(String processingId) {
    return results(processingId, null);
  }

  /**
   * Reads the results of a processing instance.
   *
   * @param processingId the id a {@link #capture(File)} answered with
   * @param options which result parts to return and how long to wait; {@code null} uses the
   *        configured defaults
   * @return the finished result, or a pending one when natif.ai is still working on the document
   * @throws BpmError {@link IdpErrors#RESULT_NOT_FOUND} when no such processing instance exists
   */
  public ProcessingResult results(String processingId, ProcessingOptions options) {
    if (processingId == null || processingId.trim().isEmpty()) {
      throw BpmError.create(IdpErrors.RESULT_FAILED)
          .withMessage("No processing id given")
          .build();
    }

    int waitFor = waitForOf(options);
    URI url = URI.create(config.resultsUrl(encode(processingId.trim())) + query(options, waitFor));
    HttpRequest request = get(url, waitFor).GET().build();

    HttpResponse<String> response = send(request, url);
    return read(response, url, IdpErrors.RESULT_FAILED);
  }

  /**
   * Hands a document to the workflow and keeps polling until the results are there.
   *
   * @param file the document, a PDF or an image
   * @return the finished result
   * @throws BpmError {@link IdpErrors#PROCESSING_TIMEOUT} when {@code IDP.PollTimeoutSeconds} is
   *         reached while the document is still in processing
   */
  public ProcessingResult captureAndWait(File file) {
    return captureAndWait(file, null);
  }

  /**
   * Hands a document to the workflow and keeps polling until the results are there.
   *
   * @param file the document, a PDF or an image
   * @param options which result parts to return and how long to wait per call; {@code null} uses
   *        the configured defaults
   * @return the finished result
   * @throws BpmError {@link IdpErrors#PROCESSING_TIMEOUT} when {@code IDP.PollTimeoutSeconds} is
   *         reached while the document is still in processing
   */
  public ProcessingResult captureAndWait(File file, ProcessingOptions options) {
    ProcessingResult result = capture(file, options);
    if (result.isCompleted()) {
      return result;
    }
    return awaitResults(result.getProcessingId(), options);
  }

  /**
   * Polls the results of a processing instance until they are there.
   *
   * <p>
   * Between two calls the thread sleeps for {@code IDP.PollIntervalSeconds}, so run this in a
   * background process rather than while a user waits in front of a dialog.
   * </p>
   *
   * @param processingId the id a {@link #capture(File)} answered with
   * @return the finished result
   * @throws BpmError {@link IdpErrors#PROCESSING_TIMEOUT} when {@code IDP.PollTimeoutSeconds} is
   *         reached while the document is still in processing
   */
  public ProcessingResult awaitResults(String processingId) {
    return awaitResults(processingId, null);
  }

  /**
   * Polls the results of a processing instance until they are there.
   *
   * @param processingId the id a {@link #capture(File)} answered with
   * @param options which result parts to return and how long to wait per call; {@code null} uses
   *        the configured defaults
   * @return the finished result
   * @throws BpmError {@link IdpErrors#PROCESSING_TIMEOUT} when {@code IDP.PollTimeoutSeconds} is
   *         reached while the document is still in processing
   */
  public ProcessingResult awaitResults(String processingId, ProcessingOptions options) {
    long deadline = System.nanoTime() + config.getPollTimeout().toNanos();
    ProcessingResult result = results(processingId, options);
    while (result.isPending()) {
      if (System.nanoTime() >= deadline) {
        throw BpmError.create(IdpErrors.PROCESSING_TIMEOUT)
            .withMessage("natif.ai did not finish document " + processingId + " within "
                + config.getPollTimeout().toSeconds() + "s")
            .withAttribute("processingId", processingId)
            .withAttribute("pollTimeoutSeconds", config.getPollTimeout().toSeconds())
            .build();
      }
      sleep(config.getPollInterval(), processingId);
      result = results(processingId, options);
    }
    return result;
  }

  /**
   * Reads the results once and gives up when the document takes too long.
   *
   * <p>
   * {@link #awaitResults(String)} does the whole polling in one call and blocks the thread while it
   * waits. This one is a single step of a polling loop that is drawn in a process instead - the
   * {@code IncomingInvoiceExtract} subprocess waits between two calls with a delayed task, so no
   * thread and no user is kept waiting.
   * </p>
   *
   * @param processingId the id a {@link #capture(File)} answered with
   * @param startedAt the moment the document was handed over, the start of the poll timeout;
   *        {@code null} polls without a timeout
   * @param options which result parts to return; {@code null} uses the configured defaults
   * @return the finished result, or a pending one when natif.ai is still working on the document
   * @throws BpmError {@link IdpErrors#PROCESSING_TIMEOUT} when the document is still in processing
   *         and {@code IDP.PollTimeoutSeconds} have passed since {@code startedAt}
   */
  public ProcessingResult pollResults(String processingId, Instant startedAt,
      ProcessingOptions options) {

    ProcessingResult result = results(processingId, options);
    if (result.isPending() && startedAt != null
        && Instant.now().isAfter(startedAt.plus(config.getPollTimeout()))) {
      throw BpmError.create(IdpErrors.PROCESSING_TIMEOUT)
          .withMessage("natif.ai did not finish document " + processingId + " within "
              + config.getPollTimeout().toSeconds() + "s")
          .withAttribute("processingId", processingId)
          .withAttribute("pollTimeoutSeconds", config.getPollTimeout().toSeconds())
          .build();
    }
    return result;
  }

  /**
   * The pause between two result calls as the delay of a waiting task.
   *
   * @return {@code IDP.PollIntervalSeconds} as an IvyScript duration
   */
  public static ch.ivyteam.ivy.scripting.objects.Duration pollDelay() {
    return new ch.ivyteam.ivy.scripting.objects.Duration(
        shared().config.getPollInterval().toSeconds());
  }

  /**
   * Turns a path natif.ai answered with - {@code pdf}, {@code thumbnail}, {@code page_images} - into
   * an absolute URL.
   *
   * @param path the relative path, e.g. {@code /processing/results/1234/pdf}
   * @return the absolute URL, or {@code null} when no path was given
   */
  public String absoluteUrl(String path) {
    if (path == null || path.trim().isEmpty()) {
      return null;
    }
    String trimmed = path.trim();
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
      return trimmed;
    }
    return config.getBaseUrl() + (trimmed.startsWith("/") ? trimmed : "/" + trimmed);
  }

  private HttpRequest.Builder get(URI url, int waitFor) {
    return HttpRequest.newBuilder(url)
        // The API holds the request open while it processes, so the timeout has to outlast wait_for.
        .timeout(config.getRequestTimeout().plusSeconds(waitFor))
        .header("Authorization", config.authorizationHeader())
        .header("Accept", "application/json");
  }

  private HttpResponse<String> send(HttpRequest request, URI url) {
    try {
      return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw BpmError.create(IdpErrors.CONNECTION_FAILED)
          .withMessage("Cannot reach natif.ai at " + url)
          .withAttribute("url", url.toString())
          .withCause(e)
          .build();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw BpmError.create(IdpErrors.CONNECTION_FAILED)
          .withMessage("The call to natif.ai was interrupted")
          .withAttribute("url", url.toString())
          .withCause(e)
          .build();
    }
  }

  /**
   * Turns an answer into a result, or into the error code that fits its status.
   *
   * @param failureCode the error code of the call that was made, so a caller sees whether the
   *        document or the result reading failed
   */
  private ProcessingResult read(HttpResponse<String> response, URI url, String failureCode) {
    int status = response.statusCode();
    if (status == 200 || status == 201 || status == 202) {
      ProcessingResult result = parse(response.body(), url);
      // 202 means the document is still in processing and only the id came back.
      result.setCompleted(status != 202);
      result.setStatusCode(status);
      return result;
    }

    switch (status) {
      case 401:
      case 403:
        throw BpmError.create(IdpErrors.AUTH_REJECTED)
            .withMessage("natif.ai rejected the API key with " + status + "; check IDP.APIKey")
            .withAttribute("url", url.toString())
            .withAttribute("statusCode", status)
            .withAttribute("responseBody", truncate(response.body()))
            .build();
      case 404:
        throw BpmError.create(IdpErrors.RESULT_NOT_FOUND)
            .withMessage("natif.ai knows no processing instance for " + url)
            .withAttribute("url", url.toString())
            .withAttribute("responseBody", truncate(response.body()))
            .build();
      case 500:
        throw BpmError.create(IdpErrors.PROCESSING_FAILED)
            .withMessage("The natif.ai workflow failed: " + detailOf(response.body()))
            .withAttribute("url", url.toString())
            .withAttribute("detail", detailOf(response.body()))
            .withAttribute("responseBody", truncate(response.body()))
            .build();
      default:
        throw BpmError.create(failureCode)
            .withMessage("natif.ai answered " + status + " on " + url)
            .withAttribute("url", url.toString())
            .withAttribute("statusCode", status)
            .withAttribute("responseBody", truncate(response.body()))
            .build();
    }
  }

  private ProcessingResult parse(String body, URI url) {
    try {
      return mapper.readValue(body, ProcessingResult.class);
    } catch (IOException e) {
      throw BpmError.create(IdpErrors.RESPONSE_UNREADABLE)
          .withMessage("Cannot read the natif.ai answer of " + url)
          .withAttribute("url", url.toString())
          .withAttribute("responseBody", truncate(body))
          .withCause(e)
          .build();
    }
  }

  /** The workflow configuration sent alongside the document. */
  private String parametersJson(ProcessingOptions options) {
    String language = options == null || options.getLanguage() == null
        ? config.getLanguage()
        : options.getLanguage();
    try {
      return mapper.writeValueAsString(Map.of("language", language));
    } catch (JsonProcessingException e) {
      throw BpmError.create(IdpErrors.CAPTURE_FAILED)
          .withMessage("Cannot serialise the natif.ai workflow parameters")
          .withCause(e)
          .build();
    }
  }

  private String query(ProcessingOptions options, int waitFor) {
    StringJoiner query = new StringJoiner("&", "?", "");
    List<ResultField> include = options == null ? List.of() : options.getInclude();
    for (ResultField field : include) {
      query.add("include=" + encode(field.wireName()));
    }
    query.add("wait_for=" + waitFor);
    return query.toString();
  }

  private int waitForOf(ProcessingOptions options) {
    int waitFor = options == null || options.getWaitForSeconds() == null
        ? config.getWaitForSeconds()
        : options.getWaitForSeconds();
    return Math.min(Math.max(waitFor, 0), IdpConfig.MAX_WAIT_FOR_SECONDS);
  }

  private void sleep(Duration duration, String processingId) {
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw BpmError.create(IdpErrors.CONNECTION_FAILED)
          .withMessage("Waiting for the results of " + processingId + " was interrupted")
          .withAttribute("processingId", processingId)
          .withCause(e)
          .build();
    }
  }

  /** The {@code detail} of an error body, or the whole body when it is no JSON we know. */
  private String detailOf(String body) {
    if (body == null || body.trim().isEmpty()) {
      return "";
    }
    try {
      var node = mapper.readTree(body).get("detail");
      return node == null ? truncate(body) : node.asText();
    } catch (IOException e) {
      Ivy.log().debug("The natif.ai error body is no JSON", e);
      return truncate(body);
    }
  }

  private static byte[] read(File file) {
    try {
      return Files.readAllBytes(file.toPath());
    } catch (IOException e) {
      throw BpmError.create(IdpErrors.CAPTURE_FAILED)
          .withMessage("Cannot read the document to capture")
          .withAttribute("file", file.getAbsolutePath())
          .withCause(e)
          .build();
    }
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  /** Keeps a long answer from bloating the error attributes of a case. */
  static String truncate(String body) {
    if (body == null) {
      return "";
    }
    return body.length() <= MAX_BODY_LENGTH ? body : body.substring(0, MAX_BODY_LENGTH) + " ...";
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
