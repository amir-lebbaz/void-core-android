package com.unexus.voidcore.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class VectorIconKind {
    SHARDS,
    SCRAP,
    GOLD,
    NEMESIS_CROWN,
    SETTINGS,
    AUDIO_ON,
    AUDIO_OFF,
    MUSIC_ON,
    MUSIC_OFF,
    LOCK,
    CHECK,
    SUPPORT_PHANTOM,
    SUPPORT_HIJACK,
    SUPPORT_SUMMON,
    WEAPON_PLASMA,
    WEAPON_ARC,
    WEAPON_SWARM,
    TURRET,
    BOSS_RUSH,
    COOP_WIFI,
    FUSION_HYBRID,
    BRANCH_MORPH,
    PROTOCOL_NODE,
    WEAPON_KINETIC,
    WEAPON_VOID,
    CHEST_FUSION,
    CHEST_ARSENAL,
    CHEST_PROTOCOL,
    CHEST_JACKPOT,
    CHEST_OVERDRIVE
}

/**
 * Zero-Allocation Procedural Vector Icon Renderer (replaces 100% of emojis across UI/HUD/Archive).
 */
object VectorIconRenderer {

    fun drawIcon(
        canvas: Canvas,
        kind: VectorIconKind,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int,
        fillPaint: Paint,
        strokePaint: Paint,
        tempPath: Path
    ) {
        val r = size * 0.44f
        when (kind) {
            VectorIconKind.SHARDS -> {
                // Faceted Void Shard crystal
                tempPath.reset()
                tempPath.moveTo(cx, cy - r); tempPath.lineTo(cx + r * 0.72f, cy)
                tempPath.lineTo(cx, cy + r); tempPath.lineTo(cx - r * 0.72f, cy); tempPath.close()
                fillPaint.color = color; canvas.drawPath(tempPath, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt(); canvas.drawCircle(cx, cy - r * 0.15f, r * 0.22f, fillPaint)
            }
            VectorIconKind.SCRAP, VectorIconKind.GOLD -> {
                // Octagonal cyber coin / scrap core
                fillPaint.color = color; canvas.drawCircle(cx, cy, r * 0.86f, fillPaint)
                strokePaint.color = 0xFFF4FAFF.toInt(); strokePaint.strokeWidth = 1.8f
                canvas.drawCircle(cx, cy, r * 0.50f, strokePaint)
            }
            VectorIconKind.NEMESIS_CROWN -> {
                tempPath.reset()
                tempPath.moveTo(cx - r, cy + r * 0.55f); tempPath.lineTo(cx - r, cy - r * 0.5f)
                tempPath.lineTo(cx - r * 0.35f, cy); tempPath.lineTo(cx, cy - r * 0.85f)
                tempPath.lineTo(cx + r * 0.35f, cy); tempPath.lineTo(cx + r, cy - r * 0.5f)
                tempPath.lineTo(cx + r, cy + r * 0.55f); tempPath.close()
                fillPaint.color = 0xFFFF2A4B.toInt(); canvas.drawPath(tempPath, fillPaint)
                strokePaint.color = 0xFFFACC15.toInt(); strokePaint.strokeWidth = 1.8f; canvas.drawPath(tempPath, strokePaint)
            }
            VectorIconKind.SETTINGS -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(cx, cy, r * 0.55f, strokePaint)
                for (k in 0 until 6) {
                    val a = k * (PI.toFloat() / 3f)
                    canvas.drawLine(cx + cos(a) * r * 0.55f, cy + sin(a) * r * 0.55f, cx + cos(a) * r * 0.92f, cy + sin(a) * r * 0.92f, strokePaint)
                }
            }
            VectorIconKind.AUDIO_ON, VectorIconKind.AUDIO_OFF -> {
                fillPaint.color = color
                tempPath.reset()
                tempPath.moveTo(cx - r * 0.65f, cy - r * 0.3f); tempPath.lineTo(cx - r * 0.2f, cy - r * 0.3f)
                tempPath.lineTo(cx + r * 0.3f, cy - r * 0.7f); tempPath.lineTo(cx + r * 0.3f, cy + r * 0.7f)
                tempPath.lineTo(cx - r * 0.2f, cy + r * 0.3f); tempPath.lineTo(cx - r * 0.65f, cy + r * 0.3f); tempPath.close()
                canvas.drawPath(tempPath, fillPaint)
                strokePaint.color = if (kind == VectorIconKind.AUDIO_ON) color else 0xFFFF2A4B.toInt()
                strokePaint.strokeWidth = 2f
                if (kind == VectorIconKind.AUDIO_ON) {
                    canvas.drawLine(cx + r * 0.55f, cy - r * 0.35f, cx + r * 0.75f, cy, strokePaint)
                    canvas.drawLine(cx + r * 0.75f, cy, cx + r * 0.55f, cy + r * 0.35f, strokePaint)
                } else {
                    canvas.drawLine(cx + r * 0.45f, cy - r * 0.45f, cx + r * 0.9f, cy + r * 0.45f, strokePaint)
                    canvas.drawLine(cx + r * 0.9f, cy - r * 0.45f, cx + r * 0.45f, cy + r * 0.45f, strokePaint)
                }
            }
            VectorIconKind.MUSIC_ON, VectorIconKind.MUSIC_OFF -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawLine(cx - r * 0.2f, cy + r * 0.4f, cx - r * 0.2f, cy - r * 0.65f, strokePaint)
                canvas.drawLine(cx - r * 0.2f, cy - r * 0.65f, cx + r * 0.55f, cy - r * 0.45f, strokePaint)
                fillPaint.color = color; canvas.drawCircle(cx - r * 0.38f, cy + r * 0.45f, r * 0.26f, fillPaint)
                if (kind == VectorIconKind.MUSIC_OFF) {
                    strokePaint.color = 0xFFFF2A4B.toInt()
                    canvas.drawLine(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f, strokePaint)
                }
            }
            VectorIconKind.LOCK -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(cx, cy - r * 0.32f, r * 0.36f, strokePaint)
                fillPaint.color = color
                canvas.drawRect(cx - r * 0.55f, cy - r * 0.1f, cx + r * 0.55f, cy + r * 0.7f, fillPaint)
            }
            VectorIconKind.CHECK -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.8f
                canvas.drawLine(cx - r * 0.6f, cy, cx - r * 0.12f, cy + r * 0.5f, strokePaint)
                canvas.drawLine(cx - r * 0.12f, cy + r * 0.5f, cx + r * 0.7f, cy - r * 0.5f, strokePaint)
            }
            VectorIconKind.SUPPORT_PHANTOM -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(cx, cy, r * 0.7f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt(); canvas.drawCircle(cx, cy, r * 0.28f, fillPaint)
            }
            VectorIconKind.SUPPORT_HIJACK -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawLine(cx - r * 0.7f, cy, cx, cy - r * 0.7f, strokePaint)
                canvas.drawLine(cx, cy - r * 0.7f, cx + r * 0.7f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.7f, cy, cx, cy + r * 0.7f, strokePaint)
                canvas.drawLine(cx, cy + r * 0.7f, cx - r * 0.7f, cy, strokePaint)
            }
            VectorIconKind.SUPPORT_SUMMON -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.6f
                canvas.drawLine(cx, cy - r * 0.85f, cx, cy + r * 0.85f, strokePaint)
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.35f, cx, cy + r * 0.85f, strokePaint)
                canvas.drawLine(cx + r * 0.6f, cy + r * 0.35f, cx, cy + r * 0.85f, strokePaint)
            }
            VectorIconKind.WEAPON_PLASMA -> {
                fillPaint.color = color
                tempPath.reset()
                tempPath.moveTo(cx - r * 0.7f, cy + r * 0.6f); tempPath.lineTo(cx, cy - r * 0.85f)
                tempPath.lineTo(cx + r * 0.7f, cy + r * 0.6f); tempPath.close()
                canvas.drawPath(tempPath, fillPaint)
            }
            VectorIconKind.WEAPON_ARC -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.6f
                canvas.drawLine(cx + r * 0.2f, cy - r * 0.85f, cx - r * 0.3f, cy, strokePaint)
                canvas.drawLine(cx - r * 0.3f, cy, cx + r * 0.35f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.35f, cy, cx - r * 0.2f, cy + r * 0.85f, strokePaint)
            }
            VectorIconKind.WEAPON_SWARM -> {
                fillPaint.color = color
                canvas.drawCircle(cx - r * 0.4f, cy - r * 0.3f, r * 0.24f, fillPaint)
                canvas.drawCircle(cx + r * 0.4f, cy - r * 0.1f, r * 0.24f, fillPaint)
                canvas.drawCircle(cx, cy + r * 0.45f, r * 0.24f, fillPaint)
            }
            VectorIconKind.TURRET -> {
                fillPaint.color = color; canvas.drawCircle(cx - r * 0.15f, cy, r * 0.48f, fillPaint)
                strokePaint.color = 0xFFF4FAFF.toInt(); strokePaint.strokeWidth = 3.2f
                canvas.drawLine(cx - r * 0.1f, cy, cx + r * 0.85f, cy, strokePaint)
            }
            VectorIconKind.BOSS_RUSH -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.4f
                canvas.drawCircle(cx, cy, r * 0.75f, strokePaint)
                canvas.drawLine(cx - r * 0.9f, cy, cx + r * 0.9f, cy, strokePaint)
                canvas.drawLine(cx, cy - r * 0.9f, cx, cy + r * 0.9f, strokePaint)
            }
            VectorIconKind.COOP_WIFI -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(cx - r * 0.25f, cy, r * 0.45f, strokePaint)
                canvas.drawCircle(cx + r * 0.25f, cy, r * 0.45f, strokePaint)
            }
            VectorIconKind.FUSION_HYBRID -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.4f
                canvas.drawCircle(cx - r * 0.28f, cy, r * 0.46f, strokePaint)
                canvas.drawCircle(cx + r * 0.28f, cy, r * 0.46f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.22f, fillPaint)
            }
            VectorIconKind.BRANCH_MORPH -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.5f
                canvas.drawLine(cx, cy + r * 0.8f, cx, cy, strokePaint)
                canvas.drawLine(cx, cy, cx - r * 0.65f, cy - r * 0.7f, strokePaint)
                canvas.drawLine(cx, cy, cx + r * 0.65f, cy - r * 0.7f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx - r * 0.65f, cy - r * 0.7f, r * 0.18f, fillPaint)
                canvas.drawCircle(cx + r * 0.65f, cy - r * 0.7f, r * 0.18f, fillPaint)
            }
            VectorIconKind.PROTOCOL_NODE -> {
                tempPath.reset()
                for (i in 0 until 6) {
                    val a = (PI.toFloat() / 3f) * i
                    val px = cx + cos(a) * r * 0.82f
                    val py = cy + sin(a) * r * 0.82f
                    if (i == 0) tempPath.moveTo(px, py) else tempPath.lineTo(px, py)
                }
                tempPath.close()
                strokePaint.color = color; strokePaint.strokeWidth = 2.4f
                canvas.drawPath(tempPath, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.26f, fillPaint)
            }
            VectorIconKind.WEAPON_KINETIC -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.6f
                canvas.drawLine(cx - r * 0.8f, cy, cx + r * 0.85f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.2f, cy - r * 0.55f, cx + r * 0.85f, cy, strokePaint)
                canvas.drawLine(cx + r * 0.2f, cy + r * 0.55f, cx + r * 0.85f, cy, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx - r * 0.45f, cy, r * 0.22f, fillPaint)
            }
            VectorIconKind.WEAPON_VOID -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(cx, cy, r * 0.78f, strokePaint)
                fillPaint.color = 0xFF0B0F1A.toInt()
                canvas.drawCircle(cx, cy, r * 0.45f, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.18f, fillPaint)
            }
            VectorIconKind.CHEST_FUSION -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(cx - r * 0.30f, cy, r * 0.46f, strokePaint)
                canvas.drawCircle(cx + r * 0.30f, cy, r * 0.46f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.24f, fillPaint)
            }
            VectorIconKind.CHEST_ARSENAL -> {
                tempPath.reset()
                tempPath.moveTo(cx, cy - r * 0.85f)
                tempPath.lineTo(cx + r * 0.65f, cy + r * 0.65f)
                tempPath.lineTo(cx - r * 0.65f, cy + r * 0.65f)
                tempPath.close()
                strokePaint.color = color; strokePaint.strokeWidth = 2.5f
                canvas.drawPath(tempPath, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy + r * 0.15f, r * 0.20f, fillPaint)
            }
            VectorIconKind.CHEST_PROTOCOL -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.4f
                canvas.drawRect(cx - r * 0.65f, cy - r * 0.65f, cx + r * 0.65f, cy + r * 0.65f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.28f, fillPaint)
            }
            VectorIconKind.CHEST_JACKPOT -> {
                fillPaint.color = color
                canvas.drawCircle(cx - r * 0.35f, cy + r * 0.2f, r * 0.28f, fillPaint)
                canvas.drawCircle(cx + r * 0.35f, cy + r * 0.2f, r * 0.28f, fillPaint)
                canvas.drawCircle(cx, cy - r * 0.32f, r * 0.32f, fillPaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy - r * 0.32f, r * 0.14f, fillPaint)
            }
            VectorIconKind.CHEST_OVERDRIVE -> {
                strokePaint.color = color; strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(cx, cy, r * 0.82f, strokePaint)
                canvas.drawCircle(cx, cy, r * 0.45f, strokePaint)
                fillPaint.color = 0xFFF4FAFF.toInt()
                canvas.drawCircle(cx, cy, r * 0.20f, fillPaint)
            }
        }
    }
}
