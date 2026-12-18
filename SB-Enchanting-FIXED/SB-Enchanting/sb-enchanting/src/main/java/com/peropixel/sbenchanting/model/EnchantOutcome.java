package com.peropixel.sbenchanting.model;
public enum EnchantOutcome {
    SUCCESS         ("§a✔ Success!",        "Enchant applied/upgraded."),
    PARTIAL_SUCCESS ("§e⚠ Partial Success", "Reduced effect applied."),
    FAIL            ("§c✘ Failed",          "No change."),
    CRITICAL_FAIL   ("§4💀 Critical Fail!", "Enchant downgraded or destroyed!");
    private final String display, desc;
    EnchantOutcome(String d,String desc){display=d;this.desc=desc;}
    public String getDisplay(){return display;} public String getDesc(){return desc;}
}
