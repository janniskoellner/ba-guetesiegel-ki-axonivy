package kitamura.mail;

/**
 * Error codes raised while reading the invoice mailbox.
 *
 * <p>
 * These are the codes an Ivy process can catch on an error boundary or error start event. Use
 * {@code mail} to catch everything the mailbox reader can raise.
 * </p>
 */
public final class MailErrors {

  /** A mandatory entry is missing from {@code config/variables.yaml}, or holds an unusable value. */
  public static final String CONFIG_INCOMPLETE = "mail:config:incomplete";

  /** The mail server was not reachable, refused the login, or the call timed out. */
  public static final String CONNECTION_FAILED = "mail:connection:failed";

  /** The mailbox was reachable, but a mail or one of its attachments could not be read. */
  public static final String READ_FAILED = "mail:read:failed";

  private MailErrors() {}
}
