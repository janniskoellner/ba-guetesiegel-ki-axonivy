package kitamura.idp.internal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Minimal {@code multipart/form-data} writer.
 *
 * <p>
 * The JDK HTTP client has no multipart support and Ivy ships no multipart body writer for outgoing
 * calls, so the few lines needed for the natif.ai upload live here. Parts are buffered in memory,
 * which is fine for invoice-sized documents.
 * </p>
 */
public final class MultipartBody {

  private static final String CRLF = "\r\n";

  private final String boundary;
  private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

  public MultipartBody() {
    this("KitamuraIdp" + UUID.randomUUID().toString().replace("-", ""));
  }

  MultipartBody(String boundary) {
    this.boundary = boundary;
  }

  /**
   * Appends a plain form field, e.g. the JSON of the workflow parameters.
   *
   * @param name form field name
   * @param value the field value, sent as UTF-8 text
   * @return this instance
   */
  public MultipartBody addField(String name, String value) {
    write("--" + boundary + CRLF);
    write("Content-Disposition: form-data; name=\"" + escape(name) + "\"" + CRLF);
    write(CRLF);
    write(value == null ? "" : value);
    write(CRLF);
    return this;
  }

  /**
   * Appends a file part.
   *
   * @param name form field name, e.g. {@code file}
   * @param fileName file name sent in the {@code Content-Disposition} header
   * @param contentType MIME type of the part
   * @param content the part payload
   * @return this instance
   */
  public MultipartBody addPart(String name, String fileName, String contentType, byte[] content) {
    write("--" + boundary + CRLF);
    write("Content-Disposition: form-data; name=\"" + escape(name) + "\"; filename=\""
        + escape(fileName) + "\"" + CRLF);
    write("Content-Type: " + contentType + CRLF);
    write(CRLF);
    writeBytes(content);
    write(CRLF);
    return this;
  }

  /** The value for the {@code Content-Type} request header, including the generated boundary. */
  public String contentType() {
    return "multipart/form-data; boundary=" + boundary;
  }

  /** Serialises the body and closes it with the final boundary. */
  public byte[] toByteArray() {
    ByteArrayOutputStream complete = new ByteArrayOutputStream(buffer.size() + boundary.length() + 8);
    writeBytes(complete, buffer.toByteArray());
    writeBytes(complete, ("--" + boundary + "--" + CRLF).getBytes(StandardCharsets.UTF_8));
    return complete.toByteArray();
  }

  private void write(String text) {
    writeBytes(text.getBytes(StandardCharsets.UTF_8));
  }

  private void writeBytes(byte[] bytes) {
    writeBytes(buffer, bytes);
  }

  private static void writeBytes(ByteArrayOutputStream target, byte[] bytes) {
    try {
      target.write(bytes);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot assemble the multipart body", e);
    }
  }

  /** Keeps a file name with quotes or line breaks in it from corrupting the part headers. */
  private static String escape(String value) {
    if (value == null) {
      return "";
    }
    return value.replace("\r", "").replace("\n", "").replace("\"", "\\\"");
  }
}
