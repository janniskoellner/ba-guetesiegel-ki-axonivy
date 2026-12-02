package kitamura.docuware;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import ch.ivyteam.ivy.bpm.error.BpmError;
import kitamura.docuware.dto.IdentityServiceInfo;
import kitamura.docuware.dto.OpenIdConfiguration;
import kitamura.docuware.dto.TokenResponse;

/**
 * Obtains and caches OAuth access tokens for the DocuWare platform service.
 *
 * <p>
 * Getting a token takes three calls, so both the discovered token endpoint and the token itself are
 * cached. The token is renewed shortly before it expires; a caller that gets a {@code 401} anyway
 * (the token was revoked server side) can force a fresh one with {@link #invalidate()}.
 * </p>
 *
 * <p>
 * Instances are thread safe.
 * </p>
 */
public class DocuWareTokenProvider {

  /** Renew this much ahead of the real expiry so an upload never starts with a dying token. */
  private static final Duration EXPIRY_MARGIN = Duration.ofSeconds(60);

  private final DocuWareConfig config;
  private final HttpClient http;
  private final ObjectMapper mapper = new ObjectMapper();

  private volatile URI tokenEndpoint;
  private volatile String accessToken;
  private volatile Instant expiresAt = Instant.EPOCH;

  public DocuWareTokenProvider(DocuWareConfig config, HttpClient http) {
    this.config = config;
    this.http = http;
  }

  /**
   * @return a valid access token, requesting a new one when the cached one is gone or about to
   *         expire
   * @throws BpmError {@link DocuWareErrors#AUTH_DISCOVERY_FAILED},
   *         {@link DocuWareErrors#AUTH_TOKEN_REQUEST_FAILED} or
   *         {@link DocuWareErrors#CONNECTION_FAILED}
   */
  public String accessToken() {
    String cached = accessToken;
    if (cached != null && Instant.now().isBefore(expiresAt)) {
      return cached;
    }
    return refresh();
  }

  /** Drops the cached token so the next {@link #accessToken()} requests a new one. */
  public void invalidate() {
    synchronized (this) {
      accessToken = null;
      expiresAt = Instant.EPOCH;
    }
  }

  private synchronized String refresh() {
    // A second thread may have refreshed while this one waited for the lock.
    String cached = accessToken;
    if (cached != null && Instant.now().isBefore(expiresAt)) {
      return cached;
    }

    TokenResponse token = requestToken(tokenEndpoint());
    if (token.getAccessToken() == null || token.getAccessToken().isEmpty()) {
      throw BpmError.create(DocuWareErrors.AUTH_TOKEN_REQUEST_FAILED)
          .withMessage("DocuWare returned an empty access token")
          .withAttribute("serverUrl", config.getServerUrl())
          .withAttribute("username", config.getUsername())
          .build();
    }

    Duration lifetime = Duration.ofSeconds(Math.max(token.getExpiresIn(), 0));
    Duration usable = lifetime.compareTo(EXPIRY_MARGIN) > 0 ? lifetime.minus(EXPIRY_MARGIN) : lifetime;
    accessToken = token.getAccessToken();
    expiresAt = Instant.now().plus(usable);
    return accessToken;
  }

  /**
   * Discovers the token endpoint the way DocuWare documents it: ask the platform which identity
   * service is responsible, then read that service's OpenID configuration. The result is cached for
   * the lifetime of this provider.
   */
  private URI tokenEndpoint() {
    URI cached = tokenEndpoint;
    if (cached != null) {
      return cached;
    }

    String infoUrl = config.platformUrl() + "/Home/IdentityServiceInfo";
    IdentityServiceInfo info = getJson(infoUrl, IdentityServiceInfo.class,
        DocuWareErrors.AUTH_DISCOVERY_FAILED);
    if (info.getIdentityServiceUrl() == null || info.getIdentityServiceUrl().isEmpty()) {
      throw BpmError.create(DocuWareErrors.AUTH_DISCOVERY_FAILED)
          .withMessage("DocuWare did not name an identity service")
          .withAttribute("url", infoUrl)
          .build();
    }

    String configUrl = trimTrailingSlash(info.getIdentityServiceUrl()) + "/.well-known/openid-configuration";
    OpenIdConfiguration openId = getJson(configUrl, OpenIdConfiguration.class,
        DocuWareErrors.AUTH_DISCOVERY_FAILED);
    if (openId.getTokenEndpoint() == null || openId.getTokenEndpoint().isEmpty()) {
      throw BpmError.create(DocuWareErrors.AUTH_DISCOVERY_FAILED)
          .withMessage("The DocuWare identity service publishes no token endpoint")
          .withAttribute("url", configUrl)
          .build();
    }

    URI endpoint = URI.create(openId.getTokenEndpoint());
    tokenEndpoint = endpoint;
    return endpoint;
  }

  private <T> T getJson(String url, Class<T> type, String errorCode) {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .timeout(config.getRequestTimeout())
        .header("Accept", "application/json")
        .GET()
        .build();

    HttpResponse<String> response = send(request, url);
    if (response.statusCode() / 100 != 2) {
      throw BpmError.create(errorCode)
          .withMessage("DocuWare answered " + response.statusCode() + " for " + url)
          .withAttribute("url", url)
          .withAttribute("statusCode", response.statusCode())
          .withAttribute("responseBody", truncate(response.body()))
          .build();
    }
    return parse(response.body(), type, url);
  }

  private TokenResponse requestToken(URI endpoint) {
    Map<String, String> form = new LinkedHashMap<>();
    form.put("grant_type", "password");
    form.put("scope", config.getScope());
    form.put("client_id", config.getClientId());
    form.put("username", config.getUsername());
    form.put("password", config.getPassword());

    HttpRequest request = HttpRequest.newBuilder(endpoint)
        .timeout(config.getRequestTimeout())
        .header("Accept", "application/json")
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString(urlEncode(form), StandardCharsets.UTF_8))
        .build();

    HttpResponse<String> response = send(request, endpoint.toString());
    if (response.statusCode() / 100 != 2) {
      // The body carries the OAuth error ("invalid_grant", ...) but never the password.
      throw BpmError.create(DocuWareErrors.AUTH_TOKEN_REQUEST_FAILED)
          .withMessage("DocuWare rejected the login of '" + config.getUsername() + "'")
          .withAttribute("tokenEndpoint", endpoint.toString())
          .withAttribute("username", config.getUsername())
          .withAttribute("statusCode", response.statusCode())
          .withAttribute("responseBody", truncate(response.body()))
          .build();
    }
    return parse(response.body(), TokenResponse.class, endpoint.toString());
  }

  private HttpResponse<String> send(HttpRequest request, String url) {
    try {
      return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw BpmError.create(DocuWareErrors.CONNECTION_FAILED)
          .withMessage("Cannot reach DocuWare at " + url)
          .withAttribute("url", url)
          .withCause(e)
          .build();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw BpmError.create(DocuWareErrors.CONNECTION_FAILED)
          .withMessage("The call to DocuWare was interrupted")
          .withAttribute("url", url)
          .withCause(e)
          .build();
    }
  }

  private <T> T parse(String body, Class<T> type, String url) {
    try {
      return mapper.readValue(body, type);
    } catch (IOException e) {
      throw BpmError.create(DocuWareErrors.RESPONSE_UNREADABLE)
          .withMessage("Cannot read the DocuWare answer of " + url)
          .withAttribute("url", url)
          .withAttribute("responseBody", truncate(body))
          .withCause(e)
          .build();
    }
  }

  private static String urlEncode(Map<String, String> form) {
    StringBuilder encoded = new StringBuilder();
    for (Map.Entry<String, String> entry : form.entrySet()) {
      if (encoded.length() > 0) {
        encoded.append('&');
      }
      encoded.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
          .append('=')
          .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
    }
    return encoded.toString();
  }

  private static String trimTrailingSlash(String url) {
    String trimmed = url.trim();
    while (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }

  /** Error attributes travel through the process, so keep the payload small. */
  static String truncate(String body) {
    if (body == null) {
      return "";
    }
    return body.length() <= 500 ? body : body.substring(0, 500) + "...";
  }
}
