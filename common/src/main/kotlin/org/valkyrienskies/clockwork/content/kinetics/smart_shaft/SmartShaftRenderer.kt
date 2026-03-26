package org.valkyrienskies.clockwork.content.kinetics.smart_shaft

import com.mojang.blaze3d.vertex.PoseStack
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity
import com.simibubi.create.content.kinetics.transmission.SplitShaftRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import org.valkyrienskies.clockwork.content.kinetics.smart_shaft.dual_link.ShaftDualLinkRenderer

class SmartShaftRenderer(context: BlockEntityRendererProvider.Context) :
    SplitShaftRenderer(context) {
    override fun renderSafe(
        be: SplitShaftBlockEntity,
        partialTicks: Float,
        ms: PoseStack,
        buffer: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        //if (VisualizationManager.supportsVisualization(be.getLevel())) return

        super.renderSafe(be, partialTicks, ms, buffer, light, overlay)

        ShaftDualLinkRenderer.renderOnBlockEntity(be, partialTicks, ms, buffer, light, overlay)
    }
}
