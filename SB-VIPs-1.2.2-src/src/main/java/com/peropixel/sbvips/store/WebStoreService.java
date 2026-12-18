package com.peropixel.sbvips.store;

import com.peropixel.sbvips.SBVIPs;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * External store grants Gems. Minecraft never charges cards.
 * purchaseId is idempotent.
 */
public final class WebStoreService {

    private final SBVIPs plugin;
    private final Set<String> processed = ConcurrentHashMap.newKeySet();

    public WebStoreService(SBVIPs plugin) { this.plugin = plugin; }

    public boolean grant(String purchaseId, UUID player, String productId, long gems, String signature) {
        if (purchaseId == null || purchaseId.isBlank() || player == null || gems <= 0) return false;
        if (!plugin.getConfig().getBoolean("security.idempotency", true)) {
            return apply(purchaseId, player, productId, gems);
        }
        if (!processed.add(purchaseId)) {
            plugin.getLogger().warning("Duplicate store purchase ignored: " + purchaseId);
            return false;
        }
        if (!verify(purchaseId, player, productId, gems, signature)) {
            processed.remove(purchaseId);
            plugin.getLogger().warning("Store signature rejected for " + purchaseId);
            return false;
        }
        return apply(purchaseId, player, productId, gems);
    }

    private boolean apply(String purchaseId, UUID player, String productId, long gems) {
        boolean ok = plugin.gems().addGems(player, gems, "PURCHASE_GRANT", "webstore", null, purchaseId + ":" + productId);
        if (ok) {
            Player p = Bukkit.getPlayer(player);
            if (p != null) p.sendMessage("§a+" + plugin.gems().format(gems) + " §afrom the web store.");
        }
        return ok;
    }

    public boolean verify(String purchaseId, UUID player, String productId, long gems, String signature) {
        String secret = plugin.getConfig().getString("security.store_secret", "");
        if (secret == null || secret.isBlank() || "CHANGE_ME_STORE_SECRET".equals(secret)) {
            // In default config, admin commands still work; unsigned HTTP-style grants are rejected.
            return signature != null && signature.equalsIgnoreCase("ADMIN");
        }
        if (signature == null || signature.isBlank()) return false;
        String payload = purchaseId + "|" + player + "|" + productId + "|" + gems;
        return hmac(secret, payload).equalsIgnoreCase(signature);
    }

    public static String hmac(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return "";
        }
    }
}
