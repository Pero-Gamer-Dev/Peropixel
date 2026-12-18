package com.peropixel.sbmenus.armorvault;

import org.bukkit.inventory.ItemStack;

import java.util.Base64;

public final class ArmorSet {
    private String name;
    private ItemStack helmet;
    private ItemStack chestplate;
    private ItemStack leggings;
    private ItemStack boots;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ItemStack getHelmet() { return helmet; }
    public void setHelmet(ItemStack helmet) { this.helmet = helmet; }
    public ItemStack getChestplate() { return chestplate; }
    public void setChestplate(ItemStack chestplate) { this.chestplate = chestplate; }
    public ItemStack getLeggings() { return leggings; }
    public void setLeggings(ItemStack leggings) { this.leggings = leggings; }
    public ItemStack getBoots() { return boots; }
    public void setBoots(ItemStack boots) { this.boots = boots; }

    public ItemStack[] pieces() { return new ItemStack[]{helmet, chestplate, leggings, boots}; }

    public boolean isEmpty() {
        return isAir(helmet) && isAir(chestplate) && isAir(leggings) && isAir(boots);
    }

    public int pieceCount() {
        int n = 0;
        for (ItemStack s : pieces()) if (!isAir(s)) n++;
        return n;
    }

    public void setPiece(int index, ItemStack stack) {
        switch (index) {
            case 0 -> helmet = stack;
            case 1 -> chestplate = stack;
            case 2 -> leggings = stack;
            case 3 -> boots = stack;
        }
    }

    public static boolean isAir(ItemStack s) {
        return s == null || s.getType().isAir();
    }

    public String serialize() {
        String[] parts = new String[5];
        parts[0] = name == null ? "" : name.replace("|", "/");
        parts[1] = encode(helmet);
        parts[2] = encode(chestplate);
        parts[3] = encode(leggings);
        parts[4] = encode(boots);
        return String.join("|", parts);
    }

    public static ArmorSet deserialize(String raw) {
        ArmorSet set = new ArmorSet();
        if (raw == null || raw.isBlank()) return set;
        String[] parts = raw.split("\\|", -1);
        if (parts.length > 0 && !parts[0].isBlank()) set.name = parts[0];
        if (parts.length > 1) set.helmet = decode(parts[1]);
        if (parts.length > 2) set.chestplate = decode(parts[2]);
        if (parts.length > 3) set.leggings = decode(parts[3]);
        if (parts.length > 4) set.boots = decode(parts[4]);
        return set;
    }

    private static String encode(ItemStack stack) {
        if (isAir(stack)) return "";
        try {
            return Base64.getEncoder().encodeToString(stack.serializeAsBytes());
        } catch (Exception e) {
            return "";
        }
    }

    private static ItemStack decode(String b64) {
        if (b64 == null || b64.isBlank()) return null;
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(b64));
        } catch (Exception e) {
            return null;
        }
    }
}
