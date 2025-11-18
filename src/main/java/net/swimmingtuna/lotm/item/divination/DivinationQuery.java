package net.swimmingtuna.lotm.item.divination;

/**
 * Immutable query parameters for divination searches.
 */
public record DivinationQuery(
		DivinationTargetType type,
		String targetKey,
		int radius,
		int searchPoints,
		int perTickBudget,
		int minChannelTicks
) {
	public DivinationQuery {
		if (targetKey == null) targetKey = "";
	}
}

