package kitamura.docuware.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The parts of {@code /.well-known/openid-configuration} this connector uses. The identity service
 * publishes many more entries; they are ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenIdConfiguration implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("issuer")
  private String issuer;

  @JsonProperty("token_endpoint")
  private String tokenEndpoint;

  public String getIssuer() {
    return issuer;
  }

  public void setIssuer(String issuer) {
    this.issuer = issuer;
  }

  public String getTokenEndpoint() {
    return tokenEndpoint;
  }

  public void setTokenEndpoint(String tokenEndpoint) {
    this.tokenEndpoint = tokenEndpoint;
  }
}
