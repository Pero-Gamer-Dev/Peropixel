package com.peropixel.sbhub.engine.npc;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Full-body 1:1 player NPC for Paper 1.21.x using NMS packets (same approach as
 * Citizens / ZNPCs). A real entity is never added to the world for the body —
 * clients receive PlayerInfo + SpawnEntity packets so they render a normal player model.
 *
 * Interaction is handled by a separate invisible marker entity managed by NpcManager.
 */
public final class PacketPlayerNpc {

    private static final boolean AVAILABLE;
    private static final String REASON;

    // Cached reflection handles (resolved once)
    private static Class<?> craftPlayerCls;
    private static Method getHandlePlayer;          // CraftPlayer#getHandle()
    private static Method sendPacket;               // ServerPlayer.connection.send(Packet)
    private static Field connectionField;           // ServerPlayer.connection

    private static Class<?> gameProfileCls;
    private static Constructor<?> gameProfileCtor;  // (UUID, String)
    private static Method gpGetProperties;          // getProperties()
    private static Method propertyMapPut;           // PropertyMap.put

    private static Class<?> propertyCls;
    private static Constructor<?> propertyCtor;     // (String name, String value, String signature)

    private static Class<?> packetInfoCls;          // ClientboundPlayerInfoUpdatePacket
    private static Object actionAddPlayer;
    private static Constructor<?> packetInfoCtor;

    private static Class<?> packetRemoveInfoCls;    // ClientboundPlayerInfoRemovePacket
    private static Constructor<?> packetRemoveInfoCtor;

    private static Class<?> packetAddEntityCls;     // ClientboundAddEntityPacket
    private static Constructor<?> packetAddEntityCtor;

    private static Class<?> packetRemoveEntitiesCls;// ClientboundRemoveEntitiesPacket
    private static Constructor<?> packetRemoveEntitiesCtor;

    private static Class<?> packetTeleportCls;      // ClientboundTeleportEntityPacket (optional)
    private static Class<?> packetMetadataCls;      // ClientboundSetEntityDataPacket (optional)
    private static Class<?> packetHeadCls;          // ClientboundRotateHeadPacket
    private static Constructor<?> packetHeadCtor;
    private static Class<?> packetRotateCls;        // ClientboundMoveEntityPacket.Rot
    private static Constructor<?> packetRotateCtor;

    private static Class<?> entityTypePlayer;       // EntityType.PLAYER
    private static Object entityTypePlayerValue;

    private static Class<?> vec3Cls;
    private static Constructor<?> vec3Ctor;
    private static Class<?> synchedDataCls;

    static {
        String reason = "ok";
        boolean ok = false;
        try {
            craftPlayerCls = Class.forName(Bukkit.getServer().getClass().getPackageName() + ".entity.CraftPlayer");
            getHandlePlayer = craftPlayerCls.getMethod("getHandle");

            Class<?> serverPlayerCls = Class.forName("net.minecraft.server.level.ServerPlayer");
            // connection field name varies: connection / f / c
            connectionField = findField(serverPlayerCls, "connection", "f", "c");
            Class<?> connectionCls = connectionField.getType();
            sendPacket = findMethod(connectionCls, new String[]{"send", "a", "b"}, Object.class);

            gameProfileCls = Class.forName("com.mojang.authlib.GameProfile");
            gameProfileCtor = gameProfileCls.getConstructor(UUID.class, String.class);
            gpGetProperties = gameProfileCls.getMethod("getProperties");
            Class<?> propertyMapCls = Class.forName("com.mojang.authlib.properties.PropertyMap");
            // Multimap put
            propertyMapPut = findMethod(propertyMapCls, new String[]{"put"}, String.class, Object.class);

            propertyCls = Class.forName("com.mojang.authlib.properties.Property");
            try {
                propertyCtor = propertyCls.getConstructor(String.class, String.class, String.class);
            } catch (NoSuchMethodException e) {
                propertyCtor = propertyCls.getConstructor(String.class, String.class);
            }

            // Packets — Mojang mappings (Paper 1.20.5+)
            packetInfoCls = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket");
            Class<?> actionCls = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Action");
            actionAddPlayer = Enum.valueOf((Class<Enum>) actionCls.asSubclass(Enum.class), "ADD_PLAYER");

            // ClientboundPlayerInfoUpdatePacket(EnumSet<Action>, Collection<ServerPlayer>) or entries
            // Alternative: ClientboundPlayerInfoUpdatePacket(Action, ServerPlayer...)
            // We'll build via createPlayerInfoPacket helper using entries constructor if needed

            packetRemoveInfoCls = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket");
            packetRemoveInfoCtor = packetRemoveInfoCls.getConstructor(List.class);

            packetAddEntityCls = Class.forName("net.minecraft.network.protocol.game.ClientboundAddEntityPacket");
            // Several ctor overloads — resolved in createAddEntityPacket

            packetRemoveEntitiesCls = Class.forName("net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket");
            packetRemoveEntitiesCtor = packetRemoveEntitiesCls.getConstructor(int[].class);

            try {
                packetHeadCls = Class.forName("net.minecraft.network.protocol.game.ClientboundRotateHeadPacket");
            } catch (ClassNotFoundException ignored) {}

            Class<?> entityTypeCls = Class.forName("net.minecraft.world.entity.EntityType");
            entityTypePlayerValue = entityTypeCls.getField("PLAYER").get(null);

            vec3Cls = Class.forName("net.minecraft.world.phys.Vec3");
            vec3Ctor = vec3Cls.getConstructor(double.class, double.class, double.class);

            ok = true;
        } catch (Exception e) {
            reason = e.getClass().getSimpleName() + ": " + e.getMessage();
            ok = false;
        }
        AVAILABLE = ok;
        REASON = reason;
    }

    private static Field findField(Class<?> cls, String... names) throws NoSuchFieldException {
        for (String n : names) {
            try {
                Field f = cls.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        // scan
        for (Field f : cls.getDeclaredFields()) {
            if (f.getType().getSimpleName().contains("Connection")
                || f.getType().getSimpleName().contains("ServerGamePacketListener")) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new NoSuchFieldException("connection on " + cls.getName());
    }

    private static Method findMethod(Class<?> cls, String[] names, Class<?>... params) throws NoSuchMethodException {
        for (String n : names) {
            try {
                Method m = cls.getMethod(n, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {}
        }
        for (Method m : cls.getMethods()) {
            if (m.getParameterCount() == params.length) {
                Class<?>[] pt = m.getParameterTypes();
                boolean match = true;
                for (int i = 0; i < params.length; i++) {
                    if (!pt[i].isAssignableFrom(params[i]) && !params[i].isAssignableFrom(pt[i])) {
                        match = false; break;
                    }
                }
                if (match && (m.getName().equals("send") || m.getName().length() <= 2)) {
                    m.setAccessible(true);
                    return m;
                }
            }
        }
        throw new NoSuchMethodException("send packet on " + cls.getName());
    }

    public static boolean isAvailable() { return AVAILABLE; }
    public static String unavailableReason() { return REASON; }

    // ------------------------------------------------------------------
    // Instance
    // ------------------------------------------------------------------

    private final Plugin plugin;
    private final int entityId;
    private final UUID uuid;
    private final String name;
    private Location location;
    private String textureValue;
    private String textureSignature;
    private final Set<UUID> viewers = ConcurrentHashMap.newKeySet();

    public PacketPlayerNpc(Plugin plugin, Location location, String name, String textureValue, String textureSignature) {
        this.plugin = plugin;
        this.entityId = Bukkit.getUnsafe().nextEntityId(); // Paper API
        this.uuid = UUID.randomUUID();
        this.name = name != null && name.length() <= 16 ? name : (name != null ? name.substring(0, 16) : "NPC");
        this.location = location.clone();
        this.textureValue = textureValue;
        this.textureSignature = textureSignature;
    }

    public int getEntityId() { return entityId; }
    public UUID getUuid() { return uuid; }
    public Location getLocation() { return location.clone(); }

    public void setLocation(Location loc) { this.location = loc.clone(); }

    public void setSkin(String value, String signature) {
        this.textureValue = value;
        this.textureSignature = signature;
        // Reshow to all viewers
        for (UUID id : new ArrayList<>(viewers)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline()) {
                hide(p);
                show(p);
            }
        }
    }

    public void show(Player player) {
        if (!AVAILABLE || player == null || !player.isOnline()) return;
        if (!viewers.add(player.getUniqueId())) return; // already shown
        try {
            Object profile = createGameProfile();
            send(player, createPlayerInfoAdd(profile));
            send(player, createAddEntity());
            sendHeadRotation(player);
        } catch (Exception e) {
            viewers.remove(player.getUniqueId());
            plugin.getLogger().log(Level.WARNING, "PacketPlayerNpc show failed: " + e.getMessage());
        }
    }

    public void hide(Player player) {
        if (!AVAILABLE || player == null) return;
        if (!viewers.remove(player.getUniqueId())) return;
        try {
            send(player, createRemoveEntities());
            send(player, createPlayerInfoRemove());
        } catch (Exception e) {
            plugin.getLogger().log(Level.FINE, "PacketPlayerNpc hide: " + e.getMessage());
        }
    }

    public void hideAll() {
        for (UUID id : new ArrayList<>(viewers)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) hide(p);
        }
        viewers.clear();
    }

    public void showNearby(double radius) {
        if (location.getWorld() == null) return;
        for (Player p : location.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(location) <= radius * radius) {
                show(p);
            } else {
                hide(p);
            }
        }
    }

    // ------------------------------------------------------------------
    // Packet builders
    // ------------------------------------------------------------------

    private Object createGameProfile() throws Exception {
        Object profile = gameProfileCtor.newInstance(uuid, name);
        if (textureValue != null && !textureValue.isBlank()) {
            Object props = gpGetProperties.invoke(profile);
            Object property;
            if (propertyCtor.getParameterCount() == 3) {
                property = propertyCtor.newInstance("textures", textureValue,
                    textureSignature != null ? textureSignature : "");
            } else {
                property = propertyCtor.newInstance("textures", textureValue);
            }
            try {
                propertyMapPut.invoke(props, "textures", property);
            } catch (Exception e) {
                // Multimap might use different put signature
                Method put = props.getClass().getMethod("put", Object.class, Object.class);
                put.invoke(props, "textures", property);
            }
        }
        return profile;
    }

    private Object createPlayerInfoAdd(Object gameProfile) throws Exception {
        // Preferred modern ctor: ClientboundPlayerInfoUpdatePacket(EnumSet.of(ADD_PLAYER), List<entry>)
        // Entry is a nested record / class built from GameProfile

        // Try: static factory createPlayerInitializing(List<ServerPlayer>) — won't work without real player

        // Build Entry via reflection
        Class<?> entryCls;
        try {
            entryCls = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Entry");
        } catch (ClassNotFoundException e) {
            entryCls = null;
        }

        EnumSet<?> actions = EnumSet.of((Enum) actionAddPlayer);

        if (entryCls != null) {
            // Entry(UUID, GameProfile, boolean listed, int latency, GameType, Component displayName, ...)
            Constructor<?>[] ctors = entryCls.getDeclaredConstructors();
            Object entry = null;
            for (Constructor<?> c : ctors) {
                c.setAccessible(true);
                Class<?>[] pt = c.getParameterTypes();
                try {
                    Object[] args = new Object[pt.length];
                    for (int i = 0; i < pt.length; i++) {
                        if (pt[i] == UUID.class) args[i] = uuid;
                        else if (pt[i].getName().contains("GameProfile")) args[i] = gameProfile;
                        else if (pt[i] == boolean.class || pt[i] == Boolean.class) args[i] = true;
                        else if (pt[i] == int.class || pt[i] == Integer.class) args[i] = 0;
                        else if (pt[i].isEnum()) args[i] = pt[i].getEnumConstants()[0]; // SURVIVAL
                        else args[i] = null;
                    }
                    entry = c.newInstance(args);
                    break;
                } catch (Exception ignored) {}
            }
            if (entry != null) {
                for (Constructor<?> c : packetInfoCls.getDeclaredConstructors()) {
                    c.setAccessible(true);
                    Class<?>[] pt = c.getParameterTypes();
                    if (pt.length == 2 && EnumSet.class.isAssignableFrom(pt[0]) && Collection.class.isAssignableFrom(pt[1])) {
                        return c.newInstance(actions, List.of(entry));
                    }
                }
            }
        }

        // Fallback: try Action + Collection<ServerPlayer> — not available
        throw new IllegalStateException("Cannot construct ClientboundPlayerInfoUpdatePacket on this server");
    }

    private Object createPlayerInfoRemove() throws Exception {
        return packetRemoveInfoCtor.newInstance(List.of(uuid));
    }

    private Object createAddEntity() throws Exception {
        // ClientboundAddEntityPacket(int id, UUID uuid, double x, double y, double z,
        //   float xRot, float yRot, EntityType<?> type, int data, Vec3 delta, double yHeadRot)
        Location loc = location;
        double x = loc.getX(), y = loc.getY(), z = loc.getZ();
        float yaw = loc.getYaw(), pitch = loc.getPitch();
        Object zero = vec3Ctor.newInstance(0.0, 0.0, 0.0);

        for (Constructor<?> c : packetAddEntityCls.getDeclaredConstructors()) {
            c.setAccessible(true);
            Class<?>[] pt = c.getParameterTypes();
            try {
                Object[] args = new Object[pt.length];
                int di = 0, fi = 0, ii = 0;
                for (int i = 0; i < pt.length; i++) {
                    String tn = pt[i].getName();
                    if (pt[i] == int.class) {
                        if (ii == 0) { args[i] = entityId; ii++; }
                        else args[i] = 0;
                    } else if (pt[i] == UUID.class) {
                        args[i] = uuid;
                    } else if (pt[i] == double.class) {
                        if (di == 0) args[i] = x;
                        else if (di == 1) args[i] = y;
                        else if (di == 2) args[i] = z;
                        else args[i] = (double) yaw;
                        di++;
                    } else if (pt[i] == float.class) {
                        args[i] = (fi++ == 0) ? pitch : yaw;
                    } else if (tn.contains("EntityType")) {
                        args[i] = entityTypePlayerValue;
                    } else if (tn.contains("Vec3")) {
                        args[i] = zero;
                    } else {
                        args[i] = null;
                    }
                }
                return c.newInstance(args);
            } catch (Exception ignored) {}
        }
        throw new IllegalStateException("Cannot construct ClientboundAddEntityPacket");
    }

    private Object createRemoveEntities() throws Exception {
        return packetRemoveEntitiesCtor.newInstance((Object) new int[]{entityId});
    }

    private void sendHeadRotation(Player player) {
        if (packetHeadCls == null) return;
        try {
            // ClientboundRotateHeadPacket(Entity, byte headYaw) or (int id, byte)
            byte head = (byte) (location.getYaw() * 256.0F / 360.0F);
            for (Constructor<?> c : packetHeadCls.getDeclaredConstructors()) {
                c.setAccessible(true);
                Class<?>[] pt = c.getParameterTypes();
                if (pt.length == 2 && pt[0] == int.class && pt[1] == byte.class) {
                    send(player, c.newInstance(entityId, head));
                    return;
                }
            }
        } catch (Exception ignored) {}
    }

    private void send(Player player, Object packet) throws Exception {
        Object handle = getHandlePlayer.invoke(player);
        Object connection = connectionField.get(handle);
        sendPacket.invoke(connection, packet);
    }

    /**
     * Apply a Paper PlayerProfile's textures onto this NPC and refresh viewers.
     */
    public void applyProfile(PlayerProfile profile) {
        if (profile == null) return;
        for (ProfileProperty prop : profile.getProperties()) {
            if ("textures".equals(prop.getName())) {
                setSkin(prop.getValue(), prop.getSignature());
                return;
            }
        }
    }
}
