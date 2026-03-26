package org.valkyrienskies.clockwork.content.kinetics.smart_shaft

import com.mojang.math.Axis
import com.simibubi.create.AllPartialModels
import com.simibubi.create.content.contraptions.bearing.IBearingBlockEntity
import com.simibubi.create.content.kinetics.base.KineticBlockEntity
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual
import com.simibubi.create.content.kinetics.transmission.SplitShaftRenderer
import com.simibubi.create.content.kinetics.transmission.SplitShaftVisual
import dev.engine_room.flywheel.api.instance.Instance
import dev.engine_room.flywheel.api.visual.DynamicVisual
import dev.engine_room.flywheel.api.visualization.VisualizationContext
import dev.engine_room.flywheel.lib.instance.InstanceTypes
import dev.engine_room.flywheel.lib.instance.OrientedInstance
import dev.engine_room.flywheel.lib.model.Models
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual
import net.createmod.catnip.math.AngleHelper
import net.minecraft.core.Direction
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import org.joml.Quaternionf
import org.valkyrienskies.clockwork.ClockworkPartials
import java.util.function.Consumer

class SmartShaftVisual<B>(context: VisualizationContext, blockEntity: B, partialTick: Float) :
    SplitShaftVisual(context, blockEntity, partialTick)
        where B : SmartShaftBlockEntity {

    init {
    }
}