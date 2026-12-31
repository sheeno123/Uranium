package dev.uranium.client.mixin.distant.loading;

import dev.uranium.Uranium;
import dev.uranium.client.distant.DistantLand;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody should have to watch the land appear. */
@Mixin(LevelLoadTracker.class)
abstract class LevelLoadTrackerMixin {
	/** In milliseconds. A slow computer with a wide range would need minutes, and the rest can come later. */
	@Unique
	private static final long URANIUM$LONGEST = 60000L;
	@Unique
	private long uranium$since;
	@Unique
	private boolean uranium$isOver;

	@Inject(method = "isLevelReady", at = @At("RETURN"), cancellable = true)
	private void uranium$waitForLand(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() || this.uranium$isOver) {
			return;
		}

		long now = Util.getMillis();
		this.uranium$since = this.uranium$since == 0L ? now : this.uranium$since;
		boolean waits = DistantLand.isComing() && now - this.uranium$since < URANIUM$LONGEST;
		DistantLand.await(waits);
		if (waits) {
			cir.setReturnValue(false);
		} else {
			this.uranium$isOver = true;
			Uranium.LOGGER.info("The loading screen waited {} ms for distant land", now - this.uranium$since);
		}
	}
}
