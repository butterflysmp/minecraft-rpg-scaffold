package io.github.butterflysmp.rpg.paper.command;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** WHO MAY TYPE {@code /rpg cast} (2026-12-24), read from the shipped {@code paper-plugin.yml}. Ben: "Just make it OP only". */
class CastPermissionTest {

    @Test
    void theCastNodeIsForOperators() throws Exception {
        YamlConfiguration yml = new YamlConfiguration();
        yml.options().pathSeparator('/');   // the node names hold dots
        yml.loadFromString(Files.readString(Path.of("src/main/resources/paper-plugin.yml"), StandardCharsets.UTF_8));
        assertEquals("true", yml.getString("permissions/" + Permissions.STATS + "/default"), "CONTROL: a node still for everyone");
        assertEquals("op", yml.getString("permissions/" + Permissions.CAST + "/default"));
        String command = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/RpgCommand.java"),
                StandardCharsets.UTF_8).replaceAll("\\s+", " ");
        assertTrue(command.contains("Commands.literal(\"cast\") .requires(source -> source.getSender().hasPermission(Permissions.CAST))"),
                "the node gates the whole branch, so its tab-completion too");
    }
}
