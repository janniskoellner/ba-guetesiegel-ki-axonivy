package kitamura.docuware;

/**
 * Error codes raised by the DocuWare client.
 *
 * <p>
 * These are the codes an Ivy process can catch on an error boundary event. Use
 * {@code docuware:*} to catch everything the connector can raise.
 * </p>
 */
public final class DocuWareErrors {

  /** A mandatory entry is missing from {@code config/variables.yaml}. */
  public static final String CONFIG_INCOMPLETE = "docuware:config:incomplete";

  /** The identity service / token endpoint could not be discovered. */
  public static final String AUTH_DISCOVERY_FAILED = "docuware:auth:discoveryFailed";

  /** DocuWare refused to hand out an access token (wrong credentials, locked user, ...). */
  public static final String AUTH_TOKEN_REQUEST_FAILED = "docuware:auth:tokenRequestFailed";

  /** The document could not be stored in the file cabinet. */
  public static final String UPLOAD_FAILED = "docuware:upload:failed";

  /** The DocuWare server was not reachable, or the call timed out. */
  public static final String CONNECTION_FAILED = "docuware:connection:failed";

  /** DocuWare answered, but the body was not the JSON we expected. */
  public static final String RESPONSE_UNREADABLE = "docuware:response:unreadable";

  private DocuWareErrors() {}
}
