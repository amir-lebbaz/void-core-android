package com.unexus.voidcore.game

import kotlin.math.max
import kotlin.math.min

/**
 * Decoupled Screen-Relative Phone-First UI Sizing Engine (Zero-GC).
 * Computes ergonomic touch targets, joystick dimensions, draft cards, and typography floors
 * purely from physical screen metrics and user HUD Scale (100% / 115% / 130%) — never shrunk
 * by camera viewportScale.
 */
class UiMetrics {

    var combatBtnSize = 136f
        private set
    var combatBtnGap = 24f
        private set
    var combatHitSlop = 20f
        private set
    var joystickOuterRadius = 115f
        private set
    var joystickKnobRadius = 46f
        private set
    var hudBtnHeight = 100f
        private set
    var bastionWheelNodeRadius = 56f
        private set
    var draftCardWidth = 648f
        private set
    var iconBadgeSize = 88f
        private set
    var minTextPx = 26f
        private set
    var primaryBtnTextPx = 30f
        private set
    var titleTextPx = 36f
        private set

    fun update(screenW: Float, screenH: Float, density: Float, scaledDensity: Float, hudScale: Float) {
        val d = density.coerceAtLeast(1f)
        val sd = scaledDensity.coerceAtLeast(1f)
        val hs = hudScale.coerceIn(1.0f, 1.35f)
        val shortEdge = min(screenW, screenH).coerceAtLeast(320f * d)

        // Combat Action Buttons (Dash, Core Skill, Tactical Support): 64dp-74dp base, >=18% width
        val baseCombat = max(64f * d, min(74f * d, shortEdge * 0.185f))
        combatBtnSize = baseCombat * hs
        combatBtnGap = max(12f * d, shortEdge * 0.03f)
        combatHitSlop = 10f * d

        // Floating Left Joystick: 115dp outer diameter (57.5dp radius)
        joystickOuterRadius = 57.5f * d * hs
        joystickKnobRadius = 23f * d * hs

        // Top HUD & VOID BASTION buttons: >= 50dp-56dp height
        hudBtnHeight = max(50f * d, 52f * d * hs)

        // VOID BASTION Radial Build/Upgrade Wheel: >= 56dp node diameter (28dp radius)
        bastionWheelNodeRadius = max(28f * d, 30f * d * hs)

        // Draft Cards: 90% of portrait screen width + >= 44dp vector icon badge
        draftCardWidth = (screenW * 0.90f).coerceAtLeast(280f * d)
        iconBadgeSize = max(44f * d, 46f * d * hs)

        // Strict Typography Floor: >= 13sp everywhere
        minTextPx = 13f * sd
        primaryBtnTextPx = max(15f * sd, 15f * sd * hs)
        titleTextPx = max(17f * sd, 18f * sd * hs)
    }

    companion object {
        fun compute(screenW: Float, screenH: Float, density: Float, scaledDensity: Float, hudScale: Float): UiMetrics {
            return UiMetrics().apply { update(screenW, screenH, density, scaledDensity, hudScale) }
        }
    }
}
