import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.classfile.ClassFile;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.spi.ToolProvider;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * RE-READS PINNED JAR FACTS ON TWO JAR SETS, OLD AND NEW. Run by {@code scripts/reread-jar-facts.sh}; read that
 * file's header for how. Written for the 26.1.2 to 26.3 update (2026-12-04), kept so the next update re-runs it.
 *
 * <p>Every fact is one line of the facts file: {@code id | kind | jar | target | cited}. {@code jar} is
 * {@code server}, {@code api} or {@code client}. The kinds, and what each compares between OLD and NEW:
 * <ul>
 *   <li>{@code method  Cls#name} -- the javap -c -p text of every overload named {@code name} ({@code <init>} for
 *       constructors, {@code <clinit>} for the static initialiser), normalised (constant-pool indices and lambda
 *       numbers removed). Identical text is identical bytecode, so any fact READ from it still holds.</li>
 *   <li>{@code class   Cls} -- the same, for the whole class.</li>
 *   <li>{@code members Cls} -- javap -p without code: the class's declaration line (its supertypes) and every
 *       member's signature. For API reads: "X extends Y", "X has method m".</li>
 *   <li>{@code field   Cls#NAME} -- the field's javap -p -constants line, which carries a compile-time
 *       constant's value.</li>
 *   <li>{@code string  Cls#literal} -- the literal is a Utf8 entry of the class's constant pool (a sound key in
 *       SoundEvents). Present on both jars is SAME.</li>
 *   <li>{@code resource path} -- the jar entry's bytes (sha-256).</li>
 *   <li>{@code resgrep prefix#regex} -- the set of entries under {@code prefix} whose text matches {@code regex},
 *       and each one's bytes. For "no vanilla recipe names X".</li>
 *   <li>{@code recipeuse ns:item} -- every recipe under {@code data/minecraft/recipe/} that names the item OR any
 *       item tag that holds it (tags followed through nested {@code #tag} entries), each with the needle it matched.
 *       Use this, never {@code resgrep}, for "no vanilla recipe uses X": 26.3 rewrote recipes to name tags
 *       ({@code mushroom_stew} names {@code #minecraft:mushrooms} where 26.1.2 named the item), and a grep for the
 *       item id cannot see a use through a tag.</li>
 *   <li>{@code cpref   owner#name} -- the set of classes whose constant pool holds a field or method reference
 *       {@code owner.name} (owner as an internal name, {@code a/b/C}). For "every class naming Items.BONE".</li>
 * </ul>
 *
 * <p>RENAMES. A line {@code @rename <regex> => <replacement>} in the facts file is applied to the OLD text of the
 * code kinds (method, class, members) before the compare, for a move the update made wholesale and that was READ
 * as wholesale (26.3: every {@code EntityType} constant moved to {@code EntityTypes}). A SAME reached only through a
 * rename says so in its detail, so a reader can see what was assumed. Never add one without that read.
 *
 * <p>VERDICTS. {@code SAME}: the compared text is identical. {@code CHANGED}: it differs; the two texts are
 * written to the output folder, and whether the CITED fact moved is a hand read, never this program's.
 * {@code GONE}: present on OLD, absent on NEW. {@code NOT-ON-OLD}: the fact is not even on the OLD jar, so the
 * line is mis-addressed and says nothing (this is the control: every line must find its target on OLD).
 * {@code UNVERIFIED}: the NEW jar for that line was not given (the client jar, when nobody has it).
 */
public class JarFacts {

    static final ToolProvider JAVAP = ToolProvider.findFirst("javap").orElseThrow();
    static final Map<String, String> JAVAP_CACHE = new HashMap<>();
    static final Map<String, Map<String, byte[]>> RESGREP_CACHE = new HashMap<>();

    record Fact(String id, String kind, String jar, String target, String cited) {}

    record Rename(Pattern from, String to) {}

    static final List<Rename> RENAMES = new ArrayList<>();

    record Outcome(String verdict, String detail, String oldText, String newText) {}

    public static void main(String[] args) throws Exception {
        if (args.length != 8) {
            System.err.println("usage: JarFacts <facts> <out-dir> <old-server> <new-server> <old-api> <new-api>"
                + " <old-client|-> <new-client|->");
            System.exit(2);
        }
        Path factsFile = Path.of(args[0]);
        Path outDir = Path.of(args[1]);
        Map<String, Path> oldJars = jars(args[2], args[4], args[6]);
        Map<String, Path> newJars = jars(args[3], args[5], args[7]);
        Files.createDirectories(outDir);

        List<Fact> facts = readFacts(factsFile);
        Map<String, Integer> counts = new TreeMap<>();
        StringBuilder table = new StringBuilder();
        table.append("| id | kind | jar | target | verdict | detail | cited |\n|---|---|---|---|---|---|---|\n");
        for (Fact f : facts) {
            Outcome o = judge(f, oldJars.get(f.jar()), newJars.get(f.jar()));
            counts.merge(o.verdict(), 1, Integer::sum);
            table.append("| ").append(f.id()).append(" | ").append(f.kind()).append(" | ").append(f.jar())
                .append(" | `").append(f.target()).append("` | ").append(o.verdict()).append(" | ")
                .append(o.detail().replace("|", "\\|")).append(" | ").append(f.cited().replace("|", "\\|"))
                .append(" |\n");
            if (o.oldText() != null && !o.verdict().equals("SAME")) {
                Files.writeString(outDir.resolve(f.id() + ".old.txt"), o.oldText());
                Files.writeString(outDir.resolve(f.id() + ".new.txt"), o.newText() == null ? "" : o.newText());
            }
            System.out.println(f.id() + "\t" + o.verdict() + "\t" + f.kind() + "\t" + f.target());
        }
        Files.writeString(outDir.resolve("table.md"), table.toString());
        System.out.println("facts: " + facts.size() + "  " + counts);
    }

    static Map<String, Path> jars(String server, String api, String client) {
        Map<String, Path> m = new HashMap<>();
        m.put("server", Path.of(server));
        m.put("api", Path.of(api));
        m.put("client", client.equals("-") ? null : Path.of(client));
        for (Map.Entry<String, Path> e : m.entrySet()) {
            if (e.getValue() != null && !Files.isRegularFile(e.getValue())) {
                throw new IllegalArgumentException("no such jar for " + e.getKey() + ": " + e.getValue());
            }
        }
        return m;
    }

    static List<Fact> readFacts(Path file) throws IOException {
        List<Fact> facts = new ArrayList<>();
        TreeSet<String> ids = new TreeSet<>();
        int n = 0;
        for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            n++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("@rename ")) {
                String[] r = line.substring("@rename ".length()).split("\\s*=>\\s*", 2);
                if (r.length != 2) throw new IllegalArgumentException(file + ":" + n + ": want @rename <regex> => <to>");
                RENAMES.add(new Rename(Pattern.compile(r[0].strip()), r[1].strip()));
                continue;
            }
            // id | kind | jar | target | cited. The target may itself hold a '|' (a regex alternation), so the first
            // three fields are cut at the first three bars and the cited field at the LAST " | "; the target is what
            // lies between. Splitting on every bar cut such a target short with no warning.
            String[] head = line.split("\\s*\\|\\s*", 4);
            int lastBar = head.length == 4 ? head[3].lastIndexOf(" | ") : -1;
            if (lastBar < 0) throw new IllegalArgumentException(file + ":" + n + ": want 5 fields: " + line);
            String[] p = {head[0], head[1], head[2], head[3].substring(0, lastBar).strip(),
                head[3].substring(lastBar + 3).strip()};
            if (!ids.add(p[0])) throw new IllegalArgumentException(file + ":" + n + ": duplicate id " + p[0]);
            if (!List.of("server", "api", "client").contains(p[2])) {
                throw new IllegalArgumentException(file + ":" + n + ": unknown jar " + p[2]);
            }
            facts.add(new Fact(p[0], p[1], p[2], p[3], p[4]));
        }
        if (facts.isEmpty()) throw new IllegalArgumentException(file + ": no facts read");
        return facts;
    }

    static Outcome judge(Fact f, Path oldJar, Path newJar) throws Exception {
        String oldText = read(f, oldJar);
        if (oldText == null) return new Outcome("NOT-ON-OLD", "target absent on the OLD jar: the line is mis-addressed", null, null);
        if (newJar == null) return new Outcome("UNVERIFIED", "no NEW " + f.jar() + " jar was given", oldText, null);
        String newText = read(f, newJar);
        if (newText == null) return new Outcome("GONE", "present on OLD, absent on NEW", oldText, null);
        if (oldText.equals(newText)) return new Outcome("SAME", summary(f, oldText), oldText, newText);
        if (List.of("method", "class", "members").contains(f.kind())) {
            String renamed = oldText;
            for (Rename r : RENAMES) renamed = r.from().matcher(renamed).replaceAll(r.to());
            if (renamed.equals(newText)) {
                return new Outcome("SAME", summary(f, oldText) + ", SAME ONLY AFTER @rename", oldText, newText);
            }
        }
        return new Outcome("CHANGED", "compared text differs (" + lines(oldText) + " -> " + lines(newText)
            + " lines); the fact needs a hand read. " + digest(f, oldText, newText), oldText, newText);
    }

    /**
     * What moved, for a reader deciding where to look: for code, whether the opcode sequence is identical (then only
     * the names and types it references changed: a rename, not new logic), and the first referenced members or entries
     * that left and arrived. A digest is a pointer for the hand read, never a verdict.
     */
    static String digest(Fact f, String oldText, String newText) {
        StringBuilder sb = new StringBuilder();
        if (List.of("method", "class").contains(f.kind())) {
            boolean same = opcodes(oldText).equals(opcodes(newText));
            sb.append(same ? "OPCODES IDENTICAL (names/types only). " : "OPCODES DIFFER. ");
        }
        TreeSet<String> o = keyLines(oldText);
        TreeSet<String> n = keyLines(newText);
        TreeSet<String> gone = new TreeSet<>(o);
        gone.removeAll(n);
        TreeSet<String> come = new TreeSet<>(n);
        come.removeAll(o);
        sb.append("left ").append(gone.size()).append(": ").append(first(gone, 6));
        sb.append(" / arrived ").append(come.size()).append(": ").append(first(come, 6));
        return sb.toString();
    }

    static List<String> opcodes(String text) {
        List<String> ops = new ArrayList<>();
        var m = Pattern.compile("(?m)^\\s*\\d+: (\\w+)").matcher(text);
        while (m.find()) ops.add(m.group(1));
        return ops;
    }

    /** The lines that name something: a reference comment, a declaration, or a set entry. Offsets dropped. */
    static TreeSet<String> keyLines(String text) {
        TreeSet<String> s = new TreeSet<>();
        for (String line : text.split("\n")) {
            String l = line.strip();
            int c = l.indexOf("// ");
            if (c >= 0) s.add(l.substring(c + 3));
            else if (!l.matches("\\d+: .*") && !l.isEmpty() && !l.equals("Code:") && !l.equals("}")) s.add(l);
        }
        return s;
    }

    static String first(TreeSet<String> s, int n) {
        List<String> out = new ArrayList<>();
        for (String x : s) {
            if (out.size() == n) { out.add("..."); break; }
            out.add("`" + (x.length() > 110 ? x.substring(0, 110) + "..." : x).replace("`", "'") + "`");
        }
        return out.isEmpty() ? "none" : String.join(", ", out);
    }

    static String summary(Fact f, String text) {
        return switch (f.kind()) {
            case "field", "string" -> text.strip();
            case "resgrep", "cpref" -> lines(text) + " match(es)";
            default -> lines(text) + " lines identical";
        };
    }

    static int lines(String s) {
        return s.isEmpty() ? 0 : s.split("\n", -1).length - (s.endsWith("\n") ? 1 : 0);
    }

    /** The compared text of a fact on one jar, or null when its target is absent there. */
    static String read(Fact f, Path jar) throws Exception {
        String t = f.target();
        return switch (f.kind()) {
            case "method" -> {
                String[] cm = split(t, f);
                String body = javap(jar, cm[0], "-c", "-p");
                yield body == null ? null : nonEmpty(memberBlocks(body, cm[0], cm[1], true));
            }
            case "class" -> normalise(javap(jar, t, "-c", "-p"));
            case "members" -> normalise(javap(jar, t, "-p"));
            case "field" -> {
                String[] cm = split(t, f);
                String body = javap(jar, cm[0], "-p", "-constants");
                yield body == null ? null : nonEmpty(memberBlocks(body, cm[0], cm[1], false));
            }
            case "string" -> {
                String[] cm = split(t, f);
                String body = javap(jar, cm[0], "-v");
                if (body == null) yield null;
                Pattern p = Pattern.compile("= Utf8\\s+" + Pattern.quote(cm[1]) + "\\s*$", Pattern.MULTILINE);
                yield p.matcher(body).find() ? "Utf8 " + cm[1] + " present in " + cm[0] : null;
            }
            case "resource" -> {
                try (ZipFile z = new ZipFile(jar.toFile())) {
                    ZipEntry e = z.getEntry(t);
                    yield e == null ? null : "sha256 " + sha256(z.getInputStream(e).readAllBytes());
                }
            }
            case "resgrep" -> {
                String[] pr = split(t, f);
                Pattern p = Pattern.compile(pr[1]);
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, byte[]> e : entriesUnder(jar, pr[0]).entrySet()) {
                    if (p.matcher(new String(e.getValue(), StandardCharsets.UTF_8)).find()) {
                        sb.append(e.getKey()).append(" sha256 ").append(sha256(e.getValue())).append('\n');
                    }
                }
                // An empty match set is a real answer ("no vanilla recipe names X"), so it is returned as text;
                // the prefix itself must exist, or the line is mis-addressed.
                yield entriesUnder(jar, pr[0]).isEmpty() ? null : (sb.isEmpty() ? "(no entry matches)\n" : sb.toString());
            }
            case "recipeuse" -> recipeUse(jar, t);
            case "cpref" -> {
                String[] on = split(t, f);
                String hits = cpref(jar, on[0], on[1]);
                yield hits.isEmpty() ? null : hits;
            }
            default -> throw new IllegalArgumentException(f.id() + ": unknown kind " + f.kind());
        };
    }

    static String[] split(String target, Fact f) {
        int i = target.indexOf('#');
        if (i < 0) throw new IllegalArgumentException(f.id() + ": target needs a '#': " + target);
        return new String[] {target.substring(0, i), target.substring(i + 1)};
    }

    static String nonEmpty(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    static String javap(Path jar, String cls, String... flags) {
        String key = jar + "|" + cls + "|" + String.join(" ", flags);
        if (JAVAP_CACHE.containsKey(key)) return JAVAP_CACHE.get(key);
        List<String> args = new ArrayList<>(List.of(flags));
        args.add("-cp");
        args.add(jar.toString());
        args.add(cls);
        StringWriter out = new StringWriter();
        StringWriter err = new StringWriter();
        int rc = JAVAP.run(new PrintWriter(out), new PrintWriter(err), args.toArray(String[]::new));
        String text = rc == 0 && !out.toString().contains("Error: class not found") ? out.toString() : null;
        JAVAP_CACHE.put(key, text);
        return text;
    }

    /**
     * The member blocks of javap output whose name is {@code name}, normalised. A block opens on a line indented
     * by exactly two spaces and runs to the next such line or the closing brace.
     */
    static String memberBlocks(String javap, String cls, String name, boolean methodsOnly) {
        StringBuilder out = new StringBuilder();
        List<String> block = null;
        boolean keep = false;
        for (String line : javap.split("\r?\n")) {
            boolean opens = line.startsWith("  ") && !line.startsWith("   ");
            if (opens || line.equals("}")) {
                if (keep) out.append(normalise(String.join("\n", block) + "\n"));
                block = new ArrayList<>();
                keep = opens && memberName(line, cls, methodsOnly).equals(name);
            }
            if (block != null) block.add(line);
        }
        return out.toString();
    }

    static String memberName(String decl, String cls, boolean methodsOnly) {
        String d = decl.strip();
        if (d.equals("static {};")) return "<clinit>";
        int paren = d.indexOf('(');
        if (paren < 0) {
            if (methodsOnly) return "";
            String head = d.contains(" = ") ? d.substring(0, d.indexOf(" = ")) : d.replace(";", "");
            return head.substring(head.lastIndexOf(' ') + 1);
        }
        if (!methodsOnly) return "";
        String head = d.substring(0, paren);
        String last = head.substring(head.lastIndexOf(' ') + 1);
        return last.equals(cls) ? "<init>" : last;
    }

    /**
     * Removes what moves when nothing changed: constant-pool indices, the padding javap writes after them (its width
     * follows the index's digit count, so a renumbered pool shifts it), and synthetic lambda numbers.
     */
    static String normalise(String s) {
        if (s == null) return null;
        return s.replaceAll("\r", "")
            .replaceAll("^Compiled from.*\n", "")
            .replaceAll("#\\d+(,\\s*\\d+)?", "#")
            .replaceAll("[ \\t]+", " ")
            .replaceAll("lambda\\$([\\w$]*?)\\$\\d+", "lambda\\$$1\\$N");
    }

    static Map<String, byte[]> entriesUnder(Path jar, String prefix) throws IOException {
        String key = jar + "|" + prefix;
        Map<String, byte[]> cached = RESGREP_CACHE.get(key);
        if (cached != null) return cached;
        Map<String, byte[]> m = new TreeMap<>();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!e.isDirectory() && e.getName().startsWith(prefix)) m.put(e.getName(), z.getInputStream(e).readAllBytes());
            }
        }
        RESGREP_CACHE.put(key, m);
        return m;
    }

    static final Pattern TAG_VALUE = Pattern.compile("\"(#?[a-z0-9_.-]+:[a-z0-9_./-]+)\"");

    /** The recipes naming {@code item} or a tag holding it; null when the jar has no recipe folder. */
    static String recipeUse(Path jar, String item) throws IOException {
        String tagPrefix = "data/minecraft/tags/item/";
        Map<String, List<String>> tagValues = new TreeMap<>();
        for (Map.Entry<String, byte[]> e : entriesUnder(jar, tagPrefix).entrySet()) {
            if (!e.getKey().endsWith(".json")) continue;
            String tag = "#minecraft:" + e.getKey().substring(tagPrefix.length(), e.getKey().length() - ".json".length());
            List<String> values = new ArrayList<>();
            var m = TAG_VALUE.matcher(new String(e.getValue(), StandardCharsets.UTF_8));
            while (m.find()) values.add(m.group(1));
            tagValues.put(tag, values);
        }
        // The tags that hold the item: grown until no tag joins (a tag holding a holding tag holds it too).
        TreeSet<String> needles = new TreeSet<>(List.of(item));
        boolean grew = true;
        while (grew) {
            grew = false;
            for (Map.Entry<String, List<String>> t : tagValues.entrySet()) {
                if (needles.contains(t.getKey())) continue;
                for (String v : t.getValue()) {
                    if (needles.contains(v)) { needles.add(t.getKey()); grew = true; break; }
                }
            }
        }
        Map<String, byte[]> recipes = entriesUnder(jar, "data/minecraft/recipe/");
        if (recipes.isEmpty()) return null;
        StringBuilder sb = new StringBuilder("needles: " + needles + "\n");
        for (Map.Entry<String, byte[]> e : recipes.entrySet()) {
            String text = new String(e.getValue(), StandardCharsets.UTF_8);
            TreeSet<String> hit = new TreeSet<>();
            for (String n : needles) if (text.contains("\"" + n + "\"")) hit.add(n);
            if (!hit.isEmpty()) sb.append(e.getKey()).append(" via ").append(hit).append('\n');
        }
        return sb.toString();
    }

    static String cpref(Path jar, String owner, String name) throws IOException {
        TreeSet<String> hits = new TreeSet<>();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                var cm = ClassFile.of().parse(z.getInputStream(e).readAllBytes());
                for (PoolEntry pe : cm.constantPool()) {
                    if (pe instanceof MemberRefEntry r && r.owner().asInternalName().equals(owner)
                            && r.name().stringValue().equals(name)) {
                        hits.add(e.getName());
                        break;
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String h : hits) sb.append(h).append('\n');
        return sb.toString();
    }

    static String sha256(byte[] b) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
    }
}
