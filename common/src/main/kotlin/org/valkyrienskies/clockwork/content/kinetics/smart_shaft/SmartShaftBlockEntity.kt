package org.valkyrienskies.clockwork.content.kinetics.smart_shaft

import com.simibubi.create.content.contraptions.AssemblyException
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform
import com.simibubi.create.foundation.utility.ServerSpeedProvider
import net.createmod.catnip.animation.LerpedFloat
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.Direction.Axis
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import org.valkyrienskies.clockwork.ClockworkMod
import org.valkyrienskies.clockwork.content.kinetics.smart_shaft.dual_link.ShaftDualLinkBehaviour
import org.valkyrienskies.clockwork.content.kinetics.smart_shaft.dual_link.SmartShaftFrequencySlot

open class SmartShaftBlockEntity(type: BlockEntityType<*>?, pos: BlockPos, state: BlockState) :
    SplitShaftBlockEntity(type, pos, state) {

    var isRunning = false
        private set

    var lastException: AssemblyException? = null


    //0 degrees is vertical. Shaft turns from -x to y degrees TODO: (x and y are configurable)
    private var shaftAngle = LerpedFloat.linear()
    private val chaser = LerpedFloat.Chaser.LINEAR

    private var direction = MovementDirection.STOP;

    enum class MovementDirection(val value: Int) {
        FORWARD(1),
        STOP(0),
        BACKWARD(-1)
    }

    private var lastPower: Int = 0
    private var currentPower: Int = 0

    /**
     * Only used by the CC peripheral so that it can set the angle manually
     * without it resetting / being meddled with by redstone
     */
    var isLocked = false

    var firstReceivedSignal = 0
    var secondReceivedSignal = 0

    private var linkFirst: ShaftDualLinkBehaviour? = null
    private var linkSecond: ShaftDualLinkBehaviour? = null

    val angularSpeed: Double
        get() {
            var speed = Math.abs(getSpeed() * 3 / 10f)
            if (level!!.isClientSide) speed *= ServerSpeedProvider.get()
            return speed.toDouble()
        }

    override fun addBehaviours(behaviours: MutableList<BlockEntityBehaviour>) {
        super.addBehaviours(behaviours)
        createSmartShaft()
        behaviours.add(linkFirst!!)
        behaviours.add(linkSecond!!)
    }

    private fun createSmartShaft() {
        val valueBoxes = ValueBoxTransform.Dual.makeSlots { first: Boolean -> SmartShaftFrequencySlot(first, true) }
        val valueBoxesSecond = ValueBoxTransform.Dual.makeSlots { first: Boolean -> SmartShaftFrequencySlot(first, false) }

        linkFirst = ShaftDualLinkBehaviour(this, valueBoxes, {setFirstSignal(it)}, true)
        linkSecond = ShaftDualLinkBehaviour(this, valueBoxesSecond, {setSecondSignal(it)},false)
    }

    fun setFirstSignal(power: Int) {
        firstReceivedSignal = power
    }

    fun setSecondSignal(power: Int) {
        secondReceivedSignal = power
    }

    override fun tick() {
        super.tick()

        checkTurnState()
        if (direction != MovementDirection.STOP) rotate()

        //println("${level?.isClientSide} ${ movedContraption?.getAngle(0f) }")
        if (level?.isClientSide != false) return

        // Don't update from redstone if we're locked
        if (isLocked) return

        lastPower = currentPower
        currentPower = getPower()

        shaftAngle.chase(currentPower * 22.5 / 15, angularSpeed, chaser)


        if (lastPower != currentPower) sendData()
    }

    private fun rotate() {
        this.shaftAngle.tickChaser();
    }

    //Check if it's time to stop the turn
    private fun checkTurnState() {
        if (shaftAngle.settled()) {
            direction = MovementDirection.STOP
            return;
        }

        direction = if (shaftAngle.value < shaftAngle.chaseTarget) MovementDirection.FORWARD else MovementDirection.BACKWARD
    }

    override fun read(tag: CompoundTag, clientPacket: Boolean) {
        super.read(tag, clientPacket)

        shaftAngle.setValue(tag.getFloat("BearingAngle").toDouble())
        shaftAngle.chase(tag.getFloat("TargetAngle").toDouble(), tag.getDouble("AngularSpeed"), chaser)
        isRunning = tag.getBoolean("IsRunning")
        isLocked = tag.getBoolean("IsLocked")
    }

    override fun write(tag: CompoundTag, clientPacket: Boolean) {
        super.write(tag, clientPacket)
        tag.putFloat("BearingAngle", shaftAngle.value)
        tag.putFloat("TargetAngle", shaftAngle.chaseTarget)
        tag.putBoolean("IsRunning", isRunning)
        tag.putBoolean("IsLocked", isLocked)
    }

    private fun getPowerDirection(): Direction {
        if (!blockState.hasProperty(DirectionalAxisKineticBlock.FACING) || !blockState.hasProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)) {
            ClockworkMod.LOGGER.error("Flap bearing block lacks FACING or AXIS_ALONG_FIRST_COORDINATE. Did the blockstate build incorrectly?")
            return Direction.UP // return UP, which is more or less redstone-less
        }

        val facing = blockState.getValue(DirectionalAxisKineticBlock.FACING)
        val axisAlong = blockState.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)

        if (facing.axis == Axis.Y) return if (axisAlong) Direction.WEST else Direction.NORTH
        return if (facing.axisDirection == Direction.AxisDirection.POSITIVE) {
            facing.clockWise
        } else {
            facing.counterClockWise
        }
    }

    open protected fun getPower(): Int {
        var power = 0
        if (firstReceivedSignal == 0 && secondReceivedSignal == 0) {

            val powerDirection = getPowerDirection()

            power += level!!.getSignal(blockPos.relative(powerDirection), powerDirection)
            power -= level!!.getSignal(blockPos.relative(powerDirection.opposite), powerDirection.opposite)

        } else {
            if (!blockState.hasProperty(BlockStateProperties.FACING)) return 0

            // This needs to be done, otherwise flap contraption will turn the wrong way
            val facing = blockState.getValue(BlockStateProperties.FACING)
            if (facing == Direction.EAST || facing == Direction.SOUTH) return secondReceivedSignal - firstReceivedSignal


            power = firstReceivedSignal - secondReceivedSignal
        }

        return power
    }

    override fun getRotationSpeedModifier(face: Direction?): Float {
        return direction.value.toFloat();
    }

    fun getInterpolatedAngle(partialTicks: Float): Float {
        return shaftAngle.getValue(partialTicks)
    }

    fun setAngle(forcedAngle: Float) {
        shaftAngle.setValue(forcedAngle.toDouble())
        shaftAngle.updateChaseTarget(forcedAngle)
    }
}
