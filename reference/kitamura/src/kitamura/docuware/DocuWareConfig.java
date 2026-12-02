package kitamura.docuware;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.environment.Ivy;

/**
 * Connection settings of a DocuWare Platform Service.
 *
 * <p>
 * In an Ivy process use {@link #fromVariables()}, which reads the {@code DocuWare.*} entries of
 * {@code config/variables.yaml}. The {@link Builder} exists for tests and for callers that need to
 * talk to more than one DocuWare organisation.
 * </p>
 *
 * <p>
 * Instances are immutable, so a {@link DocuWareClient} may safely cache the access token it
 * obtained for a given configuration.
 * </p>
 */
public final class DocuWareConfig {

  /** Prefix of all DocuWare entries in {@code config/variables.yaml}. */
  private static final String VAR_PREFIX = "DocuWare.";

  /** Path segment of the platform service; identical on cloud and on premises installations. */
  public static final String DEFAULT_PLATFORM_PATH = "DocuWare/Platform";

  /** OAuth client id DocuWare reserves for platform clients. */
  public static final String DEFAULT_CLIENT_ID = "docuware.platform.net.client";

  /** OAuth scope that grants access to the platform service. */
  public static final String DEFAULT_SCOPE = "docuware.platform";

  private final String serverUrl;
  private final String platformPath;
  private final String username;
  private final String password;
  private final String clientId;
  private final String scope;
  private final String fileCabinetId;
  private final String storeDialogId;
  private final Duration connectTimeout;
  private final Duration requestTimeout;

  private DocuWareConfig(Builder builder) {
    this.serverUrl = stripTrailingSlash(builder.serverUrl);
    this.platformPath = stripSlashes(builder.platformPath);
    this.username = builder.username;
    this.password = builder.password;
    this.clientId = builder.clientId;
    this.scope = builder.scope;
    this.fileCabinetId = builder.fileCabinetId;
    this.storeDialogId = builder.storeDialogId;
    this.connectTimeout = builder.connectTimeout;
    this.requestTimeout = builder.requestTimeout;
  }

  /**
   * Reads the configuration from the Ivy variables of the current application.
   *
   * @return the configuration
   * @throws BpmError {@link DocuWareErrors#CONFIG_INCOMPLETE} when a mandatory variable is empty
   */
  public static DocuWareConfig fromVariables() {
    return builder()
        .serverUrl(variable("ServerUrl"))
        .platformPath(orDefault(variable("PlatformPath"), DEFAULT_PLATFORM_PATH))
        .username(variable("Username"))
        .password(variable("Password"))
        .clientId(orDefault(variable("ClientId"), DEFAULT_CLIENT_ID))
        .scope(orDefault(variable("Scope"), DEFAULT_SCOPE))
        .fileCabinetId(variable("FileCabinetId"))
        .storeDialogId(variable("StoreDialogId"))
        .connectTimeout(seconds(variable("ConnectTimeoutSeconds"), 10))
        .requestTimeout(seconds(variable("RequestTimeoutSeconds"), 60))
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  /** Base URL of the DocuWare server, e.g. {@code https://myorg.docuware.cloud}, without trailing slash. */
  public String getServerUrl() {
    return serverUrl;
  }

  /** Path of the platform service relative to the server URL, e.g. {@code DocuWare/Platform}. */
  public String getPlatformPath() {
    return platformPath;
  }

  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }

  public String getClientId() {
    return clientId;
  }

  public String getScope() {
    return scope;
  }

  /** GUID of the file cabinet documents are stored in; may be overridden per upload. */
  public String getFileCabinetId() {
    return fileCabinetId;
  }

  /** Optional GUID of a store dialog that indexes the uploaded document. */
  public String getStoreDialogId() {
    return storeDialogId;
  }

  public Duration getConnectTimeout() {
    return connectTimeout;
  }

  public Duration getRequestTimeout() {
    return requestTimeout;
  }

  /** Absolute URL of the platform service, e.g. {@code https://myorg.docuware.cloud/DocuWare/Platform}. */
  public String platformUrl() {
    return serverUrl + "/" + platformPath;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof DocuWareConfig)) {
      return false;
    }
    DocuWareConfig that = (DocuWareConfig) other;
    return Objects.equals(serverUrl, that.serverUrl)
        && Objects.equals(platformPath, that.platformPath)
        && Objects.equals(username, that.username)
        && Objects.equals(password, that.password)
        && Objects.equals(clientId, that.clientId)
        && Objects.equals(scope, that.scope)
        && Objects.equals(fileCabinetId, that.fileCabinetId)
        && Objects.equals(storeDialogId, that.storeDialogId)
        && Objects.equals(connectTimeout, that.connectTimeout)
        && Objects.equals(requestTimeout, that.requestTimeout);
  }

  @Override
  public int hashCode() {
    return Objects.hash(serverUrl, platformPath, username, password, clientId, scope, fileCabinetId,
        storeDialogId, connectTimeout, requestTimeout);
  }

  /** Never renders the password. */
  @Override
  public String toString() {
    return "DocuWareConfig[serverUrl=" + serverUrl + ", username=" + username
        + ", fileCabinetId=" + fileCabinetId + "]";
  }

  private static String variable(String name) {
    return Ivy.var().get(VAR_PREFIX + name);
  }

  private static String orDefault(String value, String fallback) {
    return isBlank(value) ? fallback : value.trim();
  }

  private static Duration seconds(String value, int fallback) {
    if (isBlank(value)) {
      return Duration.ofSeconds(fallback);
    }
    try {
      return Duration.ofSeconds(Long.parseLong(value.trim()));
    } catch (NumberFormatException e) {
      return Duration.ofSeconds(fallback);
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }

  private static String stripTrailingSlash(String value) {
    String trimmed = value == null ? null : value.trim();
    while (trimmed != null && trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }

  private static String stripSlashes(String value) {
    String trimmed = stripTrailingSlash(value);
    while (trimmed != null && trimmed.startsWith("/")) {
      trimmed = trimmed.substring(1);
    }
    return trimmed;
  }

  public static final class Builder {

    private String serverUrl;
    private String platformPath = DEFAULT_PLATFORM_PATH;
    private String username;
    private String password;
    private String clientId = DEFAULT_CLIENT_ID;
    private String scope = DEFAULT_SCOPE;
    private String fileCabinetId;
    private String storeDialogId;
    private Duration connectTimeout = Duration.ofSeconds(10);
    private Duration requestTimeout = Duration.ofSeconds(60);

    private Builder() {}

    public Builder serverUrl(String value) {
      this.serverUrl = value;
      return this;
    }

    public Builder platformPath(String value) {
      this.platformPath = value;
      return this;
    }

    public Builder username(String value) {
      this.username = value;
      return this;
    }

    public Builder password(String value) {
      this.password = value;
      return this;
    }

    public Builder clientId(String value) {
      this.clientId = value;
      return this;
    }

    public Builder scope(String value) {
      this.scope = value;
      return this;
    }

    public Builder fileCabinetId(String value) {
      this.fileCabinetId = value;
      return this;
    }

    public Builder storeDialogId(String value) {
      this.storeDialogId = value;
      return this;
    }

    public Builder connectTimeout(Duration value) {
      this.connectTimeout = value;
      return this;
    }

    public Builder requestTimeout(Duration value) {
      this.requestTimeout = value;
      return this;
    }

    /**
     * @return the immutable configuration
     * @throws BpmError {@link DocuWareErrors#CONFIG_INCOMPLETE} when a mandatory value is missing
     */
    public DocuWareConfig build() {
      List<String> missing = new ArrayList<>();
      if (isBlank(serverUrl)) {
        missing.add(VAR_PREFIX + "ServerUrl");
      }
      if (isBlank(username)) {
        missing.add(VAR_PREFIX + "Username");
      }
      if (isBlank(password)) {
        missing.add(VAR_PREFIX + "Password");
      }
      if (!missing.isEmpty()) {
        throw BpmError.create(DocuWareErrors.CONFIG_INCOMPLETE)
            .withMessage("DocuWare connection is not configured")
            .withAttribute("missingVariables", String.join(", ", missing))
            .build();
      }
      return new DocuWareConfig(this);
    }
  }
}
