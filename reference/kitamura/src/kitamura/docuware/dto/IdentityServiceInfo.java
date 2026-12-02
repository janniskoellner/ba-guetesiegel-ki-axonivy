package kitamura.docuware.dto;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Answer of {@code /DocuWare/Platform/Home/IdentityServiceInfo}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityServiceInfo implements Serializable {

  private static final long serialVersionUID = 1L;

  @JsonProperty("IdentityServiceUrl")
  private String identityServiceUrl;

  @JsonProperty("RefreshTokenSupported")
  private boolean refreshTokenSupported;

  public String getIdentityServiceUrl() {
    return identityServiceUrl;
  }

  public void setIdentityServiceUrl(String identityServiceUrl) {
    this.identityServiceUrl = identityServiceUrl;
  }

  public boolean isRefreshTokenSupported() {
    return refreshTokenSupported;
  }

  public void setRefreshTokenSupported(boolean refreshTokenSupported) {
    this.refreshTokenSupported = refreshTokenSupported;
  }
}
