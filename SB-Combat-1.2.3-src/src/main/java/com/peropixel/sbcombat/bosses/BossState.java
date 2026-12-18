package com.peropixel.sbcombat.bosses;

/** State of a Boss entity during its lifecycle. */
public enum BossState {
    WAITING,        // arena ready, no players
    ACTIVE,         // in combat
    PHASE_TRANSITION, // animating phase change
    ENRAGED,        // below enrage threshold
    DEAD,           // death sequence
    RESPAWNING      // cooldown before next spawn
}
