package net.jackcooper.shapeShifterCurseAddon.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Single runtime check for Sinytra Connector shared by networking, client sync and mixin selection. */
public final class ConnectorCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/compat");
    private static final String[] CONNECTOR_EARLY_LOADER_CLASSES = {
            "org.sinytra.connector.loader.ConnectorEarlyLoader",
            "org.sinytra.connector.ConnectorEarlyLoader"
    };

    private static volatile Boolean connector;

    private ConnectorCompat() {}

    public static boolean isConnector() {
        Boolean cached = connector;
        if (cached == null) {
            cached = detect();
            connector = cached;
        }
        return cached;
    }

    private static boolean detect() {
        try {
            FabricLoader loader = FabricLoader.getInstance();
            if (loader.isModLoaded("connectormod") || loader.isModLoaded("connector")) {
                return true;
            }
        } catch (Throwable t) {
            LOGGER.debug("Failed to check Connector via FabricLoader", t);
        }
        ClassLoader loader = ConnectorCompat.class.getClassLoader();
        for (String className : CONNECTOR_EARLY_LOADER_CLASSES) {
            try {
                Class.forName(className, false, loader);
                return true;
            } catch (ClassNotFoundException ignored) {
                LOGGER.debug("Connector loader class {} not present", className);
            } catch (Throwable t) {
                LOGGER.debug("Failed to probe Connector loader class {}", className, t);
            }
        }
        return false;
    }
}
