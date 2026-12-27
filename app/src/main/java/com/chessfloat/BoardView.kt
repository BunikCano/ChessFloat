package com.chessfloat

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class BoardView(context: Context) : View(context) {
    private val light = Color.rgb(238, 238, 210)
    private val dark = Color.rgb(118, 150, 86)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var pieces = Array(8) { CharArray(8) { ' ' } }
    private var arrow: String? = null

    fun setPosition(fen: String, bestMove: String?) {
        val ranks = fen.substringBefore(' ').split("/")
        pieces = Array(8) { r ->
            val row = mutableListOf<Char>()
            ranks[r].forEach { c -> if (c.isDigit()) repeat(c.digitToInt()) { row.add(' ') } else row.add(c) }
            CharArray(8) { col -> row.getOrElse(col) { ' ' } }
        }
        arrow = bestMove?.takeIf { it.length >= 4 && it != "(none)" && it != "0000" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width.toFloat(), height.toFloat())
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        val cell = size / 8f
        for (r in 0..7) for (c in 0..7) {
            paint.color = if ((r + c) % 2 == 0) light else dark
            canvas.drawRect(left + c * cell, top + r * cell, left + (c + 1) * cell, top + (r + 1) * cell, paint)
            val p = pieces[r][c]
            if (p != ' ') {
                paint.color = if (p.isUpperCase()) Color.WHITE else Color.rgb(25, 25, 25)
                paint.textSize = cell * .76f; paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create("serif", Typeface.NORMAL)
                canvas.drawText(glyph(p), left + (c + .5f) * cell, top + (r + .78f) * cell, paint)
            }
        }
        arrow?.let { move ->
            if (move.length >= 4) {
                val from = point(move.substring(0, 2), left, top, cell)
                val to = point(move.substring(2, 4), left, top, cell)
                paint.color = Color.rgb(20, 80, 210); paint.strokeWidth = cell * .09f
                paint.strokeCap = Paint.Cap.ROUND; paint.style = Paint.Style.STROKE
                canvas.drawLine(from.x, from.y, to.x, to.y, paint)
                val a = kotlin.math.atan2((to.y - from.y).toDouble(), (to.x - from.x).toDouble()).toFloat()
                val h = cell * .28f
                val path = Path().apply {
                    moveTo(to.x, to.y)
                    lineTo(to.x - h * cos(a - .55f), to.y - h * sin(a - .55f))
                    lineTo(to.x - h * cos(a + .55f), to.y - h * sin(a + .55f))
                    close()
                }
                paint.style = Paint.Style.FILL; canvas.drawPath(path, paint)
            }
        }
    }

    private fun point(s: String, l: Float, t: Float, cell: Float): PointF {
        val c = s[0] - 'a'; val r = 8 - s[1].digitToInt()
        return PointF(l + (c + .5f) * cell, t + (r + .5f) * cell)
    }
    private fun glyph(c: Char) = when (c) {
        'K' -> "♔"; 'Q' -> "♕"; 'R' -> "♖"; 'B' -> "♗"; 'N' -> "♘"; 'P' -> "♙"
        'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"; 'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"; else -> ""
    }

    companion object {
        fun isValidFen(fen: String): Boolean {
            val f = fen.trim().split(Regex("\\s+"))
            if (f.size !in 4..6 || f[1] !in listOf("w", "b")) return false
            val ranks = f[0].split("/")
            if (ranks.size != 8) return false
            return ranks.all { rank ->
                var count = 0
                rank.forEach { ch ->
                    if (ch in '1'..'8') count += ch.digitToInt()
                    else if (ch in "prnbqkPRNBQK") count++ else return false
                }
                count == 8
            } && f[2].matches(Regex("^(K?Q?k?q?|-)$")) && f[3].matches(Regex("^(-|[a-h][36])$"))
        }
    }
}
