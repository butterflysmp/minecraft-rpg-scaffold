import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * DOES A CRAFTING GRID ALREADY MAKE SOMETHING? (the seat's F18 (a), 2026-12-06: "the recipe-clash check becomes a
 * committed, re-runnable tool with its three controls"). Until now the answer for the Slingshot's grid was an agent's
 * scratch checker, recorded in {@code docs/accounts/ranger-rework-reads.md} R7 (c) and never committed.
 *
 * <pre>
 *   java scripts/RecipeClash.java &lt;server-jar&gt; &lt;content-recipes-dir&gt; &lt;row&gt;... KEY=ns:item ...
 *   java scripts/RecipeClash.java run/versions/26.3/paper-26.3.jar paper/src/main/resources/content/recipes \
 *        " T" "SL" T=minecraft:string S=minecraft:stick L=minecraft:leather
 * </pre>
 *
 * <p>Rows are the grid as a player lays it out (a space is an empty cell); each KEY names one item. The grid is checked
 * against:
 * <ul>
 *   <li>every {@code crafting_shaped} recipe in the server jar: same trimmed size, each cell's ingredient (an item, a list,
 *       or an item tag followed through nested tags) holding the grid's item, blanks matching blanks, as laid out AND
 *       mirrored left to right (vanilla's {@code ShapedRecipePattern} tries both);</li>
 *   <li>every {@code crafting_shapeless} recipe: the same number of items, matched one to one;</li>
 *   <li>every recipe under the content folder ({@code shape:} and {@code ingredients:}, our only format; shaped, and tried
 *       mirrored too, since {@code RecipeRegistrar} registers Bukkit shaped recipes).</li>
 * </ul>
 * Every OTHER recipe type in the jar (the special crafting types, transmute, smithing, cooking, stonecutting) is
 * COUNTED and named in the output and NOT checked: say so wherever its verdict is quoted.
 *
 * <p><b>THREE CONTROLS, RUN FIRST, EACH OF WHICH MUST MATCH</b>, or the tool prints {@code BLIND} and exits 3 without a
 * verdict (the agent's three, R7 (c)):
 * <ul>
 *   <li>{@code carrot_on_a_stick}, laid out MIRRORED ({@code " #" / "X "}): a shaped match reached only through the
 *       mirror;</li>
 *   <li>{@code fermented_spider_eye}: a shapeless match by items;</li>
 *   <li>{@code mushroom_stew}: a shapeless match reached only through an item tag ({@code #minecraft:mushrooms}).</li>
 * </ul>
 * Exit 0 with {@code NO CLASH}; exit 1 with {@code CLASH} and each recipe matched; exit 2 on bad arguments.
 */
public class RecipeClash {

    record Grid(List<String> rows, Map<Character, String> key) {}

    record Shaped(String id, List<String> pattern, Map<Character, Set<String>> key) {}

    record Shapeless(String id, List<Set<String>> ingredients) {}

    static final Map<String, List<String>> TAGS = new HashMap<>();
    static final List<Shaped> SHAPED = new ArrayList<>();
    static final List<Shapeless> SHAPELESS = new ArrayList<>();
    static final Map<String, Integer> UNCHECKED = new TreeMap<>();

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("usage: RecipeClash <server-jar> <content-recipes-dir> <row>... KEY=ns:item ...");
            System.exit(2);
        }
        Path jar = Path.of(args[0]);
        Path content = Path.of(args[1]);
        List<String> rows = new ArrayList<>();
        Map<Character, String> key = new LinkedHashMap<>();
        for (int i = 2; i < args.length; i++) {
            String a = args[i];
            if (a.length() >= 3 && a.charAt(1) == '=' && a.contains(":")) key.put(a.charAt(0), a.substring(2));
            else rows.add(a);
        }
        Grid grid = new Grid(rows, key);
        for (String row : rows) {
            for (char c : row.toCharArray()) {
                if (c != ' ' && !key.containsKey(c)) {
                    System.err.println("cell '" + c + "' has no KEY=ns:item");
                    System.exit(2);
                }
            }
        }

        loadJar(jar);
        int vanillaShaped = SHAPED.size();
        int ours = loadContent(content);
        System.out.println("read: " + vanillaShaped + " shaped and " + SHAPELESS.size() + " shapeless vanilla recipes, "
                + TAGS.size() + " item tags, " + ours + " content recipes");
        System.out.println("NOT CHECKED (other types): " + UNCHECKED);

        // THE CONTROLS. Each must match exactly the recipe named, or the instrument is blind.
        boolean blind = false;
        blind |= !control("carrot_on_a_stick (shaped, through the mirror)", "minecraft:carrot_on_a_stick",
                new Grid(List.of(" #", "X "), Map.of('#', "minecraft:fishing_rod", 'X', "minecraft:carrot")));
        blind |= !control("fermented_spider_eye (shapeless)", "minecraft:fermented_spider_eye",
                new Grid(List.of("EBU"), Map.of('E', "minecraft:spider_eye", 'B', "minecraft:brown_mushroom",
                        'U', "minecraft:sugar")));
        blind |= !control("mushroom_stew (shapeless, through #minecraft:mushrooms)", "minecraft:mushroom_stew",
                new Grid(List.of("RBW"), Map.of('R', "minecraft:red_mushroom", 'B', "minecraft:brown_mushroom",
                        'W', "minecraft:bowl")));
        if (blind) {
            System.out.println("BLIND: a control did not match; no verdict is given");
            System.exit(3);
        }

        List<String> clashes = matches(grid);
        System.out.println("grid: " + rows + " " + key);
        if (clashes.isEmpty()) {
            System.out.println("NO CLASH");
            System.exit(0);
        }
        System.out.println("CLASH: " + clashes);
        System.exit(1);
    }

    static boolean control(String label, String expect, Grid g) {
        List<String> hit = matches(g);
        boolean ok = hit.contains(expect);
        System.out.println("control: " + (ok ? "MATCH " : "MISS  ") + label + " -> " + hit);
        return ok;
    }

    /** Every recipe id the grid makes, vanilla and ours. */
    static List<String> matches(Grid g) {
        List<String> cells = trim(g.rows());
        List<String> found = new ArrayList<>();
        for (Shaped s : SHAPED) {
            List<String> p = trim(s.pattern());
            if (shapedMatch(cells, g.key(), p, s.key(), false) || shapedMatch(cells, g.key(), p, s.key(), true)) {
                found.add(s.id());
            }
        }
        List<String> items = new ArrayList<>();
        for (String row : g.rows()) for (char c : row.toCharArray()) if (c != ' ') items.add(g.key().get(c));
        for (Shapeless s : SHAPELESS) if (shapelessMatch(items, s.ingredients())) found.add(s.id());
        return found;
    }

    static boolean shapedMatch(List<String> grid, Map<Character, String> gridKey, List<String> pattern,
                               Map<Character, Set<String>> key, boolean mirror) {
        if (grid.size() != pattern.size() || grid.get(0).length() != pattern.get(0).length()) return false;
        int w = grid.get(0).length();
        for (int r = 0; r < grid.size(); r++) {
            for (int c = 0; c < w; c++) {
                char gc = grid.get(r).charAt(c);
                char pc = pattern.get(r).charAt(mirror ? w - 1 - c : c);
                if (gc == ' ' || pc == ' ') {
                    if (gc != pc) return false;
                    continue;
                }
                Set<String> accepts = key.get(pc);
                if (accepts == null || !accepts.contains(gridKey.get(gc))) return false;
            }
        }
        return true;
    }

    static boolean shapelessMatch(List<String> items, List<Set<String>> ingredients) {
        if (items.size() != ingredients.size()) return false;
        return assign(items, ingredients, 0, new boolean[ingredients.size()]);
    }

    static boolean assign(List<String> items, List<Set<String>> ingredients, int i, boolean[] used) {
        if (i == items.size()) return true;
        for (int j = 0; j < ingredients.size(); j++) {
            if (used[j] || !ingredients.get(j).contains(items.get(i))) continue;
            used[j] = true;
            if (assign(items, ingredients, i + 1, used)) return true;
            used[j] = false;
        }
        return false;
    }

    /** The pattern with every all-blank row and column removed, as vanilla's ShapedRecipePattern shrinks it. */
    static List<String> trim(List<String> rows) {
        int w = 0;
        for (String r : rows) w = Math.max(w, r.length());
        List<String> padded = new ArrayList<>();
        for (String r : rows) padded.add(String.format("%-" + w + "s", r));
        int top = 0, bottom = padded.size() - 1, left = 0, right = w - 1;
        while (top <= bottom && padded.get(top).isBlank()) top++;
        while (bottom >= top && padded.get(bottom).isBlank()) bottom--;
        while (left <= right && column(padded, left, top, bottom)) left++;
        while (right >= left && column(padded, right, top, bottom)) right--;
        List<String> out = new ArrayList<>();
        for (int r = top; r <= bottom; r++) out.add(padded.get(r).substring(left, right + 1));
        return out;
    }

    static boolean column(List<String> rows, int c, int top, int bottom) {
        for (int r = top; r <= bottom; r++) if (rows.get(r).charAt(c) != ' ') return false;
        return true;
    }

    // ------------------------------------------------------------------ reading

    static void loadJar(Path jar) throws IOException {
        Map<String, String> recipes = new TreeMap<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
                ZipEntry z = e.nextElement();
                String n = z.getName();
                if (!n.endsWith(".json")) continue;
                String text = new String(zip.getInputStream(z).readAllBytes(), StandardCharsets.UTF_8);
                if (n.startsWith("data/minecraft/tags/item/")) {
                    String id = "minecraft:" + n.substring("data/minecraft/tags/item/".length(), n.length() - 5);
                    List<String> values = new ArrayList<>();
                    Object values0 = ((Map<?, ?>) Json.parse(text)).get("values");
                    for (Object v : (List<?>) values0) values.add(v instanceof Map<?, ?> m ? (String) m.get("id") : (String) v);
                    TAGS.put(id, values);
                } else if (n.startsWith("data/minecraft/recipe/")) {
                    recipes.put("minecraft:" + n.substring("data/minecraft/recipe/".length(), n.length() - 5), text);
                }
            }
        }
        if (TAGS.isEmpty() || recipes.isEmpty()) throw new IOException("no tags or no recipes in " + jar + ": blind");
        for (Map.Entry<String, String> r : recipes.entrySet()) {
            Map<?, ?> json = (Map<?, ?>) Json.parse(r.getValue());
            String type = (String) json.get("type");
            if ("minecraft:crafting_shaped".equals(type)) {
                List<String> pattern = new ArrayList<>();
                for (Object row : (List<?>) json.get("pattern")) pattern.add((String) row);
                Map<Character, Set<String>> key = new HashMap<>();
                for (Map.Entry<?, ?> k : ((Map<?, ?>) json.get("key")).entrySet()) {
                    key.put(((String) k.getKey()).charAt(0), ingredient(k.getValue()));
                }
                SHAPED.add(new Shaped(resultId(json, r.getKey()), pattern, key));
            } else if ("minecraft:crafting_shapeless".equals(type)) {
                List<Set<String>> ingredients = new ArrayList<>();
                for (Object i : (List<?>) json.get("ingredients")) ingredients.add(ingredient(i));
                SHAPELESS.add(new Shapeless(resultId(json, r.getKey()), ingredients));
            } else {
                UNCHECKED.merge(type, 1, Integer::sum);
            }
        }
    }

    /** The result's item id; the controls name a recipe by what it makes. */
    static String resultId(Map<?, ?> json, String file) {
        Object result = json.get("result");
        if (result instanceof Map<?, ?> m && m.get("id") instanceof String id) return id;
        return file;
    }

    /** An ingredient: an item id, a {@code #tag}, or a list of either. Tags are followed through nested tags. */
    static Set<String> ingredient(Object o) {
        Set<String> out = new HashSet<>();
        if (o instanceof List<?> list) for (Object e : list) out.addAll(ingredient(e));
        else if (o instanceof String s) expand(s, out, new HashSet<>());
        else throw new IllegalArgumentException("ingredient of an unknown shape: " + o);
        return out;
    }

    static void expand(String s, Set<String> out, Set<String> seen) {
        if (!s.startsWith("#")) {
            out.add(s);
            return;
        }
        String tag = s.substring(1);
        if (!seen.add(tag)) return;
        List<String> values = TAGS.get(tag);
        if (values == null) throw new IllegalArgumentException("unknown item tag " + s);
        for (String v : values) expand(v, out, seen);
    }

    /** Our recipe files: {@code shape:} rows and {@code ingredients:} as {@code K: material}. */
    static int loadContent(Path dir) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.list(dir)) {
            files = walk.filter(p -> p.toString().endsWith(".yml")).sorted().toList();
        }
        if (files.isEmpty()) throw new IOException("no recipe files in " + dir + ": blind");
        for (Path f : files) {
            List<String> shape = new ArrayList<>();
            Map<Character, Set<String>> key = new HashMap<>();
            String section = "";
            String mints = f.getFileName().toString();
            for (String raw : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String line = raw.replace("\r", "");
                if (line.startsWith("#") || line.isBlank()) continue;
                if (!line.startsWith(" ")) {
                    section = line.substring(0, line.indexOf(':'));
                    if (section.equals("mints")) mints = "ours:" + line.substring(line.indexOf(':') + 1).trim();
                    continue;
                }
                String t = line.trim();
                if (section.equals("shape") && t.startsWith("- ")) {
                    String q = t.substring(2).trim();
                    shape.add(q.substring(1, q.length() - 1));
                } else if (section.equals("ingredients") && t.contains(":")) {
                    String material = t.substring(t.indexOf(':') + 1).replaceAll("#.*", "").trim();
                    key.put(t.charAt(0), Set.of("minecraft:" + material));
                }
            }
            if (shape.isEmpty() || key.isEmpty()) throw new IOException(f + ": no shape or no ingredients read");
            SHAPED.add(new Shaped(mints, shape, key));
        }
        return files.size();
    }

    /** Just enough JSON for recipe and tag files: objects, arrays, strings, numbers, booleans, null. */
    static final class Json {
        private final String s;
        private int i;

        private Json(String s) {
            this.s = s;
        }

        static Object parse(String s) {
            Json j = new Json(s);
            Object v = j.value();
            j.ws();
            if (j.i != s.length()) throw new IllegalArgumentException("trailing text at " + j.i);
            return v;
        }

        private void ws() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }

        private Object value() {
            ws();
            char c = s.charAt(i);
            if (c == '{') {
                i++;
                Map<String, Object> m = new LinkedHashMap<>();
                ws();
                if (s.charAt(i) == '}') { i++; return m; }
                while (true) {
                    ws();
                    String k = string();
                    ws();
                    i++;   // ':'
                    m.put(k, value());
                    ws();
                    if (s.charAt(i++) == '}') return m;
                }
            }
            if (c == '[') {
                i++;
                List<Object> l = new ArrayList<>();
                ws();
                if (s.charAt(i) == ']') { i++; return l; }
                while (true) {
                    l.add(value());
                    ws();
                    if (s.charAt(i++) == ']') return l;
                }
            }
            if (c == '"') return string();
            int start = i;
            while (i < s.length() && ",}] \t\r\n".indexOf(s.charAt(i)) < 0) i++;
            String word = s.substring(start, i);
            return switch (word) {
                case "true" -> Boolean.TRUE;
                case "false" -> Boolean.FALSE;
                case "null" -> null;
                default -> Double.parseDouble(word);
            };
        }

        private String string() {
            StringBuilder b = new StringBuilder();
            i++;   // opening quote
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\') {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n' -> b.append('\n');
                        case 't' -> b.append('\t');
                        case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                        default -> b.append(e);
                    }
                } else {
                    b.append(c);
                }
            }
            i++;
            return b.toString();
        }
    }
}
