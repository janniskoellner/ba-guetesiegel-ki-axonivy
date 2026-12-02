package kitamura.mail;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.environment.Ivy;
import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.ContentType;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.internet.MimeUtility;
import jakarta.mail.search.FlagTerm;
import kitamura.mail.dto.InvoiceMail;

/**
 * Reads incoming invoices from an IMAP or POP3 mailbox.
 *
 * <p>
 * Typical use from a process step:
 * </p>
 *
 * <pre>
 * List&lt;InvoiceMail&gt; invoices = MailboxReader.fromVariables().readInvoiceMails();
 * </pre>
 *
 * <p>
 * Only PDF attachments are taken; the mail body and every other attachment are read for context but
 * never turned into an invoice. Each PDF becomes its own {@link InvoiceMail}, so a mail with three
 * invoices starts three processes.
 * </p>
 *
 * <p>
 * A mail is marked as processed as soon as its attachments were written to disk. Which mark that is
 * depends on the configuration:
 * </p>
 * <ul>
 * <li>{@code Mailbox.ProcessedFolder} set: the mail is moved to that folder, which keeps the polled
 * folder to the mails still waiting.</li>
 * <li>{@code Mailbox.DeleteAfterRead} on: the mail is deleted. POP3 requires this, as it has
 * neither flags nor folders.</li>
 * <li>Neither: the mail is flagged {@code SEEN} and stays where it is.</li>
 * </ul>
 *
 * <p>
 * Mails without a PDF are marked too, otherwise every poll would read them again. Because the mark
 * is set before the invoice process starts, a failure between the two loses the mail - acceptable
 * for the poller, and the reason each skipped or failed mail is logged.
 * </p>
 */
public class MailboxReader {

  private static final String PDF_SUFFIX = ".pdf";
  private static final String PDF_MIME_TYPE = "application/pdf";

  private final MailboxConfig config;

  public MailboxReader(MailboxConfig config) {
    this.config = config;
  }

  /**
   * A reader for the {@code Mailbox.*} Ivy variables. A configuration change in the Engine Cockpit
   * is picked up on the next call.
   *
   * @return the reader
   * @throws BpmError {@link MailErrors#CONFIG_INCOMPLETE} when a mandatory variable is empty
   */
  public static MailboxReader fromVariables() {
    return new MailboxReader(MailboxConfig.fromVariables());
  }

  public MailboxConfig getConfig() {
    return config;
  }

  /**
   * Reads at most {@code Mailbox.MaxMessages} unprocessed mails and returns one entry per PDF
   * attachment.
   *
   * @return the invoices found, in the order the mails arrived; never {@code null}
   * @throws BpmError {@link MailErrors#CONNECTION_FAILED} when the mailbox is unreachable,
   *         {@link MailErrors#READ_FAILED} when a mail cannot be read
   */
  public List<InvoiceMail> readInvoiceMails() {
    List<InvoiceMail> invoices = new ArrayList<>();
    Store store = connect();
    try {
      Folder folder = open(store);
      try {
        Folder processed = openProcessed(store);
        Message[] messages = unprocessed(folder);
        int count = Math.min(messages.length, config.getMaxMessages());
        Ivy.log().info("Mailbox " + config + " holds " + messages.length
            + " unprocessed mail(s), reading " + count);

        for (int i = 0; i < count; i++) {
          Message message = messages[i];
          List<InvoiceMail> ofMessage = read(message);
          if (ofMessage.isEmpty()) {
            Ivy.log().info("Mail '" + subjectOf(message) + "' carries no PDF and is skipped");
          }
          invoices.addAll(ofMessage);
          markProcessed(message, folder, processed);
        }
      } finally {
        close(folder);
      }
    } finally {
      close(store);
    }
    return invoices;
  }

  private Store connect() {
    String protocol = config.getProtocol();
    Properties props = new Properties();
    props.put("mail.store.protocol", protocol);
    props.put("mail." + protocol + ".host", config.getHost());
    props.put("mail." + protocol + ".port", String.valueOf(config.getPort()));
    props.put("mail." + protocol + ".connectiontimeout",
        String.valueOf(config.getConnectTimeout().toMillis()));
    props.put("mail." + protocol + ".timeout", String.valueOf(config.getReadTimeout().toMillis()));
    if (config.isSecure()) {
      props.put("mail." + protocol + ".ssl.enable", "true");
    } else if (config.isStartTls()) {
      props.put("mail." + protocol + ".starttls.enable", "true");
      props.put("mail." + protocol + ".starttls.required", "true");
    }

    try {
      Store store = Session.getInstance(props).getStore(protocol);
      store.connect(config.getHost(), config.getPort(), config.getUsername(), config.getPassword());
      return store;
    } catch (MessagingException e) {
      throw BpmError.create(MailErrors.CONNECTION_FAILED)
          .withMessage("Cannot open the mailbox at " + config.getHost() + ":" + config.getPort())
          .withAttribute("protocol", protocol)
          .withAttribute("host", config.getHost())
          .withAttribute("port", config.getPort())
          .withAttribute("username", config.getUsername())
          .withAttribute("password", config.describePassword())
          .withCause(e)
          .build();
    }
  }

  private Folder open(Store store) {
    try {
      Folder folder = store.getFolder(config.getFolder());
      if (!folder.exists()) {
        throw BpmError.create(MailErrors.CONFIG_INCOMPLETE)
            .withMessage("The mailbox has no folder '" + config.getFolder() + "'")
            .withAttribute("variable", "Mailbox.Folder")
            .build();
      }
      // READ_WRITE, because the reader flags every mail it took as processed.
      folder.open(Folder.READ_WRITE);
      return folder;
    } catch (MessagingException e) {
      throw BpmError.create(MailErrors.CONNECTION_FAILED)
          .withMessage("Cannot open the folder '" + config.getFolder() + "'")
          .withAttribute("folder", config.getFolder())
          .withCause(e)
          .build();
    }
  }

  /**
   * The folder read mails are moved to, or {@code null} when they stay in the polled folder. It is
   * created when the mailbox does not have it yet, so the poller works on a fresh mailbox without
   * anybody preparing it.
   */
  private Folder openProcessed(Store store) {
    if (!config.hasProcessedFolder()) {
      return null;
    }
    String name = config.getProcessedFolder();
    try {
      Folder folder = store.getFolder(name);
      if (!folder.exists()) {
        if (!folder.create(Folder.HOLDS_MESSAGES)) {
          throw BpmError.create(MailErrors.CONNECTION_FAILED)
              .withMessage("The mailbox refused to create the folder '" + name + "'")
              .withAttribute("variable", "Mailbox.ProcessedFolder")
              .build();
        }
        Ivy.log().info("Created the folder '" + name + "' for the mails that were read");
      }
      // Not opened: copyMessages writes into a closed folder, which keeps one connection free.
      return folder;
    } catch (MessagingException e) {
      throw BpmError.create(MailErrors.CONNECTION_FAILED)
          .withMessage("Cannot open the folder '" + name + "' the read mails are moved to")
          .withAttribute("folder", name)
          .withCause(e)
          .build();
    }
  }

  private Message[] unprocessed(Folder folder) {
    try {
      if (config.isPop3()) {
        // POP3 keeps no flags: every mail still on the server is one this poller has not read,
        // because a read mail is deleted right away.
        return folder.getMessages();
      }
      if (config.hasProcessedFolder()) {
        // A read mail leaves the folder, so whatever is still in it is unread work - even a mail
        // somebody opened in their mail client, which the seen flag would have hidden for good.
        return folder.getMessages();
      }
      return folder.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
    } catch (MessagingException e) {
      throw BpmError.create(MailErrors.READ_FAILED)
          .withMessage("Cannot list the mails of '" + config.getFolder() + "'")
          .withAttribute("folder", config.getFolder())
          .withCause(e)
          .build();
    }
  }

  private List<InvoiceMail> read(Message message) {
    try {
      List<Part> pdfs = new ArrayList<>();
      collectPdfParts(message, pdfs);
      if (pdfs.isEmpty()) {
        return List.of();
      }

      String subject = message.getSubject();
      String sender = senderOf(message);
      Date receivedAt = message.getReceivedDate();
      String messageId = headerOf(message, "Message-ID");
      String body = plainTextBodyOf(message);

      List<InvoiceMail> invoices = new ArrayList<>();
      for (Part pdf : pdfs) {
        String fileName = fileNameOf(pdf);
        InvoiceMail invoice = new InvoiceMail();
        invoice.setMessageId(messageId);
        invoice.setSubject(subject);
        invoice.setSender(sender);
        invoice.setReceivedAt(receivedAt == null ? null : receivedAt.toInstant());
        invoice.setBody(body);
        invoice.setFileName(fileName == null ? "invoice.pdf" : fileName);
        invoice.setDocument(toTempFile(pdf));
        invoices.add(invoice);
      }
      return invoices;
    } catch (MessagingException | IOException e) {
      throw BpmError.create(MailErrors.READ_FAILED)
          .withMessage("Cannot read the mail '" + subjectOf(message) + "'")
          .withAttribute("folder", config.getFolder())
          .withCause(e)
          .build();
    }
  }

  /** Walks the MIME tree - nested multiparts and forwarded mails included - and picks the PDFs. */
  private void collectPdfParts(Part part, List<Part> found) throws MessagingException, IOException {
    if (part.isMimeType("multipart/*")) {
      Multipart multipart = multipartOf(part);
      for (int i = 0; i < multipart.getCount(); i++) {
        collectPdfParts(multipart.getBodyPart(i), found);
      }
      return;
    }
    if (part.isMimeType("message/rfc822")) {
      collectPdfParts(nestedMessageOf(part), found);
      return;
    }
    if (isPdf(part)) {
      found.add(part);
    }
  }

  /**
   * The parts of a multipart, parsed from the raw stream instead of taken from
   * {@link Part#getContent()}.
   *
   * <p>
   * {@code getContent()} hands the parsing to the activation framework, which looks its handlers up
   * in the {@code META-INF/mailcap} of whatever the thread context class loader happens to see. In
   * the Engine that loader is the OSGi one, which does not reach the mail implementation of this
   * project, so the framework falls back to returning the undecoded stream and every cast to
   * {@link Multipart} fails. Parsing the data source keeps the whole MIME handling inside the mail
   * implementation, where no lookup is needed.
   * </p>
   */
  private static Multipart multipartOf(Part part) throws MessagingException {
    return new MimeMultipart(part.getDataHandler().getDataSource());
  }

  /** A forwarded mail, parsed from the raw stream - see {@link #multipartOf(Part)}. */
  private static Part nestedMessageOf(Part part) throws MessagingException, IOException {
    return new MimeMessage(Session.getInstance(new Properties()), part.getInputStream());
  }

  private boolean isPdf(Part part) throws MessagingException {
    String fileName = fileNameOf(part);
    if (fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(PDF_SUFFIX)) {
      return true;
    }
    // Some senders leave the file name out and only declare the content type.
    return part.isMimeType(PDF_MIME_TYPE);
  }

  private String plainTextBodyOf(Part part) throws MessagingException, IOException {
    if (part.isMimeType("text/plain")) {
      // Read as bytes, not through getContent(): without a content handler that call returns the
      // stream itself and toString() would put its object id into the body - see multipartOf.
      try (InputStream content = part.getInputStream()) {
        return new String(content.readAllBytes(), charsetOf(part));
      }
    }
    if (part.isMimeType("multipart/*")) {
      Multipart multipart = multipartOf(part);
      for (int i = 0; i < multipart.getCount(); i++) {
        String body = plainTextBodyOf(multipart.getBodyPart(i));
        if (body != null) {
          return body;
        }
      }
    }
    return null;
  }

  /** The charset the part declares, or UTF-8 when it declares none or one this JVM does not know. */
  private static Charset charsetOf(Part part) throws MessagingException {
    String name = new ContentType(part.getContentType()).getParameter("charset");
    if (name == null || name.isBlank()) {
      return StandardCharsets.UTF_8;
    }
    try {
      return Charset.forName(MimeUtility.javaCharset(name.trim()));
    } catch (IllegalArgumentException e) {
      Ivy.log().warn("The mail declares the unknown charset '" + name + "', reading it as UTF-8", e);
      return StandardCharsets.UTF_8;
    }
  }

  private File toTempFile(Part part) throws MessagingException, IOException {
    File temp = File.createTempFile("invoice_", PDF_SUFFIX);
    try (InputStream content = part.getInputStream()) {
      Files.copy(content, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
    return temp;
  }

  /**
   * Marks the mail so the next poll skips it: moved to {@code processed} when the mailbox has such
   * a folder, deleted when {@code Mailbox.DeleteAfterRead} asks for the mail to go (which POP3
   * always does), and otherwise flagged as seen.
   *
   * @param message the mail that was read
   * @param source the polled folder, open for writing
   * @param processed the folder the mail is moved to, or {@code null} to leave it in {@code source}
   */
  private void markProcessed(Message message, Folder source, Folder processed) {
    try {
      if (processed != null) {
        // Copy plus DELETED is the move every store understands; the expunge in close() then drops
        // the original. Seen first, so the mail does not show up as new in the target folder.
        message.setFlag(Flags.Flag.SEEN, true);
        source.copyMessages(new Message[] {message}, processed);
        message.setFlag(Flags.Flag.DELETED, true);
      } else if (config.isDeleteAfterRead()) {
        message.setFlag(Flags.Flag.DELETED, true);
      } else {
        message.setFlag(Flags.Flag.SEEN, true);
      }
    } catch (MessagingException e) {
      throw BpmError.create(MailErrors.READ_FAILED)
          .withMessage("Cannot mark the mail '" + subjectOf(message)
              + "' as processed; it would be read again on the next poll")
          .withAttribute("folder", config.getFolder())
          .withAttribute("processedFolder",
              config.hasProcessedFolder() ? config.getProcessedFolder() : "")
          .withCause(e)
          .build();
    }
  }

  private static String senderOf(Message message) throws MessagingException {
    Address[] from = message.getFrom();
    if (from == null || from.length == 0) {
      return null;
    }
    if (from[0] instanceof InternetAddress) {
      return ((InternetAddress) from[0]).getAddress();
    }
    return from[0].toString();
  }

  private static String headerOf(Message message, String name) throws MessagingException {
    String[] values = message.getHeader(name);
    return values == null || values.length == 0 ? null : values[0];
  }

  private static String fileNameOf(Part part) throws MessagingException {
    String fileName = part.getFileName();
    if (fileName == null) {
      return null;
    }
    try {
      return MimeUtility.decodeText(fileName);
    } catch (IOException e) {
      // An undecodable name is still a usable name; only the umlauts are off.
      return fileName;
    }
  }

  /** Only used for log and error messages, so an unreadable subject must not mask the real cause. */
  private static String subjectOf(Message message) {
    try {
      return message.getSubject();
    } catch (MessagingException e) {
      return "?";
    }
  }

  private void close(Folder folder) {
    try {
      // expunge, so mails flagged as deleted really leave the mailbox
      folder.close(true);
    } catch (MessagingException e) {
      Ivy.log().warn("Cannot close the folder '" + config.getFolder() + "'", e);
    }
  }

  private void close(Store store) {
    try {
      store.close();
    } catch (MessagingException e) {
      Ivy.log().warn("Cannot close the connection to " + config.getHost(), e);
    }
  }
}
