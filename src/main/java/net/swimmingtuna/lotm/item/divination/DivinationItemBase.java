package net.swimmingtuna.lotm.item.divination;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.swimmingtuna.lotm.item.divination.task.DivinationSearchTask;

import java.util.Objects;

/**
 * Base class for divination items.
 *
 * This class intentionally contains no business logic. It only provides a shared
 * static flag, a constructor that forwards to {@link Item}, and an abstract
 * contract for beginning an asynchronous divination search.
 */
public abstract class DivinationItemBase extends Item {

	/** Global toggle used by client-side rendering/features to indicate spirit vision is enabled. */
	public static boolean SPIRIT_VISION = false;

	private final DivinationChannelMode defaultChannelMode;

	protected DivinationItemBase(Properties properties, DivinationChannelMode defaultChannelMode) {
		super(properties);
		this.defaultChannelMode = Objects.requireNonNull(defaultChannelMode, "defaultChannelMode");
	}

	protected DivinationChannelMode defaultChannelMode() {
		return defaultChannelMode;
	}

	/**
	 * Begin a divination search. Implementations should enqueue or create a
	 * {@link DivinationSearchTask} appropriate to the concrete item behavior.
	 * No business logic is provided here.
	 *
	 * @param player the server-side player initiating the search
	 * @param query the search query parameters
	 * @return a DivinationSearchTask representing the started search
	 */
	public abstract DivinationSearchTask beginSearch(ServerPlayer player, DivinationQuery query);
}
