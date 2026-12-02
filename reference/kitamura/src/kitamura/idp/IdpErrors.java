package kitamura.idp;

/**
 * Error codes raised by the natif.ai IDP client.
 *
 * <p>
 * These are the codes an Ivy process can catch on an error boundary event. Use {@code idp:*} to
 * catch everything the connector can raise.
 * </p>
 */
public final class IdpErrors {

  /** A mandatory entry is missing from {@code config/variables.yaml}. */
  public static final String CONFIG_INCOMPLETE = "idp:config:incomplete";

  /** The API key was rejected (HTTP 401 / 403). */
  public static final String AUTH_REJECTED = "idp:auth:rejected";

  /** The document could not be handed over for processing. */
  public static final String CAPTURE_FAILED = "idp:capture:failed";

  /** The processing results could not be read. */
  public static final String RESULT_FAILED = "idp:result:failed";

  /** No processing instance with the given id exists, or its results expired (HTTP 404). */
  public static final String RESULT_NOT_FOUND = "idp:result:notFound";

  /** natif.ai accepted the document but the workflow itself failed (HTTP 500). */
  public static final String PROCESSING_FAILED = "idp:processing:failed";

  /** The document was still in processing when the configured poll timeout was reached. */
  public static final String PROCESSING_TIMEOUT = "idp:processing:timeout";

  /** The natif.ai API was not reachable, or the call timed out. */
  public static final String CONNECTION_FAILED = "idp:connection:failed";

  /** natif.ai answered, but the body was not the JSON we expected. */
  public static final String RESPONSE_UNREADABLE = "idp:response:unreadable";

  private IdpErrors() {}
}
