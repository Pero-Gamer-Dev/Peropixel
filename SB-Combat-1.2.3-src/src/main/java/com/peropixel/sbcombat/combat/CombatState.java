package com.peropixel.sbcombat.combat;

/** Current state of a CustomMob in its lifecycle. */
public enum CombatState {
    IDLE,       // not targeting anything
    SEARCHING,  // looking for targets within detectionRange
    TARGETING,  // has a target, moving toward it
    ATTACKING,  // within attackRange, executing attacks
    USING_ABILITY, // executing an ability
    FLEEING,    // below flee threshold (not used by default)
    DEAD,       // death processing
    RESPAWNING  // waiting in respawn queue
}
