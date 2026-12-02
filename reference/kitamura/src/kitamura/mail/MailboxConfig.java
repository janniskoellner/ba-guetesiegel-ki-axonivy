package kitamura.mail;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.environment.Ivy;

/**
 * Connection settings of the mailbox the incoming invoices arrive in.
 *
 * <p>
 * In an Ivy process use {@link #fromVariables()}, which reads the {@code Mailbox.*} entries of
 * {@code config/variables.yaml}. The {@link Builder} exists for tests and for callers that need to
 * read more than one mailbox.
 * </p>
 *
 * <p>
 * Instances are immutable and describe a single store protocol - {@code imap}, {@code imaps},
 * {@code pop3} or {@code pop3s} - so the value can be handed to Jakarta Mail unchanged.
 * </p>
 */
public final class MailboxConfig {

  /** Prefix of all mailbox entries in {@code config/variables.yaml}. */
  private static final String VAR_PREFIX = "Mailbox.";

  /** Protocol used when {@code Mailbox.Protocol} is empty. */
  public static final String DEFAULT_PROTOCOL = "imaps";

  /** Folder polled when {@code Mailbox.Folder} is empty; the only folder POP3 knows. */
  public static final String DEFAULT_FOLDER = "INBOX";

  private static final Set<String> SUPPORTED_PROTOCOLS = Set.of("imap", "imaps", "pop3", "pop3s");

  private final String protocol;
  private final String host;
  private final int port;
  private final String username;
  private final String password;
  private final String folder;
  private final String processedFolder;
  private final boolean startTls;
  private final int maxMessages;
  private final boolean deleteAfterRead;
  private final Duration connectTimeout;
  private final Duration readTimeout;

  private MailboxConfig(Builder builder) {
    this.protocol = builder.protocol;
    this.host = builder.host == null ? null : builder.host.trim();
    this.port = builder.port;
    this.username = builder.username;
    this.password = builder.password;
    this.folder = builder.folder;
    this.processedFolder = builder.processedFolder;
    this.startTls = builder.startTls;
    this.maxMessages = builder.maxMessages;
    this.deleteAfterRead = builder.deleteAfterRead;
    this.connectTimeout = builder.connectTimeout;
    this.readTimeout = builder.readTimeout;
  }

  /**
   * Reads the configuration from the Ivy variables of the current application.
   *
   * @return the configuration
   * @throws BpmError {@link MailErrors#CONFIG_INCOMPLETE} when a mandatory variable is empty
   */
  public static MailboxConfig fromVariables() {
    return builder()
        .protocol(orDefault(variable("Protocol"), DEFAULT_PROTOCOL))
        .host(variable("Host"))
        .port(number(variable("Port"), 0))
        .username(variable("Username"))
        .password(variable("Password"))
        .folder(orDefault(variable("Folder"), DEFAULT_FOLDER))
        .processedFolder(variable("ProcessedFolder"))
        .startTls(flag(variable("StartTls"), false))
        .maxMessages(number(variable("MaxMessages"), 20))
        .deleteAfterRead(flag(variable("DeleteAfterRead"), false))
        .connectTimeout(seconds(variable("ConnectTimeoutSeconds"), 10))
        .readTimeout(seconds(variable("ReadTimeoutSeconds"), 60))
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  /** Jakarta Mail store protocol: {@code imap}, {@code imaps}, {@code pop3} or {@code pop3s}. */
  public String getProtocol() {
    return protocol;
  }

  public String getHost() {
    return host;
  }

  /** The configured port, or the default port of the protocol when none was configured. */
  public int getPort() {
    return port > 0 ? port : defaultPort();
  }

  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }

  /** Name of the polled folder; POP3 only ever has {@value #DEFAULT_FOLDER}. */
  public String getFolder() {
    return folder;
  }

  /**
   * Folder a mail is moved to once it was read, or {@code null} when it stays where it is.
   *
   * @see #hasProcessedFolder()
   */
  public String getProcessedFolder() {
    return processedFolder;
  }

  /** Whether a read mail is moved out of the polled folder instead of staying in it. */
  public boolean hasProcessedFolder() {
    return processedFolder != null;
  }

  /** Whether a plain connection is upgraded with STARTTLS; never set for the implicit SSL variants. */
  public boolean isStartTls() {
    return startTls;
  }

  /** Highest number of mails read per poll. */
  public int getMaxMessages() {
    return maxMessages;
  }

  /** Whether a read mail is deleted instead of only flagged as seen. */
  public boolean isDeleteAfterRead() {
    return deleteAfterRead;
  }

  public Duration getConnectTimeout() {
    return connectTimeout;
  }

  public Duration getReadTimeout() {
    return readTimeout;
  }

  /** POP3 has no seen flag and no folders besides the inbox, so the reader treats it differently. */
  public boolean isPop3() {
    return protocol.startsWith("pop3");
  }

  /** Whether the protocol opens an implicit SSL connection ({@code imaps} / {@code pop3s}). */
  public boolean isSecure() {
    return protocol.endsWith("s");
  }

  private int defaultPort() {
    switch (protocol) {
      case "imap":
        return 143;
      case "imaps":
        return 993;
      case "pop3":
        return 110;
      default:
        return 995;
    }
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof MailboxConfig)) {
      return false;
    }
    MailboxConfig that = (MailboxConfig) other;
    return port == that.port
        && startTls == that.startTls
        && maxMessages == that.maxMessages
        && deleteAfterRead == that.deleteAfterRead
        && Objects.equals(protocol, that.protocol)
        && Objects.equals(host, that.host)
        && Objects.equals(username, that.username)
        && Objects.equals(password, that.password)
        && Objects.equals(folder, that.folder)
        && Objects.equals(processedFolder, that.processedFolder)
        && Objects.equals(connectTimeout, that.connectTimeout)
        && Objects.equals(readTimeout, that.readTimeout);
  }

  @Override
  public int hashCode() {
    return Objects.hash(protocol, host, port, username, password, folder, processedFolder, startTls,
        maxMessages, deleteAfterRead, connectTimeout, readTimeout);
  }

  /**
   * Describes the password without revealing it, so an authentication failure can be told apart
   * from a variable that was never resolved. Meant for log output only.
   *
   * @return the shape of the configured password, e.g. {@code "16 chars"}
   */
  public String describePassword() {
    if (password == null || password.isEmpty()) {
      return "empty";
    }
    if (password.startsWith("${")) {
      return "unresolved variable placeholder - the value was not decrypted";
    }
    String shape = password.length() + " chars";
    if (password.contains(" ")) {
      shape += " (contains blanks)";
    }
    return shape;
  }

  /** Never renders the password. */
  @Override
  public String toString() {
    return "MailboxConfig[" + protocol + "://" + username + "@" + host + ":" + getPort()
        + "/" + folder + (hasProcessedFolder() ? " -> " + processedFolder : "") + "]";
  }

  private static String variable(String name) {
    return Ivy.var().get(VAR_PREFIX + name);
  }

  private static String orDefault(String value, String fallback) {
    return isBlank(value) ? fallback : value.trim();
  }

  private static int number(String value, int fallback) {
    if (isBlank(value)) {
      return fallback;
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      return fallback;
    }
  }

  private static boolean flag(String value, boolean fallback) {
    return isBlank(value) ? fallback : Boolean.parseBoolean(value.trim());
  }

  private static Duration seconds(String value, int fallback) {
    return Duration.ofSeconds(number(value, fallback));
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }

  public static final class Builder {

    private String protocol = DEFAULT_PROTOCOL;
    private String host;
    private int port;
    private String username;
    private String password;
    private String folder = DEFAULT_FOLDER;
    private String processedFolder;
    private boolean startTls;
    private int maxMessages = 20;
    private boolean deleteAfterRead;
    private Duration connectTimeout = Duration.ofSeconds(10);
    private Duration readTimeout = Duration.ofSeconds(60);

    private Builder() {}

    public Builder protocol(String value) {
      this.protocol = value == null ? null : value.trim().toLowerCase(Locale.ROOT);
      return this;
    }

    public Builder host(String value) {
      this.host = value;
      return this;
    }

    /** @param value the port, or {@code 0} to use the default port of the protocol */
    public Builder port(int value) {
      this.port = value;
      return this;
    }

    public Builder username(String value) {
      this.username = value == null ? null : value.trim();
      return this;
    }

    public Builder password(String value) {
      // Trimmed, because a secret pasted into the variable editor easily keeps a trailing blank
      // and the mail server would only answer with an unspecific authentication failure.
      this.password = value == null ? null : value.trim();
      return this;
    }

    public Builder folder(String value) {
      this.folder = value;
      return this;
    }

    /** @param value the folder read mails are moved to, or {@code null} to leave them in place */
    public Builder processedFolder(String value) {
      this.processedFolder = isBlank(value) ? null : value.trim();
      return this;
    }

    public Builder startTls(boolean value) {
      this.startTls = value;
      return this;
    }

    public Builder maxMessages(int value) {
      this.maxMessages = value;
      return this;
    }

    public Builder deleteAfterRead(boolean value) {
      this.deleteAfterRead = value;
      return this;
    }

    public Builder connectTimeout(Duration value) {
      this.connectTimeout = value;
      return this;
    }

    public Builder readTimeout(Duration value) {
      this.readTimeout = value;
      return this;
    }

    /**
     * @return the immutable configuration
     * @throws BpmError {@link MailErrors#CONFIG_INCOMPLETE} when a mandatory value is missing or
     *         when the combination of values cannot work
     */
    public MailboxConfig build() {
      List<String> missing = new ArrayList<>();
      if (isBlank(host)) {
        missing.add(VAR_PREFIX + "Host");
      }
      if (isBlank(username)) {
        missing.add(VAR_PREFIX + "Username");
      }
      if (isBlank(password)) {
        missing.add(VAR_PREFIX + "Password");
      }
      if (!missing.isEmpty()) {
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("The invoice mailbox is not configured")
            .withAttribute("missingVariables", String.join(", ", missing))
            .build();
      }
      if (protocol == null || !SUPPORTED_PROTOCOLS.contains(protocol)) {
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("'" + protocol + "' is not a mail store protocol this poller can read")
            .withAttribute("variable", VAR_PREFIX + "Protocol")
            .withAttribute("supported", String.join(", ", SUPPORTED_PROTOCOLS))
            .build();
      }
      if (protocol.startsWith("pop3") && processedFolder != null) {
        // A POP3 mailbox is a single drop box; there is nowhere to move a mail to.
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("POP3 knows only one folder, so a read mail cannot be moved away")
            .withAttribute("variable", VAR_PREFIX + "ProcessedFolder")
            .withAttribute("expected", "empty")
            .build();
      }
      if (protocol.startsWith("pop3") && !deleteAfterRead) {
        // POP3 cannot flag a mail as seen, so a kept mail would start a new invoice on every poll.
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("POP3 has no seen flag, so every mail would be read again on the next poll")
            .withAttribute("variable", VAR_PREFIX + "DeleteAfterRead")
            .withAttribute("expected", "true")
            .build();
      }
      if (processedFolder != null && deleteAfterRead) {
        // Both say what happens to a read mail, and they say the opposite.
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("A read mail can either be moved to '" + processedFolder
                + "' or be deleted, not both")
            .withAttribute("variable", VAR_PREFIX + "DeleteAfterRead")
            .withAttribute("expected", "false")
            .build();
      }
      if (processedFolder != null && processedFolder.equalsIgnoreCase(folder)) {
        // Moving a mail onto itself would leave it in the polled folder for the next poll.
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("A read mail cannot be moved to the folder it is polled from")
            .withAttribute("variable", VAR_PREFIX + "ProcessedFolder")
            .withAttribute("value", processedFolder)
            .build();
      }
      if (maxMessages < 1) {
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("At least one mail has to be read per poll")
            .withAttribute("variable", VAR_PREFIX + "MaxMessages")
            .withAttribute("value", maxMessages)
            .build();
      }
      return new MailboxConfig(this);
    }
  }
}
