package com.ssomar.score.commands.runnable.block.commands.inline_mineincube;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.Nullable;

/**
 * Stripped-down copy of org.bukkit.util.RayTraceResult, which doesn't exist before 1.13.
 * INLINE_MINEINCUBE only needs the hit block face, so that is all this keeps.
 */
public class RayTraceResult {

    private final BlockFace hitBlockFace;

    /**
     * Creates a RayTraceResult.
     *
     * @param hitBlockFace the hit block face
     */
    public RayTraceResult(@Nullable BlockFace hitBlockFace) {
        this.hitBlockFace = hitBlockFace;
    }

    /**
     * Gets the hit block face.
     *
     * @return the hit block face, or <code>null</code> if not available
     */
    @Nullable
    public BlockFace getHitBlockFace() {
        return hitBlockFace;
    }

}
