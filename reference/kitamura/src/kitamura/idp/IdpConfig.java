package kitamura.idp;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.environment.Ivy;

/**
 * Connection settings of the natif.ai Document Capturing API.
 *
 * <p>
 * In an Ivy process use {@link #fromVariables()}, which reads the {@code IDP.*}
 * entries of
 * {@code config/variables.yaml}. Only {@code IDP.APIKey} is mandatory,
 * everything else falls back
 * to the defaults of this class. The {@link Builder} exists for tests and for
 * callers that need to
 * talk to a second workflow.
 * </p>
 *
 * <p>
 * Instances are immutable, so {@link IdpClient} may cache one HTTP client per
 * configuration.
 * </p>
 */
public final class IdpConfig {

  /** Prefix of all IDP entries in {@code config/variables.yaml}. */
  private static final String VAR_PREFIX = "IDP.";

  /** Base URL of the natif.ai client API. */
  public static final String DEFAULT_BASE_URL = "https://api.natif.ai";

  /** Id of the {@code WS Presentation Rechnungsextraktion} workflow. */
  public static final String DEFAULT_WORKFLOW_ID = "2efbce04-c069-471c-be1c-8a99a286be91";

  /** Document language passed as workflow parameter. */
  public static final String DEFAULT_LANGUAGE = "de";

  /**
   * Seconds the API holds the request open waiting for the result; the API caps
   * this at 180.
   */
  public static final int MAX_WAIT_FOR_SECONDS = 180;

  private final String baseUrl;
  private final String apiKey;
  private final String workflowId;
  private final String language;
  private final int waitForSeconds;
  private final Duration pollInterval;
  private final Duration pollTimeout;
  private final Duration connectTimeout;
  private final Duration requestTimeout;

  private IdpConfig(Builder builder) {
    this.baseUrl = stripTrailingSlash(builder.baseUrl);
    this.apiKey = builder.apiKey == null ? null : builder.apiKey.trim();
    this.workflowId = builder.workflowId == null ? null : builder.workflowId.trim();
    this.language = builder.language;
    this.waitForSeconds = Math.min(Math.max(builder.waitForSeconds, 0), MAX_WAIT_FOR_SECONDS);
    this.pollInterval = builder.pollInterval;
    this.pollTimeout = builder.pollTimeout;
    this.connectTimeout = builder.connectTimeout;
    this.requestTimeout = builder.requestTimeout;
  }

  /**
   * Reads the configuration from the Ivy variables of the current application.
   *
   * @return the configuration
   * @throws BpmError {@link IdpErrors#CONFIG_INCOMPLETE} when {@code IDP.APIKey}
   *                  is empty
   */
  public static IdpConfig fromVariables() {
    return builder()
        .baseUrl(orDefault(variable("BaseUrl"), DEFAULT_BASE_URL))
        .apiKey(variable("APIKey"))
        .workflowId(orDefault(variable("WorkflowId"), DEFAULT_WORKFLOW_ID))
        .language(orDefault(variable("Language"), DEFAULT_LANGUAGE))
        .waitForSeconds(number(variable("WaitForSeconds"), 120))
        .pollInterval(seconds(variable("PollIntervalSeconds"), 5))
        .pollTimeout(seconds(variable("PollTimeoutSeconds"), 600))
        .connectTimeout(seconds(variable("ConnectTimeoutSeconds"), 10))
        .requestTimeout(seconds(variable("RequestTimeoutSeconds"), 120))
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  /**
   * Base URL of the API, e.g. {@code https://api.natif.ai}, without trailing
   * slash.
   */
  public String getBaseUrl() {
    return baseUrl;
  }

  /** The secret sent in the {@code Authorization} header. */
  public String getApiKey() {
    return apiKey;
  }

  /** Id of the processing workflow documents are sent to. */
  public String getWorkflowId() {
    return workflowId;
  }

  /** Document language, {@code de} or {@code en}. */
  public String getLanguage() {
    return language;
  }

  /**
   * Seconds a single call waits for the processing to complete before it answers
   * 202.
   */
  public int getWaitForSeconds() {
    return waitForSeconds;
  }

  /** Pause between two result polls of {@link IdpClient#awaitResults(String)}. */
  public Duration getPollInterval() {
    return pollInterval;
  }

  /**
   * Overall time {@link IdpClient#awaitResults(String)} keeps polling before it
   * gives up.
   */
  public Duration getPollTimeout() {
    return pollTimeout;
  }

  public Duration getConnectTimeout() {
    return connectTimeout;
  }

  /**
   * Timeout of a single HTTP call. The API blocks up to {@code wait_for} seconds
   * before it answers,
   * so the effective timeout is stretched accordingly by {@link IdpClient}.
   */
  public Duration getRequestTimeout() {
    return requestTimeout;
  }

  /** Absolute URL of the capturing endpoint of {@link #getWorkflowId()}. */
  public String processingUrl() {
    return baseUrl + "/processing/" + workflowId;
  }

  /** Absolute URL of the result endpoint of one processing instance. */
  public String resultsUrl(String processingId) {
    return baseUrl + "/processing/results/" + processingId;
  }

  /** Value of the {@code Authorization} header. */
  public String authorizationHeader() {
    return "ApiKey " + apiKey;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof IdpConfig)) {
      return false;
    }
    IdpConfig that = (IdpConfig) other;
    return waitForSeconds == that.waitForSeconds
        && Objects.equals(baseUrl, that.baseUrl)
        && Objects.equals(apiKey, that.apiKey)
        && Objects.equals(workflowId, that.workflowId)
        && Objects.equals(language, that.language)
        && Objects.equals(pollInterval, that.pollInterval)
        && Objects.equals(pollTimeout, that.pollTimeout)
        && Objects.equals(connectTimeout, that.connectTimeout)
        && Objects.equals(requestTimeout, that.requestTimeout);
  }

  @Override
  public int hashCode() {
    return Objects.hash(baseUrl, apiKey, workflowId, language, waitForSeconds,
        pollInterval, pollTimeout, connectTimeout, requestTimeout);
  }

  /** Never renders the API key. */
  @Override
  public String toString() {
    return "IdpConfig[baseUrl=" + baseUrl + ", workflowId=" + workflowId
        + ", language=" + language + "]";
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

  private static Duration seconds(String value, int fallback) {
    return Duration.ofSeconds(number(value, fallback));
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

  public static final class Builder {

    private String baseUrl = DEFAULT_BASE_URL;
    private String apiKey;
    private String workflowId = DEFAULT_WORKFLOW_ID;
    private String language = DEFAULT_LANGUAGE;
    private int waitForSeconds = 120;
    private Duration pollInterval = Duration.ofSeconds(5);
    private Duration pollTimeout = Duration.ofSeconds(600);
    private Duration connectTimeout = Duration.ofSeconds(10);
    private Duration requestTimeout = Duration.ofSeconds(120);

    private Builder() {
    }

    public Builder baseUrl(String value) {
      this.baseUrl = value;
      return this;
    }

    public Builder apiKey(String value) {
      this.apiKey = value;
      return this;
    }

    public Builder workflowId(String value) {
      this.workflowId = value;
      return this;
    }

    public Builder language(String value) {
      this.language = value;
      return this;
    }

    public Builder waitForSeconds(int value) {
      this.waitForSeconds = value;
      return this;
    }

    public Builder pollInterval(Duration value) {
      this.pollInterval = value;
      return this;
    }

    public Builder pollTimeout(Duration value) {
      this.pollTimeout = value;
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
     * @throws BpmError {@link IdpErrors#CONFIG_INCOMPLETE} when a mandatory value
     *                  is missing
     */
    public IdpConfig build() {
      List<String> missing = new ArrayList<>();
      if (isBlank(apiKey)) {
        missing.add(VAR_PREFIX + "APIKey");
      }
      if (isBlank(baseUrl)) {
        missing.add(VAR_PREFIX + "BaseUrl");
      }
      if (isBlank(workflowId)) {
        missing.add(VAR_PREFIX + "WorkflowId");
      }
      if (!missing.isEmpty()) {
        throw BpmError.create(IdpErrors.CONFIG_INCOMPLETE)
            .withMessage("The natif.ai connection is not configured")
            .withAttribute("missingVariables", String.join(", ", missing))
            .build();
      }
      return new IdpConfig(this);
    }
  }
}
