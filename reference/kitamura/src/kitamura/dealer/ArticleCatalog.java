package kitamura.dealer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The articles a dealer can order, and the search behind the article picker of the order dialog.
 *
 * <p>
 * <b>PoC.</b> The catalogue is a fixed list in this class and stands in for the article master data
 * of the ERP. Everything the dialog needs from an article - number, name, description, category,
 * unit and the list price of one unit - is already in the shape the dialog works with, so replacing
 * this class with a real lookup means replacing {@link #search(String, String)} and
 * {@link #categories()} and nothing else.
 * </p>
 *
 * <p>
 * The catalogue answers <em>list</em> prices, the same for everybody. What a single dealer pays is
 * the list price less the discount that dealer was granted - see {@link DealerPricing}.
 * </p>
 */
public final class ArticleCatalog {

  private static final List<Article> ARTICLES = catalogue();

  private ArticleCatalog() {}

  /**
   * Answers the articles that match what the dealer typed and the category the dealer filtered on.
   *
   * <p>
   * Every word of the query has to appear somewhere in the article - in its number, its name, its
   * description or its category - so that typing "coolant pump" narrows the list down instead of
   * widening it. The search is case insensitive. A blank query answers every article, a blank
   * category every category; the two conditions hold at the same time.
   * </p>
   *
   * @param query what the dealer typed in, may be {@code null} or blank
   * @param category the category to stay in, may be {@code null} or blank for all of them
   * @return the matching articles, never {@code null}
   */
  public static List<Article> search(String query, String category) {
    String[] words = words(query);
    List<Article> hits = new ArrayList<>();
    for (Article article : ARTICLES) {
      if (inCategory(article, category) && matchesAll(article, words)) {
        hits.add(article);
      }
    }
    return hits;
  }

  /**
   * Answers the categories of the catalogue, in the order the catalogue runs in, each one once.
   *
   * @return the categories to offer as the filter, never {@code null}
   */
  public static List<String> categories() {
    List<String> categories = new ArrayList<>();
    for (Article article : ARTICLES) {
      if (article.getCategory() != null && !categories.contains(article.getCategory())) {
        categories.add(article.getCategory());
      }
    }
    return categories;
  }

  /**
   * Answers the article with that number.
   *
   * @param articleNumber the number to look for, may be {@code null}
   * @return the article, or {@code null} if the catalogue does not know the number
   */
  public static Article find(String articleNumber) {
    if (articleNumber == null) {
      return null;
    }
    for (Article article : ARTICLES) {
      if (articleNumber.equals(article.getArticleNumber())) {
        return article;
      }
    }
    return null;
  }

  private static String[] words(String query) {
    if (query == null || query.trim().isEmpty()) {
      return new String[0];
    }
    return query.trim().toLowerCase(Locale.ROOT).split("\\s+");
  }

  private static boolean inCategory(Article article, String category) {
    if (category == null || category.trim().isEmpty()) {
      return true;
    }
    return category.equals(article.getCategory());
  }

  private static boolean matchesAll(Article article, String[] words) {
    String haystack = searchable(article);
    for (String word : words) {
      if (!haystack.contains(word)) {
        return false;
      }
    }
    return true;
  }

  private static String searchable(Article article) {
    return (text(article.getArticleNumber()) + " " + text(article.getName()) + " "
        + text(article.getDescription()) + " " + text(article.getCategory()))
            .toLowerCase(Locale.ROOT);
  }

  private static String text(String value) {
    return value == null ? "" : value;
  }

  // --- the catalogue --------------------------------------------------------------------------

  /** The categories, one per range of article numbers. */
  private static final String TOOLING = "Tooling";
  private static final String COOLANT = "Coolant and chips";
  private static final String LUBRICATION = "Lubrication";
  private static final String DRIVES = "Drives and guides";
  private static final String TOOL_CHANGER = "Tool changer";
  private static final String ELECTRICS = "Electrics";
  private static final String SAFETY = "Safety";
  private static final String PNEUMATICS = "Pneumatics";

  /** The units a price refers to. */
  private static final String PIECE = "piece";
  private static final String SET = "set";
  private static final String PACK = "pack";
  private static final String CANISTER = "canister";
  private static final String CARTRIDGE = "cartridge";

  private static List<Article> catalogue() {
    return Arrays.asList(
        article("KIT-1001", "Tool holder BT40", "Tool holder BT40, collet chuck, balanced G2.5", TOOLING, PIECE, 189.00),
        article("KIT-1002", "Tool holder BT50", "Tool holder BT50, collet chuck, balanced G2.5", TOOLING, PIECE, 264.50),
        article("KIT-1010", "Pull stud BT40", "Pull stud BT40, 45 degree, set of 10", TOOLING, SET, 96.00),
        article("KIT-1204", "Collet set ER32", "Collet set ER32, 3 to 20 mm, 18 pieces", TOOLING, SET, 312.75),
        article("KIT-2100", "Coolant pump 0.75 kW", "Coolant pump 0.75 kW, 400 V, for machining centre", COOLANT, PIECE, 845.00),
        article("KIT-2110", "Coolant filter cartridge", "Coolant filter cartridge 50 micron, pack of 5", COOLANT, PACK, 74.90),
        article("KIT-2205", "Chip conveyor belt", "Chip conveyor belt, hinged steel, 2400 mm", COOLANT, PIECE, 1290.00),
        article("KIT-3050", "Way lube oil 20 l", "Way lube oil ISO VG 68, canister of 20 litres", LUBRICATION, CANISTER, 128.40),
        article("KIT-3060", "Spindle grease cartridge", "Spindle grease cartridge 400 g, high speed bearings", LUBRICATION, CARTRIDGE, 58.20),
        article("KIT-4020", "Linear guide carriage", "Linear guide carriage size 35, preloaded", DRIVES, PIECE, 236.00),
        article("KIT-4035", "Ball screw 40x10", "Ball screw 40x10, 1200 mm, C3 accuracy", DRIVES, PIECE, 1875.00),
        article("KIT-5010", "ATC gripper arm", "Automatic tool changer gripper arm, BT40 magazine", TOOL_CHANGER, PIECE, 1420.00),
        article("KIT-5025", "Tool magazine chain link", "Tool magazine chain link, 24 pocket carousel", TOOL_CHANGER, PIECE, 187.50),
        article("KIT-6001", "Spindle encoder", "Spindle encoder 1024 pulses, with cable set", ELECTRICS, PIECE, 692.00),
        article("KIT-6015", "Operator panel membrane", "Operator panel membrane keypad, Kitamura Arumatik", ELECTRICS, PIECE, 415.00),
        article("KIT-6110", "Work light LED", "Machine work light LED 24 V, splash proof", ELECTRICS, PIECE, 89.90),
        article("KIT-7002", "Door interlock switch", "Safety door interlock switch, guard locking", SAFETY, PIECE, 143.60),
        article("KIT-7015", "Light curtain 600 mm", "Safety light curtain 600 mm, type 4, with mounting", SAFETY, PIECE, 1085.00),
        article("KIT-8004", "Air filter regulator", "Air filter regulator unit 1/2 inch, with gauge", PNEUMATICS, PIECE, 156.30),
        article("KIT-8020", "Air blow nozzle kit", "Air blow nozzle kit for spindle taper cleaning", PNEUMATICS, SET, 212.80));
  }

  private static Article article(String number, String name, String description, String category,
      String unit, double listPrice) {
    Article article = new Article();
    article.setArticleNumber(number);
    article.setName(name);
    article.setDescription(description);
    article.setCategory(category);
    article.setUnit(unit);
    article.setUnitPrice(listPrice);
    return article;
  }
}
