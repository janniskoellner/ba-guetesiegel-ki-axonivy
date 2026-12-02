package kitamura.dealer;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ch.ivyteam.ivy.environment.Ivy;

/**
 * The three charts of the dealer dashboard, built out of the same orders and claims the tables below
 * them show.
 *
 * <p>
 * A chart is only ever a second reading of data that is already there: the figures come from
 * {@link DealerDashboard}, this class turns them into the Chart.js configuration (JSON) the
 * {@code p:chart} of the dialog binds to. PrimeFaces 15 dropped its Java chart models, so the JSON is
 * written here directly. That keeps the XHTML free of arithmetic and means the charts cannot drift
 * away from the tables.
 * </p>
 *
 * <p>
 * The charts have their aspect ratio switched off, so their height is the one the stylesheet gives
 * the surrounding box - see {@code dealer-dashboard.css}.
 * </p>
 */
public final class DashboardCharts {

  /** The colour the order volume is drawn in. */
  private static final String VOLUME_COLOUR = "#2a78d6";

  /** One colour per catalogue category, in the order the catalogue runs in. */
  private static final List<String> CATEGORY_COLOURS = Arrays.asList(
      "#2a78d6", "#1baf7a", "#eda100", "#e34948",
      "#4a3aa7", "#0f9bb5", "#8a5cd6", "#6b7a8f");

  private DashboardCharts() {}

  /**
   * The order volume of every month of the period, as bars.
   *
   * @param orders the whole order history, may be {@code null}
   * @param months how many months back the chart reaches
   * @return the model, never {@code null}
   */
  public static String volume(List<DashboardOrder> orders, int months) {
    YearMonth now = YearMonth.now();
    List<Object> labels = new ArrayList<>();
    Map<YearMonth, Double> sums = new LinkedHashMap<>();
    for (int offset = months - 1; offset >= 0; offset--) {
      YearMonth month = now.minusMonths(offset);
      sums.put(month, 0.0);
      labels.add(month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
          + " " + (month.getYear() % 100));
    }

    if (orders != null) {
      for (DashboardOrder order : orders) {
        LocalDate date = order.getOrderDate();
        if (date == null || order.getAmount() == null) {
          continue;
        }
        YearMonth month = YearMonth.from(date);
        if (sums.containsKey(month)) {
          sums.put(month, sums.get(month) + order.getAmount());
        }
      }
    }

    List<Number> values = new ArrayList<>();
    for (Double sum : sums.values()) {
      values.add(Math.round(sum * 100.0) / 100.0);
    }

    String dataSet = "{\"label\":" + json(Ivy.cms().co("/DealerPortal/Dashboard/Chart/VolumeSeries"))
        + ",\"data\":" + json(values)
        + ",\"backgroundColor\":" + json(VOLUME_COLOUR) + "}";
    String options = "{\"maintainAspectRatio\":false"
        + ",\"scales\":{\"y\":{\"beginAtZero\":true}}"
        + "," + legend(false, "top") + "}";
    return chart("bar", labels, dataSet, options);
  }

  /**
   * What the dealer ordered, split over the categories of the catalogue.
   *
   * <p>
   * The categories keep the order of the catalogue and every one of them is drawn, empty ones
   * included, so a category keeps its colour whatever period the dealer picks.
   * </p>
   *
   * @param orders the orders of the period, may be {@code null}
   * @return the model, never {@code null}
   */
  public static String categories(List<DashboardOrder> orders) {
    List<String> categories = ArticleCatalog.categories();
    Map<String, Double> sums = new LinkedHashMap<>();
    for (String category : categories) {
      sums.put(category, 0.0);
    }
    if (orders != null) {
      for (DashboardOrder order : orders) {
        String category = order.getCategory();
        if (category == null || order.getAmount() == null || !sums.containsKey(category)) {
          continue;
        }
        sums.put(category, sums.get(category) + order.getAmount());
      }
    }

    List<Number> values = new ArrayList<>();
    List<Object> labels = new ArrayList<>();
    List<String> colours = new ArrayList<>();
    int index = 0;
    for (Map.Entry<String, Double> entry : sums.entrySet()) {
      values.add(Math.round(entry.getValue() * 100.0) / 100.0);
      labels.add(entry.getKey());
      colours.add(CATEGORY_COLOURS.get(index % CATEGORY_COLOURS.size()));
      index++;
    }

    String dataSet = "{\"data\":" + json(values) + ",\"backgroundColor\":" + json(colours) + "}";
    String options = "{\"maintainAspectRatio\":false," + legend(true, "right") + "}";
    return chart("doughnut", labels, dataSet, options);
  }

  /**
   * How many warranty claims stand in which status, as horizontal bars.
   *
   * <p>
   * Horizontal, because the statuses are words: written along the y axis they stay readable without
   * being turned on their side.
   * </p>
   *
   * @param claims the claims of the dealer, may be {@code null}
   * @return the model, never {@code null}
   */
  public static String claims(List<DashboardClaim> claims) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (String status : DealerDashboard.CLAIM_STATUSES) {
      counts.put(status, 0);
    }
    if (claims != null) {
      for (DashboardClaim claim : claims) {
        String status = claim.getStatus();
        if (status != null && counts.containsKey(status)) {
          counts.put(status, counts.get(status) + 1);
        }
      }
    }

    List<Number> values = new ArrayList<>();
    List<Object> labels = new ArrayList<>();
    List<Object> colours = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
      values.add(entry.getValue());
      labels.add(DealerDashboard.claimStatusLabel(entry.getKey()));
      colours.add(claimColour(entry.getKey()));
    }

    String dataSet = "{\"label\":" + json(Ivy.cms().co("/DealerPortal/Dashboard/Chart/ClaimSeries"))
        + ",\"data\":" + json(values)
        + ",\"backgroundColor\":" + json(colours) + "}";
    String options = "{\"indexAxis\":\"y\",\"maintainAspectRatio\":false"
        + ",\"scales\":{\"x\":{\"beginAtZero\":true}}"
        + "," + legend(false, "top") + "}";
    return chart("bar", labels, dataSet, options);
  }

  /** The colour of a claim status, the same one its tag is drawn in. */
  private static String claimColour(String status) {
    if (DealerDashboard.CLAIM_CLOSED.equals(status)) {
      return "#1baf7a";
    }
    if (DealerDashboard.CLAIM_PARTS_SENT.equals(status)) {
      return "#2a78d6";
    }
    if (DealerDashboard.CLAIM_IN_REVIEW.equals(status)) {
      return "#eda100";
    }
    return "#e34948";
  }

  private static String legend(boolean display, String position) {
    return "\"plugins\":{\"legend\":{\"display\":" + display + ",\"position\":" + json(position) + "}}";
  }

  /** The complete Chart.js configuration {@code p:chart} expects as its value. */
  private static String chart(String type, List<?> labels, String dataSet, String options) {
    return "{\"type\":" + json(type)
        + ",\"data\":{\"labels\":" + json(labels) + ",\"datasets\":[" + dataSet + "]}"
        + ",\"options\":" + options + "}";
  }

  private static String json(List<?> values) {
    StringBuilder out = new StringBuilder("[");
    for (Object value : values) {
      if (out.length() > 1) {
        out.append(',');
      }
      out.append(value instanceof Number ? value.toString() : json(String.valueOf(value)));
    }
    return out.append(']').toString();
  }

  private static String json(String value) {
    if (value == null) {
      return "null";
    }
    StringBuilder out = new StringBuilder("\"");
    for (char c : value.toCharArray()) {
      switch (c) {
        case '"' -> out.append("\\\"");
        case '\\' -> out.append("\\\\");
        case '\n' -> out.append("\\n");
        case '\r' -> out.append("\\r");
        case '\t' -> out.append("\\t");
        default -> {
          if (c < 0x20) {
            out.append(String.format("\\u%04x", (int) c));
          } else {
            out.append(c);
          }
        }
      }
    }
    return out.append('"').toString();
  }
}
