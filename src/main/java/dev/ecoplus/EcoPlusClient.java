package dev.ecoplus;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for ECO+.
 *
 * <p>Keep this class focused on bootstrapping. Feature systems will be
 * initialized through dedicated packages as the project grows.</p>
 */
public final class EcoPlusClient implements ClientModInitializer {
    public static final String MOD_ID = "ecoplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("ECO+ client initialized. Welcome to the market.");
    }
}
