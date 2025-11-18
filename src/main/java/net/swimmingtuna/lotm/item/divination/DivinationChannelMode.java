package net.swimmingtuna.lotm.item.divination;

/**
 * Determines how a divination task behaves relative to the caster's movement.
 * <ul>
 *     <li>{@link #FROZEN} tasks are anchored to the initial cast position and
 *     cancel if the caster moves.</li>
 *     <li>{@link #LIVE} tasks continue even if the caster moves after casting.</li>
 * </ul>
 */
public enum DivinationChannelMode {
    FROZEN,
    LIVE;

    public boolean allowsMovement() {
        return this == LIVE;
    }
}
