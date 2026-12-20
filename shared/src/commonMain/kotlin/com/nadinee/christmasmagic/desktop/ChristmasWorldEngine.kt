package com.nadinee.christmasmagic.desktop

import kotlin.math.abs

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
    GIFT_DROP,
    KRAMPUS_ABYSS,
    GRINCH_THEFT
}

enum class GrinchPhase {
    STEALING,
    WAITING,
    RETURNING
}

data class GrinchState(
    val phase: GrinchPhase = GrinchPhase.STEALING,
    val xDp: Float = 0f,
    val facingRight: Boolean = false,
    val timerSec: Float = 0f,
    val speech: String? = "Хе-хе, заберу праздник!",
    val calledFriends: Boolean = false,
    val santaWalkingOut: Boolean = false,
    val santaLeftScreen: Boolean = false,
    val stolenGarland: Boolean = false,
    val stolenTree: Boolean = false,
    val stolenGift: Boolean = false
)

data class ActorState(
    val id: CharacterKind,
    val xDp: Float,
    val yOffsetDp: Float = 0f,
    val dodgeYDp: Float = 0f,
    val facingRight: Boolean = true,
    val pose: ActorPose = ActorPose.IDLE,
    val baseHeightDp: Float,
    val scalePercent: Int,
    val speech: String? = null,
    val isDragging: Boolean = false,
    val visible: Boolean = true,
    val tapTimerSec: Float = 0f,
    val vxDpPerSec: Float = 0f,
    val vyDpPerSec: Float = 0f,
    val eliminatedByKrampus: Boolean = false
)

data class KrampusEvent(
    val riftXDp: Float,
    val riftTopYOffsetDp: Float,
    val victimIds: List<CharacterKind>,
    val startXs: Map<CharacterKind, Float>,
    val startYOffsets: Map<CharacterKind, Float>,
    val elapsedSec: Float = 0f,
    val durationSec: Float = 2.6f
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
    val showIcicles: Boolean = false,
    val krampusEvent: KrampusEvent? = null,
    val krampusWinner: CharacterKind? = null,
    val krampusWinnerTimerSec: Float = 0f,
    val showCountdown: Boolean = false,
    val grinch: GrinchState? = null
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
        if (world.activeScene == ActiveScene.KRAMPUS_ABYSS) {
            return stepKrampusAbyss(world, deltaSec)
        }
        if (world.activeScene == ActiveScene.GRINCH_THEFT) {
            return stepGrinchTheft(world, deltaSec)
        }

        if (world.isSleeping) {
            return world.copy(
                actors = world.actors.map { actor ->
                    if (actor.isDragging) return@map actor
                    val nextTap = (actor.tapTimerSec - deltaSec).coerceAtLeast(0f)
                    actor.copy(
                        pose = ActorPose.SLEEP,
                        dodgeYDp = moveToward(actor.dodgeYDp, 0f, 90f * deltaSec),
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
                        actor.copy(
                            pose = ActorPose.IDLE,
                            dodgeYDp = moveToward(actor.dodgeYDp, 0f, 90f * deltaSec),
                            tapTimerSec = 0f,
                            speech = null
                        )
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
                if (!santa.isDragging && !snowman.isDragging && abs(santa.xDp - snowman.xDp) < 130f) {
                    nextScene = ActiveScene.SANTA_SNOWMAN_MEETING
                    nextTimer = 3.2f
                }
            }
            if (nextScene == ActiveScene.NONE && tree != null && reindeer != null && tree.visible && reindeer.visible) {
                if (!tree.isDragging && !reindeer.isDragging && abs(tree.xDp - reindeer.xDp) < 120f) {
                    nextScene = ActiveScene.TREE_DEER_REUNION
                    nextTimer = 3.0f
                }
            }
        }

        val maxX = (world.screenWidthDp - 140f).coerceAtLeast(160f)

        val targetDodge = mutableMapOf<CharacterKind, Float>()
        world.actors.forEach { targetDodge[it.id] = 0f }
        if (nextScene == ActiveScene.NONE) {
            val visibleActors = world.actors.filter { it.visible && !it.isDragging }
            for (i in visibleActors.indices) {
                for (j in i + 1 until visibleActors.size) {
                    val a = visibleActors[i]
                    val b = visibleActors[j]
                    val dx = abs(a.xDp - b.xDp)
                    val dy = abs(a.yOffsetDp - b.yOffsetDp)
                    if (dx < 115f && dy < 70f) {
                        if (a.id != CharacterKind.TREE && b.id != CharacterKind.TREE) {
                            targetDodge[a.id] = -34f
                            targetDodge[b.id] = 10f
                        } else if (a.id == CharacterKind.TREE) {
                            targetDodge[b.id] = -36f
                        } else {
                            targetDodge[a.id] = -36f
                        }
                    }
                }
            }
        }

        val updatedActors = world.actors.map { actor ->
            if (actor.isDragging || !actor.visible) return@map actor

            val nextTap = (actor.tapTimerSec - deltaSec).coerceAtLeast(0f)
            val smoothDodge = moveToward(actor.dodgeYDp, targetDodge[actor.id] ?: 0f, 110f * deltaSec)

            if (nextScene == ActiveScene.SANTA_SNOWMAN_MEETING &&
                (actor.id == CharacterKind.SANTA || actor.id == CharacterKind.SNOWMAN)
            ) {
                val other = if (actor.id == CharacterKind.SANTA) snowman!! else santa!!
                return@map actor.copy(
                    pose = ActorPose.WAVE,
                    facingRight = other.xDp > actor.xDp,
                    dodgeYDp = smoothDodge,
                    speech = if (actor.id == CharacterKind.SANTA) "Хо-хо-хо!" else "С праздником!",
                    tapTimerSec = 0f
                )
            }

            if (nextScene == ActiveScene.TREE_DEER_REUNION &&
                (actor.id == CharacterKind.TREE || actor.id == CharacterKind.REINDEER)
            ) {
                return@map actor.copy(
                    pose = ActorPose.DANCE,
                    dodgeYDp = smoothDodge,
                    speech = if (actor.id == CharacterKind.REINDEER) "Ура, ёлочка!" else "Сияем!",
                    tapTimerSec = 0f
                )
            }

            if (nextScene == ActiveScene.GIFT_DROP) {
                return@map actor.copy(
                    pose = ActorPose.CELEBRATE,
                    dodgeYDp = smoothDodge,
                    speech = if (actor.id == CharacterKind.SANTA) "Подарок!" else null,
                    tapTimerSec = 0f
                )
            }

            if (nextTap > 0f) {
                return@map actor.copy(tapTimerSec = nextTap, dodgeYDp = smoothDodge)
            }

            if (actor.id == CharacterKind.TREE) {
                return@map actor.copy(
                    pose = ActorPose.IDLE,
                    dodgeYDp = 0f,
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

            val pose = if (actor.id == CharacterKind.REINDEER) ActorPose.RUN else ActorPose.WALK

            actor.copy(
                xDp = nextX,
                dodgeYDp = smoothDodge,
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

    private fun stepGrinchTheft(world: WorldState, deltaSec: Float): WorldState {
        val g = world.grinch ?: return stopScene(world)
        val tree = world.actors.firstOrNull { it.id == CharacterKind.TREE }
        val treeSpotX = tree?.xDp ?: (world.screenWidthDp * 0.62f)
        val restSpotX = (world.screenWidthDp * 0.76f).coerceAtMost(world.screenWidthDp - 190f)

        var nextTimer = g.timerSec + deltaSec
        var nextPhase = g.phase
        var nextX = g.xDp
        var nextFacing = g.facingRight
        var nextSpeech = g.speech
        var nextStolenGarland = g.stolenGarland
        var nextStolenTree = g.stolenTree
        var nextStolenGift = g.stolenGift
        var nextShowGarland = world.showGarland
        var nextGiftVisible = world.giftVisible
        var nextSantaWalkingOut = g.santaWalkingOut
        var nextSantaLeft = g.santaLeftScreen

        when (g.phase) {
            GrinchPhase.STEALING -> {
                if (nextTimer < 1.3f) {
                    val targetX = treeSpotX + 24f
                    nextFacing = targetX > nextX
                    nextX = moveToward(nextX, targetX, 260f * deltaSec)
                    nextSpeech = "Хе-хе! Всё заберу!"
                } else {
                    if (!nextStolenTree) {
                        nextStolenGarland = true
                        nextStolenTree = true
                        nextStolenGift = true
                        nextShowGarland = false
                        nextGiftVisible = false
                    }
                    nextFacing = restSpotX > nextX
                    nextX = moveToward(nextX, restSpotX, 220f * deltaSec)
                    nextSpeech = "Всё в моём мешке!"

                    if (nextTimer >= 2.8f) {
                        nextPhase = GrinchPhase.WAITING
                        nextTimer = 0f
                        nextFacing = false
                        nextSpeech = "Позовите меня или пусть Санта уйдёт!"
                    }
                }
            }

            GrinchPhase.WAITING -> {
                // Проверяем: если Санта в процессе ухода — ведём его к краю экрана
                if (nextSantaWalkingOut && !nextSantaLeft) {
                    val santaActor = world.actors.firstOrNull { it.id == CharacterKind.SANTA }
                    if (santaActor != null && santaActor.xDp <= -150f) {
                        nextSantaLeft = true
                        nextSantaWalkingOut = false
                    }
                }

                // Подсказка от Гринча в зависимости от выполненных условий
                nextSpeech = when {
                    g.calledFriends && !nextSantaLeft -> "Хм, мило... но Санта ещё тут!"
                    !g.calledFriends && nextSantaLeft -> "Санта ушёл... а позвать меня?"
                    else -> "Не отдам, пока не позовёте или Санта не уйдёт!"
                }

                // Оба условия выполнены -> Гринч смягчается и возвращает праздник!
                if (g.calledFriends || nextSantaLeft) {
                    nextPhase = GrinchPhase.RETURNING
                    nextTimer = 0f
                    nextFacing = treeSpotX > nextX
                    nextSpeech = "Правда зовёте? Возвращаю!"
                }
            }

            GrinchPhase.RETURNING -> {
                val targetX = (treeSpotX - 70f).coerceAtLeast(160f)
                nextFacing = targetX > nextX
                nextX = moveToward(nextX, targetX, 200f * deltaSec)

                if (nextTimer >= 0.85f && nextStolenTree) {
                    nextStolenGarland = false
                    nextStolenTree = false
                    nextStolenGift = false
                    nextShowGarland = true
                    nextGiftVisible = true
                }

                nextSpeech = if (nextTimer < 1.2f) "Возвращаю ёлку и гирлянду!" else "С Новым годом, друзья!"

                if (nextTimer >= 3.6f) {
                    // Завершаем сцену: Санта и все остальные счастливо возвращаются с подарками
                    return world.copy(
                        activeScene = ActiveScene.NONE,
                        sceneTimerSec = 0f,
                        sceneCooldownSec = 10f,
                        showGarland = true,
                        giftVisible = true,
                        grinch = null,
                        actors = world.actors.map { actor ->
                            actor.copy(
                                xDp = if (actor.id == CharacterKind.SANTA) world.screenWidthDp * 0.14f else actor.xDp,
                                yOffsetDp = 0f,
                                facingRight = actor.id == CharacterKind.SANTA || actor.facingRight,
                                pose = when (actor.id) {
                                    CharacterKind.TREE -> ActorPose.IDLE
                                    CharacterKind.REINDEER -> ActorPose.RUN
                                    else -> ActorPose.WALK
                                },
                                speech = null
                            )
                        }
                    )
                }
            }
        }

        val updatedActors = world.actors.map { actor ->
            if (actor.isDragging || !actor.visible) return@map actor

            if (actor.id == CharacterKind.SANTA) {
                if (nextSantaLeft) return@map actor
                if (nextSantaWalkingOut) {
                    return@map actor.copy(
                        xDp = actor.xDp - 190f * deltaSec,
                        facingRight = false,
                        pose = ActorPose.WALK,
                        speech = "Ладно, ухожу..."
                    )
                }
                return@map actor.copy(
                    pose = if (nextPhase == GrinchPhase.STEALING && nextTimer > 1.2f) ActorPose.JUMP else ActorPose.IDLE,
                    facingRight = nextX > actor.xDp,
                    speech = if (nextPhase == GrinchPhase.STEALING && nextTimer > 1.2f) "Ой, украли всё!" else null
                )
            }

            if (actor.id == CharacterKind.TREE) {
                return@map actor.copy(
                    pose = if (nextPhase == GrinchPhase.RETURNING && !nextStolenTree) ActorPose.DANCE else ActorPose.IDLE,
                    speech = if (nextPhase == GrinchPhase.RETURNING && !nextStolenTree) "Ура, я дома!" else null
                )
            }

            // Снеговик и Оленёнок
            when {
                nextPhase == GrinchPhase.RETURNING -> actor.copy(
                    pose = ActorPose.CELEBRATE,
                    facingRight = nextX > actor.xDp,
                    speech = "Мы друзья, Гринч!"
                )
                g.calledFriends -> actor.copy(
                    pose = ActorPose.WAVE,
                    facingRight = nextX > actor.xDp,
                    speech = if (actor.id == CharacterKind.SNOWMAN) "Гринч, иди к нам!" else "Давай дружить!"
                )
                nextPhase == GrinchPhase.STEALING && nextTimer > 1.2f -> actor.copy(
                    pose = ActorPose.JUMP,
                    facingRight = nextX > actor.xDp,
                    speech = "Ой-ой!"
                )
                else -> actor.copy(
                    pose = ActorPose.IDLE,
                    facingRight = nextX > actor.xDp,
                    speech = null
                )
            }
        }

        return world.copy(
            actors = updatedActors,
            showGarland = nextShowGarland,
            giftVisible = nextGiftVisible,
            grinch = g.copy(
                phase = nextPhase,
                xDp = nextX,
                facingRight = nextFacing,
                timerSec = nextTimer,
                speech = nextSpeech,
                santaWalkingOut = nextSantaWalkingOut,
                santaLeftScreen = nextSantaLeft,
                stolenGarland = nextStolenGarland,
                stolenTree = nextStolenTree,
                stolenGift = nextStolenGift
            )
        )
    }

    fun callGrinchFriends(world: WorldState): WorldState {
        val g = world.grinch ?: return world
        val updated = g.copy(
            calledFriends = true,
            phase = GrinchPhase.RETURNING,
            timerSec = 0f,
            santaWalkingOut = false,
            speech = "Давайте дружить! Возвращаю всё!"
        )
        return world.copy(grinch = updated)
    }

    fun sendSantaAwayForGrinch(world: WorldState): WorldState {
        val g = world.grinch ?: return world
        if (g.phase != GrinchPhase.WAITING || g.santaLeftScreen) return world
        return world.copy(
            grinch = g.copy(santaWalkingOut = true)
        )
    }

    private fun stepKrampusAbyss(world: WorldState, deltaSec: Float): WorldState {
        if (world.krampusWinner != null) {
            val nextWinTimer = (world.krampusWinnerTimerSec - deltaSec).coerceAtLeast(0f)
            if (nextWinTimer <= 0f) {
                return stopScene(world)
            }
            return world.copy(
                krampusWinnerTimerSec = nextWinTimer,
                actors = world.actors.map { actor ->
                    if (actor.id == world.krampusWinner) {
                        actor.copy(
                            pose = ActorPose.CELEBRATE,
                            speech = "Я уцелел! Ура!"
                        )
                    } else actor
                }
            )
        }

        val existingEvent = world.krampusEvent
        var nextEvent = existingEvent
        var updatedActors = world.actors
        var nextCooldown = (world.sceneCooldownSec - deltaSec).coerceAtLeast(0f)

        if (existingEvent != null) {
            val nextElapsed = existingEvent.elapsedSec + deltaSec
            if (nextElapsed >= existingEvent.durationSec) {
                val victims = existingEvent.victimIds.toSet()
                updatedActors = updatedActors.map { actor ->
                    if (actor.id in victims) {
                        actor.copy(
                            eliminatedByKrampus = true,
                            isDragging = false,
                            speech = null
                        )
                    } else actor
                }
                nextEvent = null
                nextCooldown = 0.8f

                val survivors = updatedActors.filter { it.visible && !it.eliminatedByKrampus }
                if (survivors.size <= 1) {
                    val winner = survivors.firstOrNull()?.id
                    if (winner == null) {
                        return stopScene(world)
                    }
                    return world.copy(
                        actors = updatedActors.map { actor ->
                            if (actor.id == winner) {
                                actor.copy(pose = ActorPose.CELEBRATE, speech = "Я уцелел! Ура!")
                            } else actor
                        },
                        krampusEvent = null,
                        krampusWinner = winner,
                        krampusWinnerTimerSec = 2.8f,
                        sceneCooldownSec = 0f
                    )
                }
            } else {
                val pullProgress = ((nextElapsed - 0.6f) / (existingEvent.durationSec - 0.8f)).coerceIn(0f, 1f)
                val targetX = existingEvent.riftXDp
                val targetBottomY = 40f
                val victimSet = existingEvent.victimIds.toSet()
                updatedActors = updatedActors.map { actor ->
                    if (actor.id !in victimSet) return@map actor
                    val sx = existingEvent.startXs[actor.id] ?: actor.xDp
                    val sy = existingEvent.startYOffsets[actor.id] ?: actor.yOffsetDp
                    actor.copy(
                        xDp = sx + (targetX - sx) * pullProgress * 0.45f,
                        yOffsetDp = sy + (targetBottomY - sy) * pullProgress,
                        pose = ActorPose.JUMP,
                        speech = if (nextElapsed < 1.3f) "Ой, Крампус!" else null
                    )
                }
                nextEvent = existingEvent.copy(elapsedSec = nextElapsed)
            }
        }

        val maxX = (world.screenWidthDp - 140f).coerceAtLeast(160f)
        val minY = -(world.screenHeightDp - 220f).coerceAtLeast(180f)
        val activeVictims = nextEvent?.victimIds?.toSet() ?: emptySet()

        updatedActors = updatedActors.map { actor ->
            if (!actor.visible || actor.eliminatedByKrampus || actor.isDragging || actor.id in activeVictims) {
                return@map actor
            }
            var vx = if (abs(actor.vxDpPerSec) < 20f) 140f else actor.vxDpPerSec
            var vy = if (abs(actor.vyDpPerSec) < 20f) -95f else actor.vyDpPerSec

            var nextX = actor.xDp + vx * deltaSec
            var nextY = actor.yOffsetDp + vy * deltaSec

            if (nextX < 24f) {
                nextX = 24f
                vx = abs(vx)
            } else if (nextX > maxX) {
                nextX = maxX
                vx = -abs(vx)
            }

            if (nextY < minY) {
                nextY = minY
                vy = abs(vy)
            } else if (nextY > 0f) {
                nextY = 0f
                vy = -abs(vy)
            }

            actor.copy(
                xDp = nextX,
                yOffsetDp = nextY,
                dodgeYDp = 0f,
                vxDpPerSec = vx,
                vyDpPerSec = vy,
                facingRight = vx >= 0f,
                pose = ActorPose.RUN,
                speech = null
            )
        }

        if (nextEvent == null && nextCooldown <= 0f) {
            val runners = updatedActors.filter {
                it.visible && !it.eliminatedByKrampus && !it.isDragging
            }
            var collidedPair: Pair<ActorState, ActorState>? = null
            for (i in runners.indices) {
                for (j in i + 1 until runners.size) {
                    val a = runners[i]
                    val b = runners[j]
                    if (abs(a.xDp - b.xDp) < 88f && abs(a.yOffsetDp - b.yOffsetDp) < 88f) {
                        collidedPair = a to b
                        break
                    }
                }
                if (collidedPair != null) break
            }

            if (collidedPair != null) {
                val (a, b) = collidedPair
                val victims = if (runners.size >= 3) listOf(a, b) else listOf(b)
                val victimIds = victims.map { it.id }
                val victimSet = victimIds.toSet()
                val riftX = (a.xDp + b.xDp) / 2f
                val riftTopY = ((a.yOffsetDp + b.yOffsetDp) / 2f).coerceAtMost(-40f)

                nextEvent = KrampusEvent(
                    riftXDp = riftX,
                    riftTopYOffsetDp = riftTopY,
                    victimIds = victimIds,
                    startXs = victims.associate { it.id to it.xDp },
                    startYOffsets = victims.associate { it.id to it.yOffsetDp }
                )

                updatedActors = updatedActors.map { actor ->
                    when {
                        actor.id in victimSet -> actor.copy(
                            pose = ActorPose.JUMP,
                            speech = "Спасите!"
                        )
                        runners.size == 2 && actor.id == a.id -> actor.copy(
                            vxDpPerSec = -actor.vxDpPerSec,
                            speech = "Фух, успел!"
                        )
                        else -> actor
                    }
                }
            }
        }

        return world.copy(
            actors = updatedActors,
            krampusEvent = nextEvent,
            sceneCooldownSec = nextCooldown
        )
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        val diff = target - current
        return if (abs(diff) <= maxDelta) target else current + if (diff > 0f) maxDelta else -maxDelta
    }

    fun dragBy(world: WorldState, kind: CharacterKind, deltaX: Float, deltaY: Float): WorldState {
        val minX = if (world.activeScene == ActiveScene.GRINCH_THEFT && kind == CharacterKind.SANTA) -140f else 16f
        val maxX = if (world.activeScene == ActiveScene.GRINCH_THEFT && kind == CharacterKind.SANTA) {
            world.screenWidthDp
        } else {
            (world.screenWidthDp - 120f).coerceAtLeast(100f)
        }
        val minY = -(world.screenHeightDp - 140f).coerceAtLeast(140f)
        return world.copy(
            actors = world.actors.map { actor ->
                if (actor.id != kind) return@map actor
                val newX = (actor.xDp + deltaX).coerceIn(minX, maxX)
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
        val g = world.grinch
        var nextGrinch = g
        if (world.activeScene == ActiveScene.GRINCH_THEFT && g != null && kind == CharacterKind.SANTA) {
            val santa = world.actors.firstOrNull { it.id == CharacterKind.SANTA }
            if (santa != null && (santa.xDp <= 40f || santa.xDp >= world.screenWidthDp - 150f)) {
                nextGrinch = g.copy(santaLeftScreen = true, santaWalkingOut = false)
            }
        }
        return world.copy(
            grinch = nextGrinch,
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
        val defaultX = ((tree?.xDp ?: (world.screenWidthDp * 0.55f)) - 76f)
            .coerceIn(24f, (world.screenWidthDp - 100f).coerceAtLeast(100f))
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
            ActiveScene.GRINCH_THEFT -> {
                val tree = world.actors.firstOrNull { it.id == CharacterKind.TREE }
                val giftX = ((tree?.xDp ?: (world.screenWidthDp * 0.62f)) - 76f)
                    .coerceIn(24f, (world.screenWidthDp - 100f).coerceAtLeast(100f))
                world.copy(
                    isPaused = false,
                    isSleeping = false,
                    activeScene = ActiveScene.GRINCH_THEFT,
                    sceneTimerSec = 0f,
                    krampusEvent = null,
                    krampusWinner = null,
                    showGarland = true,
                    giftVisible = true,
                    giftXDp = giftX,
                    giftYDp = 0f,
                    grinch = GrinchState(
                        phase = GrinchPhase.STEALING,
                        xDp = (world.screenWidthDp - 150f).coerceAtLeast(500f),
                        facingRight = false
                    ),
                    actors = world.actors.map { actor ->
                        actor.copy(
                            visible = true,
                            eliminatedByKrampus = false,
                            yOffsetDp = 0f,
                            dodgeYDp = 0f,
                            xDp = if (actor.id == CharacterKind.SANTA && actor.xDp < 60f) world.screenWidthDp * 0.14f else actor.xDp,
                            pose = ActorPose.IDLE,
                            speech = null
                        )
                    }
                )
            }
            ActiveScene.KRAMPUS_ABYSS -> {
                val ensureAllVisible = world.actors.count { it.visible } < 2
                val baseVelocities = mapOf(
                    CharacterKind.SANTA to (145f to -110f),
                    CharacterKind.SNOWMAN to (-130f to -135f),
                    CharacterKind.TREE to (120f to 115f),
                    CharacterKind.REINDEER to (-175f to 95f)
                )
                val startHeights = mapOf(
                    CharacterKind.SANTA to -80f,
                    CharacterKind.SNOWMAN to -280f,
                    CharacterKind.TREE to -420f,
                    CharacterKind.REINDEER to -180f
                )
                val minY = -(world.screenHeightDp - 240f).coerceAtLeast(160f)
                world.copy(
                    isPaused = false,
                    isSleeping = false,
                    activeScene = ActiveScene.KRAMPUS_ABYSS,
                    sceneTimerSec = 0f,
                    sceneCooldownSec = 0.6f,
                    krampusEvent = null,
                    krampusWinner = null,
                    krampusWinnerTimerSec = 0f,
                    grinch = null,
                    actors = world.actors.map { actor ->
                        val (vx, vy) = baseVelocities[actor.id] ?: (130f to -100f)
                        val startY = (startHeights[actor.id] ?: -120f).coerceIn(minY, -20f)
                        actor.copy(
                            visible = if (ensureAllVisible) true else actor.visible,
                            eliminatedByKrampus = false,
                            yOffsetDp = startY,
                            dodgeYDp = 0f,
                            vxDpPerSec = vx,
                            vyDpPerSec = vy,
                            pose = ActorPose.RUN,
                            speech = "Крампус рядом!"
                        )
                    }
                )
            }
            ActiveScene.GIFT_DROP -> {
                val santa = world.actors.firstOrNull { it.id == CharacterKind.SANTA }
                world.copy(
                    isPaused = false,
                    isSleeping = false,
                    activeScene = ActiveScene.GIFT_DROP,
                    sceneTimerSec = 3.2f,
                    krampusEvent = null,
                    krampusWinner = null,
                    grinch = null,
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
                    sceneTimerSec = 3.2f,
                    krampusEvent = null,
                    krampusWinner = null,
                    grinch = null
                )
            }
            ActiveScene.NONE -> stopScene(world)
        }
    }

    fun stopScene(world: WorldState): WorldState {
        val hadStolenGarland = world.grinch?.stolenGarland == true
        val hadStolenGift = world.grinch?.stolenGift == true
        return world.copy(
            activeScene = ActiveScene.NONE,
            sceneTimerSec = 0f,
            sceneCooldownSec = 12f,
            krampusEvent = null,
            krampusWinner = null,
            krampusWinnerTimerSec = 0f,
            grinch = null,
            showGarland = if (hadStolenGarland) true else world.showGarland,
            giftVisible = if (hadStolenGift) true else world.giftVisible,
            actors = world.actors.map { actor ->
                actor.copy(
                    eliminatedByKrampus = false,
                    xDp = if (actor.id == CharacterKind.SANTA && actor.xDp < 24f) world.screenWidthDp * 0.14f else actor.xDp,
                    yOffsetDp = 0f,
                    dodgeYDp = 0f,
                    pose = when {
                        world.isSleeping -> ActorPose.SLEEP
                        actor.id == CharacterKind.TREE -> ActorPose.IDLE
                        actor.id == CharacterKind.REINDEER -> ActorPose.RUN
                        else -> ActorPose.WALK
                    },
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
            krampusEvent = if (nextSleeping) null else world.krampusEvent,
            krampusWinner = if (nextSleeping) null else world.krampusWinner,
            grinch = if (nextSleeping) null else world.grinch,
            actors = world.actors.map { actor ->
                actor.copy(
                    eliminatedByKrampus = if (nextSleeping) false else actor.eliminatedByKrampus,
                    yOffsetDp = if (nextSleeping) 0f else actor.yOffsetDp,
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

    fun toggleCountdown(world: WorldState): WorldState = world.copy(showCountdown = !world.showCountdown)
}
