package com.platinum.core.trade;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTradeConfigTest {
    @Test
    void nativePlayerTradingIsEnabledByDefaultAndCanBeDisabled() throws IOException {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "config.yml must be present on the test classpath");
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(config.getBoolean("core.modules.trade.enabled"));
            config.set("core.modules.trade.enabled", false);
            assertFalse(config.getBoolean("core.modules.trade.enabled"));
        }
    }
}
