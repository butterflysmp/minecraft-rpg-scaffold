package io.github.butterflysmp.rpg.paper.content;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 TO L3'S WIRING IN {@code RpgPlugin.onEnable} (the seat's Playtest part 2, 2026-12-11), read from the source with
 * comments removed. Nothing offline enables the plugin, so the order and the two branches are held here as text; the
 * rehearsal's two starts read them on a server.
 */
class LiveFolderWiringTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String method(String code, String signature) {
        int start = code.indexOf(signature);
        assertTrue(start > 0, "the method " + signature);
        int depth = 0;
        for (int i = code.indexOf('{', start); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(start, i + 1);
        }
        throw new AssertionError("unbalanced " + signature);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    /**
     * L3: ONE DECISION, AFTER THE DEV FLAG AND BEFORE THE FIRST LOADER: true follows the jar, false is today's
     * {@code saveDefaultContent()} and nothing else.
     */
    @Test
    void theContentDecisionIsTakenOnceBeforeAnyLoaderAndFalseIsTodaysCopy() throws IOException {
        String enable = method(code("RpgPlugin.java"), "public void onEnable()");
        String decision = "if (io.github.butterflysmp.rpg.paper.content.ContentFollowJar.enabled(\n"
                + "                getConfig().get(io.github.butterflysmp.rpg.paper.content.ContentFollowJar.KEY), devServer, getLogger())) {\n"
                + "            followJarContent();\n"
                + "        } else {\n"
                + "            saveDefaultContent();\n"
                + "        }";
        assertEquals(1, count(enable, decision), "the decision, its two branches and nothing else in either");
        assertEquals(1, count(enable, "saveDefaultContent();"), "the copy-once runs only in the false branch");
        assertEquals(1, count(enable, "followJarContent();"));
        int flag = enable.indexOf("boolean devServer = Boolean.getBoolean(SelfTestGuard.DEV_PROPERTY);");
        int at = enable.indexOf(decision);
        int firstLoader = enable.indexOf("new AbilityLoader(");
        assertTrue(flag > 0 && flag < at && at < firstLoader, "flag " + flag + ", decision " + at + ", loader " + firstLoader);
    }

    /** L3, FALSE: {@code saveDefaultContent} is the copy-once it was: no manifest, no new line, no delete. */
    @Test
    void falseWritesNoManifestAndNoLine() throws IOException {
        String copy = method(code("RpgPlugin.java"), "private void saveDefaultContent()");
        assertEquals(1, count(copy, "saveResource(path, false);"));
        for (String absent : new String[] {"ContentFollowJar", ".shipped", "delete", "\"CONTENT ", "getLogger().info("}) {
            assertFalse(copy.contains(absent), "saveDefaultContent holds " + absent);
        }
    }

    /** L3, TRUE: the jar's own listing, this jar's build id, its own resources, the content folder. */
    @Test
    void trueFollowsWithTheJarsListingItsBuildIdAndItsOwnBytes() throws IOException {
        String follow = method(code("RpgPlugin.java"), "private void followJarContent()");
        assertTrue(follow.contains("new File(getDataFolder(), \"content\").toPath(), buildId(),"));
        assertTrue(follow.contains("ContentFollowJar.shippedPaths(getFile()),"));
        assertTrue(follow.contains("path -> getResource(CONTENT_PREFIX + path), getLogger());"));
    }

    /** L1 and L2: written and checked once per enable, after the dev flag is read and before the content. */
    @Test
    void thePackIsWrittenAndTheServersPackCheckedOncePerEnable() throws IOException {
        String p = code("RpgPlugin.java");
        String enable = method(p, "public void onEnable()");
        assertEquals(1, count(enable, "writePackFileAndCheckTheServersPack(devServer);"));
        assertTrue(enable.indexOf("writePackFileAndCheckTheServersPack(devServer);")
                < enable.indexOf("ContentFollowJar.enabled("));
        String m = method(p, "private void writePackFileAndCheckTheServersPack(boolean devServer)");
        assertTrue(m.contains("getServer().getServerResourcePack();"));
        assertTrue(m.contains("p.getUrl(), p.getHash(), p.isRequired())),"));
        assertTrue(m.contains("pack.sha1(), devServer, getLogger());"));
    }
}
