package kitamura.mail.dto;

import java.io.File;
import java.io.Serializable;
import java.time.Instant;

/**
 * One PDF attachment found in the invoice mailbox, together with the mail it arrived with.
 *
 * <p>
 * The reader produces <b>one instance per PDF</b>, not per mail: a mail carrying three invoices
 * becomes three instances that share subject, sender and message id. That is the shape the poller
 * process needs, because it starts one invoice process per document.
 * </p>
 *
 * <p>
 * {@link #getDocument()} points at a temporary file the reader wrote. Whoever consumes the document
 * owns it from then on - the reader never deletes it.
 * </p>
 */
public class InvoiceMail implements Serializable {

  private static final long serialVersionUID = 1L;

  private String messageId;
  private String subject;
  private String sender;
  private Instant receivedAt;
  private String body;
  private String fileName;
  private File document;

  /** {@code Message-ID} header of the mail; may be {@code null} for servers that omit it. */
  public String getMessageId() {
    return messageId;
  }

  public void setMessageId(String messageId) {
    this.messageId = messageId;
  }

  public String getSubject() {
    return subject;
  }

  public void setSubject(String subject) {
    this.subject = subject;
  }

  /** Address of the first sender of the mail, e.g. {@code supplier@example.com}. */
  public String getSender() {
    return sender;
  }

  public void setSender(String sender) {
    this.sender = sender;
  }

  public Instant getReceivedAt() {
    return receivedAt;
  }

  public void setReceivedAt(Instant receivedAt) {
    this.receivedAt = receivedAt;
  }

  /** Plain text body of the mail; {@code null} when the mail was HTML only. */
  public String getBody() {
    return body;
  }

  public void setBody(String body) {
    this.body = body;
  }

  /** Name of the attachment as it was sent, e.g. {@code invoice-4711.pdf}. */
  public String getFileName() {
    return fileName;
  }

  public void setFileName(String fileName) {
    this.fileName = fileName;
  }

  /** The PDF, written to a temporary file. */
  public File getDocument() {
    return document;
  }

  public void setDocument(File document) {
    this.document = document;
  }

  @Override
  public String toString() {
    return "InvoiceMail[fileName=" + fileName + ", sender=" + sender + ", subject=" + subject + "]";
  }
}
