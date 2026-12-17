package com.nadinee.christmasmagic.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChristmasWorldEngineTest {

    @Test
    fun initialWorldHasFourCharactersWithExpectedScale() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        assertEquals(4, world.actors.size)
        assertEquals(listOf(100, 90, 80, 75), world.actors.map { it.scalePercent })
    }

    @Test
    fun santaAndSnowmanTriggerMeetingWhenClose() {
        val base = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val closeWorld = base.copy(
            autoScenesEnabled = true,
            actors = base.actors.map { actor ->
                when (actor.id) {
                    CharacterKind.SANTA -> actor.copy(xDp = 400f)
                    CharacterKind.SNOWMAN -> actor.copy(xDp = 500f)
                    else -> actor
                }
            }
        )

        val stepped = ChristmasWorldEngine.step(closeWorld, deltaSec = 0.1f, randomValue = 0.5f)
        assertEquals(ActiveScene.SANTA_SNOWMAN_MEETING, stepped.activeScene)
    }

    @Test
    fun giftDropSetsGiftVisible() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val gifted = ChristmasWorldEngine.triggerScene(world, ActiveScene.GIFT_DROP)
        assertTrue(gifted.giftVisible)
    }

    @Test
    fun draggingMovesCharacterHorizontally() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val startX = world.actors.first { it.id == CharacterKind.SANTA }.xDp
        val dragged = ChristmasWorldEngine.dragBy(world, CharacterKind.SANTA, deltaX = 80f, deltaY = 0f)
        val endX = dragged.actors.first { it.id == CharacterKind.SANTA }.xDp
        assertEquals(startX + 80f, endX)
    }

    @Test
    fun sleepToggleSetsSleepPose() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val sleeping = ChristmasWorldEngine.toggleSleep(world)
        assertTrue(sleeping.isSleeping)
        assertTrue(sleeping.actors.all { it.pose == ActorPose.SLEEP })
    }

    @Test
    fun visibilityAndScaleCanBeUpdated() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val hidden = ChristmasWorldEngine.toggleActorVisibility(world, CharacterKind.REINDEER)
        assertFalse(hidden.actors.first { it.id == CharacterKind.REINDEER }.visible)

        val scaled = ChristmasWorldEngine.setScaleMultiplier(hidden, 0.8f)
        assertEquals(0.8f, scaled.scaleMultiplier)
    }

    @Test
    fun tappedCharacterKeepsWaveReactionForTwoSeconds() {
        val world = ChristmasWorldEngine.createInitialWorld(screenWidthDp = 1920f)
        val tapped = ChristmasWorldEngine.onCharacterTapped(world, CharacterKind.SANTA)
        val afterHalfSec = ChristmasWorldEngine.step(tapped, deltaSec = 0.5f)
        val santa = afterHalfSec.actors.first { it.id == CharacterKind.SANTA }
        assertEquals(ActorPose.WAVE, santa.pose)
        assertEquals("Хо-хо-хо!", santa.speech)
    }
}
