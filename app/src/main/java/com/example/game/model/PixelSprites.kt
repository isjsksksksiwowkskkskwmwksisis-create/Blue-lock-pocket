package com.example.game.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.ui.theme.PixelOutline
import com.example.ui.theme.PixelWhite

/**
 * 16x20 high-detail 16-bit pixel-art soccer character matrices + per-striker hairstyle overlays.
 * Body Legend:
 *  '.' = transparent
 *  'O' = dark pixel outline
 *  'S' = skin primary
 *  's' = skin shadow
 *  'W' = eye sclera (white)
 *  'E' = eye iris (aura / dark contrast)
 *  'J' = jersey primary
 *  'j' = jersey shade
 *  'A' = jersey accent / stripe / trim
 *  'P' = shorts
 *  'K' = socks
 *  'C' = boots / cleats
 *  'G' = goalkeeper gloves
 *
 * Hair Overlay Legend (16x8):
 *  'H' = hair primary
 *  'h' = hair highlight / second tone
 *  'O' = outline
 *  'B' = headband / trim
 */
object PixelSprites {

    // Idle / Standing frame (16x20)
    private val IDLE = arrayOf(
        "................",
        "................",
        "....OOOOOOOO....",
        "...OSSSSSSSSO...",
        "...OSSSWESWEO...",
        "...OSSSSSSSSO...",
        "....OssssssO....",
        "...OOJJAAJJOO...",
        "..OJJJJAAJJJJO..",
        "..OjJJJAAJJjJO..",
        ".OSjJJJAAJJjJSO.",
        ".OS.OJJJJJJO.SO.",
        "....OPPPPPPO....",
        "....OPPPPPPO....",
        "....OPP..PPO....",
        "....OSS..SSO....",
        "....OKK..KKO....",
        "....OAA..AAO....",
        "...OCCC..CCCO...",
        "...OOOO..OOOO..."
    )

    // Run Frame A: forward stride, arms swinging (16x20)
    private val RUN_A = arrayOf(
        "................",
        "................",
        "....OOOOOOOO....",
        "...OSSSSSSSSO...",
        "...OSSSWESWEO...",
        "...OSSSSSSSSO...",
        "....OssssssO....",
        "...OOJJAAJJOO...",
        "..OJJJJAAJJJJO..",
        ".OSjJJJAAJJjJO..",
        ".OO.OJJAAJJJSO..",
        "....OPPPPPPO.O..",
        "....OPPPPPPO....",
        "...OPPP..PPPO...",
        "...OSS....SSO...",
        "..OKKO....OKKO..",
        "..OAAO....OAAO..",
        "..OCCCO..OCCCO..",
        "..OOOOO..OOOOO..",
        "................"
    )

    // Run Frame B: 1px bob + opposite stride (16x20)
    private val RUN_B = arrayOf(
        "................",
        "................",
        "................",
        "....OOOOOOOO....",
        "...OSSSSSSSSO...",
        "...OSSSWESWEO...",
        "...OSSSSSSSSO...",
        "....OssssssO....",
        "...OOJJAAJJOO...",
        "..OJJJJAAJJJJO..",
        "..OjJJJAAJJjJSO.",
        "..O.OJJJJJJO.OO.",
        "....OPPPPPPO....",
        "....OPPPPPPO....",
        ".....OPPOOPO....",
        ".....OSSOSSO....",
        "....OKKO.OKKO...",
        "...OCCC...CCCO..",
        "...OOOO...OOOO..",
        "................"
    )

    // Kick windup / follow-through (16x20)
    private val KICK = arrayOf(
        "................",
        "................",
        "....OOOOOOOO....",
        "...OSSSSSSSSO...",
        "...OSSSWESWEO...",
        "...OSSSSSSSSO...",
        "....OssssssO....",
        "...OOJJAAJJOO...",
        "..OJJJJAAJJJJO..",
        ".OSjJJJAAJJjJSO.",
        ".OO.OJJJJJJO.OO.",
        "....OPPPPPPO....",
        "....OPPPPPPO....",
        "....OPPP..PPPO..",
        "....OSS....SSOO.",
        "....OKK.....OKKO",
        "....OAA.....OCCC",
        "...OCCC.....OOOO",
        "...OOOO.........",
        "................"
    )

    // Goalkeeper ready stance with wide gloves (16x20)
    private val KEEPER = arrayOf(
        "................",
        "................",
        "....OOOOOOOO....",
        "...OSSSSSSSSO...",
        "...OSSSWESWEO...",
        "...OSSSSSSSSO...",
        "....OssssssO....",
        "..GGGJJAAJJGGG..",
        ".GGGJJJAAJJJGGG.",
        "..OOjJJAAJJjJOO.",
        "....OJJJJJJO....",
        "....OPPPPPPO....",
        "....OPPPPPPO....",
        "...OPPP..PPPO...",
        "...OSS....SSO...",
        "...OKK....KKO...",
        "...OAA....AAO...",
        "..OCCC....CCCO..",
        "..OOOO....OOOO..",
        "................"
    )

    // Unique 16x8 hairstyles for each Blue Locker & keeper/rival
    private fun hairOverlay(style: HairStyle): Array<String> = when (style) {
        HairStyle.ISAGI_SPROUT -> arrayOf(
            ".....OO..OO.....",
            "....OHHOOHHO....",
            "...OHhHHHHhHO...",
            "..OHHHHHHHHHHO..",
            "..OHH......HHO..",
            "..OH........HO..",
            "................",
            "................"
        )
        HairStyle.RIN_SIDE_SWEEP -> arrayOf(
            "................",
            "....OOOOOOOO....",
            "...OHhHHHHHhO...",
            "..OHHHHHHhHHHO..",
            "..OHHHh....HHO..",
            "..OH........HO..",
            "................",
            "................"
        )
        HairStyle.BACHIRA_BOB -> arrayOf(
            "................",
            "....OOOOOOOO....",
            "...OHHHHHHHHO...",
            "..OHHHHHHHHHHO..",
            "..OHh......hHO..",
            "..OHh......hHO..",
            "...Oh......hO...",
            "................"
        )
        HairStyle.BAROU_SPIKES -> arrayOf(
            "...OO..OO..OO...",
            "...OhHOhhHOhHO..",
            "..OHHHHHHHHHHO..",
            "..OHhHHHHHHhHO..",
            "..OH........HO..",
            "................",
            "................",
            "................"
        )
        HairStyle.NAGI_MOP -> arrayOf(
            "................",
            "...OOOOOOOOOO...",
            "..OHHHhHHhHHHO..",
            "..OHHhHHHHhHHO..",
            "..OHhh....hhHO..",
            "...O........O...",
            "................",
            "................"
        )
        HairStyle.CHIGIRI_LONG -> arrayOf(
            "................",
            "...OOOOOOOOOO...",
            "..OHhHHHHHHhHO..",
            ".OHH........HO..",
            ".OHh........HO..",
            "OHH.............",
            "OHh.............",
            "OO.............."
        )
        HairStyle.SHIDOU_ANTENNA -> arrayOf(
            "..OO........OO..",
            "..OhO.OOOO.OhO..",
            "..OHHOHHHHHOHO..",
            "..OHHhHHHHhHHO..",
            "...OH......HO...",
            "................",
            "................",
            "................"
        )
        HairStyle.KUNIGAMI_BRAWLER -> arrayOf(
            "....OO.OO.OO....",
            "...OHhOHhOHhO...",
            "..OHHHHHHHHHHO..",
            "..OHHhHHHHhHHO..",
            "..OH........HO..",
            "................",
            "................",
            "................"
        )
        HairStyle.RIVAL_CUT -> arrayOf(
            "................",
            "....OOOOOOOO....",
            "...OHHHHHhHHO...",
            "..OHHHHHHHHhHO..",
            "..OH........HO..",
            "................",
            "................",
            "................"
        )
        HairStyle.KEEPER_BAND -> arrayOf(
            "................",
            "....OOOOOOOO....",
            "...OHhHHHHhHO...",
            "...OBBBBBBBBO...",
            "..OH........HO..",
            "................",
            "................",
            "................"
        )
    }

    // 8x8 Pixel Soccer Ball
    private val BALL = arrayOf(
        "..OOOO..",
        ".OWWWWO.",
        "OWBWWBWO",
        "OWWWWWWO",
        "OBWWBWWB",
        "OWWWWWWO",
        ".OWBBWO.",
        "..OOOO.."
    )

    private fun shadeColor(c: Color, factor: Float): Color = Color(
        red = (c.red * factor).coerceIn(0f, 1f),
        green = (c.green * factor).coerceIn(0f, 1f),
        blue = (c.blue * factor).coerceIn(0f, 1f),
        alpha = c.alpha
    )

    fun drawPlayerSprite(
        scope: DrawScope,
        centerX: Float,
        centerY: Float,
        pixelSize: Float,
        facingRight: Boolean,
        animPhase: Float,
        isMoving: Boolean,
        isKicking: Boolean,
        isKeeper: Boolean,
        hairColor: Color,
        hairShade: Color,
        jerseyPrimary: Color,
        jerseyAccent: Color,
        skinColor: Color = Color(0xFFF6C7A3),
        shortsColor: Color = Color(0xFF0A1429),
        cleatsColor: Color = Color(0xFF00E5FF),
        gloveColor: Color = Color(0xFFFFE600),
        hairStyle: HairStyle = HairStyle.ISAGI_SPROUT,
        alpha: Float = 1f
    ) {
        val isRunB = isMoving && !isKicking && !isKeeper && ((animPhase.toInt() % 2) != 0)
        val grid = when {
            isKicking -> KICK
            isKeeper -> KEEPER
            isMoving -> if (!isRunB) RUN_A else RUN_B
            else -> IDLE
        }

        val skinShadow = shadeColor(skinColor, 0.80f)
        val jerseyShadow = shadeColor(jerseyPrimary, 0.72f)
        val sockColor = shadeColor(jerseyPrimary, 0.86f)
        val eyeColor = if (isKeeper) gloveColor else cleatsColor

        val cols = 16
        val rows = 20
        val startX = centerX - (cols * pixelSize) / 2f
        val startY = centerY - (rows * pixelSize) * 0.80f

        // 1. Draw shaded body & kit
        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val srcCol = if (facingRight) c else (cols - 1 - c)
                val ch = rowStr[srcCol]
                if (ch == '.') continue
                val color = when (ch) {
                    'O' -> PixelOutline
                    'S' -> skinColor
                    's' -> skinShadow
                    'W' -> PixelWhite
                    'E' -> eyeColor
                    'J' -> jerseyPrimary
                    'j' -> jerseyShadow
                    'A' -> jerseyAccent
                    'P' -> shortsColor
                    'K' -> sockColor
                    'C' -> cleatsColor
                    'G' -> gloveColor
                    else -> continue
                }
                scope.drawRect(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(startX + c * pixelSize, startY + r * pixelSize),
                    size = Size(pixelSize + 0.45f, pixelSize + 0.45f)
                )
            }
        }

        // 2. Draw character-specific pixel hairstyle overlay (with 1px bob on RUN_B)
        val hair = hairOverlay(hairStyle)
        val hairYOffset = if (isRunB) 1 else 0
        for (r in hair.indices) {
            val rowStr = hair[r]
            for (c in 0 until cols) {
                val srcCol = if (facingRight) c else (cols - 1 - c)
                val ch = rowStr[srcCol]
                if (ch == '.') continue
                val color = when (ch) {
                    'O' -> PixelOutline
                    'H' -> hairColor
                    'h' -> hairShade
                    'B' -> jerseyAccent
                    else -> continue
                }
                scope.drawRect(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(startX + c * pixelSize, startY + (r + hairYOffset) * pixelSize),
                    size = Size(pixelSize + 0.45f, pixelSize + 0.45f)
                )
            }
        }
    }

    fun drawBallSprite(
        scope: DrawScope,
        centerX: Float,
        centerY: Float,
        pixelSize: Float,
        rotationPhase: Int,
        tintGlow: Color? = null
    ) {
        val cols = 8
        val rows = 8
        val startX = centerX - (cols * pixelSize) / 2f
        val startY = centerY - (rows * pixelSize) / 2f

        for (r in 0 until rows) {
            val rowStr = BALL[r]
            for (c in 0 until cols) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val color = when (ch) {
                    'O' -> PixelOutline
                    'W' -> if ((r + c + rotationPhase) % 5 == 0 && tintGlow != null) tintGlow else PixelWhite
                    'B' -> tintGlow ?: Color(0xFF15294A)
                    else -> continue
                }
                scope.drawRect(
                    color = color,
                    topLeft = Offset(startX + c * pixelSize, startY + r * pixelSize),
                    size = Size(pixelSize + 0.5f, pixelSize + 0.5f)
                )
            }
        }
    }
}
