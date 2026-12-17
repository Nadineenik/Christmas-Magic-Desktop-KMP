package com.nadinee.christmasmagic.desktop

enum class CharacterKind(val id: String, val displayName: String, val defaultScalePercent: Int) {
    SANTA("santa", "Санта", 100),
    SNOWMAN("snowman", "Снеговик", 90),
    TREE("tree", "Ёлочка", 80),
    REINDEER("reindeer", "Оленёнок", 75)
}

enum class ActorPose(val suffix: String) {
    IDLE("idle"),
    WALK("walk"),
    RUN("run"),
    WAVE("wave"),
    JUMP("jump"),
    DANCE("dance"),
    CELEBRATE("celebrate"),
    SLEEP("sleep")
}

enum class ActiveScene {
    NONE,
    SANTA_SNOWMAN_MEETING,
    TREE_DEER_REUNION,
    GIFT_DROP
}

data class ActorState(
    val id: CharacterKind,
    val xDp: Float,
    val yOffsetDp: Float = 0f,
    val facingRight: Boolean = true,
    val pose: ActorPose = ActorPose.IDLE,
    val baseHeightDp: Float,
    val scalePercent: Int,
    val speech: String? = null,
    val isDragging: Boolean = false,
    val visible: Boolean = true,
    val tapTimerSec: Float = 0f
)

data class WorldState(
    val actors: List<ActorState>,
    val screenWidthDp: Float,
    val screenHeightDp: Float = 1080f,
    val isPaused: Boolean = false,
    val isSleeping: Boolean = false,
    val scaleMultiplier: Float = 0.85f,
    val activeScene: ActiveScene = ActiveScene.NONE,
    val sceneTimerSec: Float = 0f,
    val sceneCooldownSec: Float = 0f,
    val autoScenesEnabled: Boolean = false,
    val giftVisible: Boolean = false,
    val giftXDp: Float = 0f,
    val giftYDp: Float = 0f,
    val isGiftDragging: Boolean = false,
    val showSnow: Boolean = true,
    val showGarland: Boolean = false,
    val showIcicles: Boolean = false
)

object ChristmasWorldEngine {

    fun createInitialWorld(screenWidthDp: Float, screenHeightDp: Float = 1080f): WorldState {
        val safeW = screenWidthDp.coerceAtLeast(800f)
        val safeH = screenHeightDp.coerceAtLeast(600f)
        val actors = listOf(
            ActorState(
                id = CharacterKind.SANTA,
                xDp = safeW * 0.14f,
                facingRight = true,
                pose = ActorPose.WALK,
                baseHeightDp = 210f,
                scalePercent = 100
            ),
            ActorState(
                id = CharacterKind.SNOWMAN,
                xDp = safeW * 0.36f,
                facingRight = false,
                pose = ActorPose.WALK,
                baseHeightDp = 189f,
                scalePercent = 90
            ),
            ActorState(
                id = CharacterKind.TREE,
                xDp = safeW * 0.62f,
                facingRight = true,
                pose = ActorPose.IDLE,
                baseHeightDp = 168f,
                scalePercent = 80
            ),
            ActorState(
                id = CharacterKind.REINDEER,
                xDp = safeW * 0.78f,
                facingRight = false,
                pose = ActorPose.RUN,
                baseHeightDp = 158f,
                scalePercent = 75
            )
        )
        return WorldState(
            actors = actors,
            screenWidthDp = safeW,
            screenHeightDp = safeH,
            giftXDp = safeW * 0.54f
        )
    }

    fun step(world: WorldState, deltaSec: Float, randomValue: Float = 0.5f): WorldState {
        if (world.isSleeping) {
            return world.copy(
                actors = world.actors.map { actor ->
                    if (actor.isDragging) return@map actor
                    val nextTap = (actor.tapTimerSec - deltaSec).coerceAtLeast(0f)
                    actor.copy(
                        pose = ActorPose.SLEEP,
                        tapTimerSec = nextTap,
                        speech = if (nextTap > 0f) actor.speech else "Zzz..."
                    )
                }
            )
        }

        if (world.isPaused) {
            return world.copy(
                actors = world.actors.map { actor ->
                    if (actor.isDragging) return@map actor
                    val nextTap = (actor.tapTimerSec - deltaSec).coerceAtLeast(0f)
                    if (nextTap > 0f) {
                        actor.copy(tapTimerSec = nextTap)
                    } else {
                        actor.copy(pose = ActorPose.IDLE, tapTimerSec = 0f, speech = null)
                    }
                }
            )
        }

        var nextScene = world.activeScene
        var nextTimer = (world.sceneTimerSec - deltaSec).coerceAtLeast(0f)
        var nextCooldown = (world.sceneCooldownSec - deltaSec).coerceAtLeast(0f)

        if (nextScene != ActiveScene.NONE && nextTimer <= 0f) {
            nextScene = ActiveScene.NONE
            nextCooldown = 12f
        }

        val santa = world.actors.firstOrNull { it.id == CharacterKind.SANTA }
        val snowman = world.actors.firstOrNull { it.id == CharacterKind.SNOWMAN }
        val tree = world.actors.firstOrNull { it.id == CharacterKind.TREE }
        val reindeer = world.actors.firstOrNull { it.id == CharacterKind.REINDEER }

        if (world.autoScenesEnabled && nextScene == ActiveScene.NONE && nextCooldown <= 0f) {
            if (santa != null && snowman != null && santa.visible && snowman.visible) {
                if (!santa.isDragging && !snowman.isDragging && kotlin.math.abs(santa.xDp - snowman.xDp) < 130f) {
                    nextScene = ActiveScene.SANTA_SNOWMAN_MEETING
                    nextTimer = 3.2f
                }
            }
            if (nextScene == ActiveScene.NONE && tree != null && reindeer != null && tree.visible && reindeer.visible) {
                if (!tree.isDragging && !reindeer.isDragging && kotlin.math.abs(tree.xDp - reindeer.xDp) < 120f) {
                    nextScene = ActiveScene.TREE_DEER_REUNION
                    nextTimer = 3.0f
                }
            }
        }

        val maxX = (world.screenWidthDp - 140f).coerceAtLeast(160f)

        val updatedActors = world.actors.map { actor ->
            if (actor.isDragging || !actor.visible) return@map actor

            val nextTap = (actor.tapTimerSec - deltaSec).coerceAtLeast(0f)

            if (nextScene == ActiveScene.SANTA_SNOWMAN_MEETING &&
                (actor.id == CharacterKind.SANTA || actor.id == CharacterKind.SNOWMAN)
            ) {
                val other = if (actor.id == CharacterKind.SANTA) snowman!! else santa!!
                return@map actor.copy(
                    pose = ActorPose.WAVE,
                    facingRight = other.xDp > actor.xDp,
                    speech = if (actor.id == CharacterKind.SANTA) "Хо-хо-хо!" else "С праздником!",
                    tapTimerSec = 0f
                )
            }

            if (nextScene == ActiveScene.TREE_DEER_REUNION &&
                (actor.id == CharacterKind.TREE || actor.id == CharacterKind.REINDEER)
            ) {
                return@map actor.copy(
                    pose = ActorPose.DANCE,
                    speech = if (actor.id == CharacterKind.REINDEER) "Ура, ёлочка!" else "Сияем!",
                    tapTimerSec = 0f
                )
            }

            if (nextScene == ActiveScene.GIFT_DROP) {
                return@map actor.copy(
                    pose = ActorPose.CELEBRATE,
                    speech = if (actor.id == CharacterKind.SANTA) "Подарок!" else null,
                    tapTimerSec = 0f
                )
            }

            if (nextTap > 0f) {
                return@map actor.copy(tapTimerSec = nextTap)
            }

            if (actor.id == CharacterKind.TREE) {
                return@map actor.copy(
                    pose = ActorPose.IDLE,
                    speech = null,
                    tapTimerSec = 0f
                )
            }

            val speed = when (actor.id) {
                CharacterKind.SANTA -> 48f
                CharacterKind.SNOWMAN -> 40f
                CharacterKind.REINDEER -> 70f
                CharacterKind.TREE -> 0f
            }

            val dir = if (actor.facingRight) 1f else -1f
            var nextX = actor.xDp + dir * speed * deltaSec
            var nextFacing = actor.facingRight

            if (nextX < 24f) {
                nextX = 24f
                nextFacing = true
            } else if (nextX > maxX) {
                nextX = maxX
                nextFacing = false
            }

            // Оленёнок всегда плавно бежит, остальные идут шагом — без дёргания
            val pose = if (actor.id == CharacterKind.REINDEER) ActorPose.RUN else ActorPose.WALK

            actor.copy(
                xDp = nextX,
                facingRight = nextFacing,
                pose = pose,
                speech = null,
                tapTimerSec = 0f
            )
        }

        return world.copy(
            actors = updatedActors,
            activeScene = nextScene,
            sceneTimerSec = nextTimer,
            sceneCooldownSec = nextCooldown
        )
    }

    fun dragBy(world: WorldState, kind: CharacterKind, deltaX: Float, deltaY: Float): WorldState {
        val maxX = (world.screenWidthDp - 120f).coerceAtLeast(100f)
        val minY = -(world.screenHeightDp - 140f).coerceAtLeast(140f)
        return world.copy(
            actors = world.actors.map { actor ->
                if (actor.id != kind) return@map actor
                val newX = (actor.xDp + deltaX).coerceIn(16f, maxX)
                val newY = (actor.yOffsetDp + deltaY).coerceIn(minY, 10f)
                actor.copy(
                    xDp = newX,
                    yOffsetDp = newY,
                    isDragging = true,
                    pose = ActorPose.JUMP,
                    speech = "Ой-ой!",
                    tapTimerSec = 0f
                )
            }
        )
    }

    fun endDrag(world: WorldState, kind: CharacterKind): WorldState {
        return world.copy(
            actors = world.actors.map { actor ->
                if (actor.id != kind) actor
                else actor.copy(
                    isDragging = false,
                    pose = if (world.isSleeping) ActorPose.SLEEP else ActorPose.IDLE,
                    speech = if (world.isSleeping) "Zzz..." else null,
                    tapTimerSec = 0f
                )
            }
        )
    }

    fun dragGiftBy(world: WorldState, deltaX: Float, deltaY: Float): WorldState {
        val maxX = (world.screenWidthDp - 90f).coerceAtLeast(100f)
        val minY = -(world.screenHeightDp - 110f).coerceAtLeast(100f)
        return world.copy(
            giftXDp = (world.giftXDp + deltaX).coerceIn(16f, maxX),
            giftYDp = (world.giftYDp + deltaY).coerceIn(minY, 8f),
            isGiftDragging = true
        )
    }

    fun endGiftDrag(world: WorldState): WorldState = world.copy(isGiftDragging = false)

    fun toggleGift(world: WorldState): WorldState {
        if (world.giftVisible) {
            return world.copy(giftVisible = false, isGiftDragging = false)
        }
        val tree = world.actors.firstOrNull { it.id == CharacterKind.TREE }
        val defaultX = ((tree?.xDp ?: (world.screenWidthDp * 0.55f)) - 76f).coerceIn(24f, (world.screenWidthDp - 100f).coerceAtLeast(100f))
        return world.copy(
            giftVisible = true,
            giftXDp = defaultX,
            giftYDp = 0f,
            isGiftDragging = false
        )
    }

    fun onCharacterTapped(world: WorldState, kind: CharacterKind): WorldState {
        return world.copy(
            actors = world.actors.map { actor ->
                if (actor.id != kind) actor
                else if (world.isSleeping) {
                    actor.copy(
                        pose = ActorPose.SLEEP,
                        speech = "Тсс... сплю",
                        tapTimerSec = 2.0f
                    )
                } else {
                    actor.copy(
                        pose = ActorPose.WAVE,
                        tapTimerSec = 2.4f,
                        speech = when (kind) {
                            CharacterKind.SANTA -> "Хо-хо-хо!"
                            CharacterKind.SNOWMAN -> "Привет!"
                            CharacterKind.TREE -> "Блеск!"
                            CharacterKind.REINDEER -> "Скок-поскок!"
                        }
                    )
                }
            }
        )
    }

    fun triggerScene(world: WorldState, scene: ActiveScene): WorldState {
        if (scene != ActiveScene.GIFT_DROP && world.activeScene == scene) {
            return stopScene(world)
        }
        return when (scene) {
            ActiveScene.GIFT_DROP -> {
                val santa = world.actors.firstOrNull { it.id == CharacterKind.SANTA }
                world.copy(
                    isPaused = false,
                    isSleeping = false,
                    activeScene = ActiveScene.GIFT_DROP,
                    sceneTimerSec = 3.2f,
                    giftVisible = true,
                    giftXDp = (santa?.xDp ?: (world.screenWidthDp * 0.4f)) + 30f,
                    giftYDp = 0f
                )
            }
            ActiveScene.SANTA_SNOWMAN_MEETING, ActiveScene.TREE_DEER_REUNION -> {
                world.copy(
                    isPaused = false,
                    isSleeping = false,
                    activeScene = scene,
                    sceneTimerSec = 3.2f
                )
            }
            ActiveScene.NONE -> stopScene(world)
        }
    }

    fun stopScene(world: WorldState): WorldState {
        return world.copy(
            activeScene = ActiveScene.NONE,
            sceneTimerSec = 0f,
            sceneCooldownSec = 12f,
            actors = world.actors.map { actor ->
                actor.copy(
                    pose = if (world.isSleeping) ActorPose.SLEEP else ActorPose.IDLE,
                    speech = if (world.isSleeping) "Zzz..." else null
                )
            }
        )
    }

    fun toggleAutoScenes(world: WorldState): WorldState {
        val next = !world.autoScenesEnabled
        return if (!next) {
            stopScene(world).copy(autoScenesEnabled = false)
        } else {
            world.copy(autoScenesEnabled = true, sceneCooldownSec = 0f)
        }
    }

    fun toggleSleep(world: WorldState): WorldState {
        val nextSleeping = !world.isSleeping
        return world.copy(
            isSleeping = nextSleeping,
            activeScene = if (nextSleeping) ActiveScene.NONE else world.activeScene,
            sceneTimerSec = if (nextSleeping) 0f else world.sceneTimerSec,
            actors = world.actors.map { actor ->
                actor.copy(
                    pose = if (nextSleeping) ActorPose.SLEEP else ActorPose.IDLE,
                    speech = if (nextSleeping) "Zzz..." else null,
                    tapTimerSec = 0f
                )
            }
        )
    }

    fun toggleActorVisibility(world: WorldState, kind: CharacterKind): WorldState {
        return world.copy(
            actors = world.actors.map { actor ->
                if (actor.id == kind) actor.copy(visible = !actor.visible) else actor
            }
        )
    }

    fun setScaleMultiplier(world: WorldState, multiplier: Float): WorldState {
        return world.copy(scaleMultiplier = multiplier.coerceIn(0.6f, 1.3f))
    }

    fun togglePause(world: WorldState): WorldState = world.copy(isPaused = !world.isPaused)

    fun toggleSnow(world: WorldState): WorldState = world.copy(showSnow = !world.showSnow)
    fun toggleGarland(world: WorldState): WorldState = world.copy(showGarland = !world.showGarland)

    fun toggleIcicles(world: WorldState): WorldState = world.copy(showIcicles = !world.showIcicles)
}
