package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.security.MessageDigest

/**
 * Pure Compose Canvas matrix rendering a crisp QR-style visual derived deterministically
 * from a signed HMAC-SHA256 voucher payload (contains zero personal data).
 */
@Composable
fun SignedQrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 172.dp,
    isRedeemed: Boolean = false,
) {
    val gridSize = 21
    val matrix = remember(payload) {
        buildDeterministicQrMatrix(payload, gridSize)
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isRedeemed) Color(0xFFE7ECEA) else Color(0xFFFAF9F6))
            .border(1.dp, Color(0xFF2B3448).copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .semantics {
                contentDescription = if (isRedeemed) {
                    "Redeemed single-use voucher QR visual"
                } else {
                    "Active single-use signed redemption QR visual"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(sizeDp - 28.dp)) {
            val cell = size.width / gridSize.toFloat()
            val moduleColor = if (isRedeemed) Color(0xFF6B7B75) else Color(0xFF0E1320)
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = moduleColor,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.35f, cell + 0.35f),
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicQrMatrix(payload: String, n: Int): Array<BooleanArray> {
    val grid = Array(n) { BooleanArray(n) }
    val fixed = Array(n) { BooleanArray(n) }

    fun placeFinder(startR: Int, startC: Int) {
        for (dr in -1..7) {
            for (dc in -1..7) {
                val r = startR + dr
                val c = startC + dc
                if (r !in 0 until n || c !in 0 until n) continue
                fixed[r][c] = true
                val inOuter = dr in 0..6 && dc in 0..6
                val onBorder = dr == 0 || dr == 6 || dc == 0 || dc == 6
                val inCenter = dr in 2..4 && dc in 2..4
                grid[r][c] = inOuter && (onBorder || inCenter)
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, n - 7)
    placeFinder(n - 7, 0)

    // Timing patterns
    for (i in 8 until n - 8) {
        fixed[6][i] = true
        grid[6][i] = (i % 2 == 0)
        fixed[i][6] = true
        grid[i][6] = (i % 2 == 0)
    }

    // Expand SHA-256 stream deterministically from signed payload
    val digestBytes = buildList<Byte> {
        var block = 0
        while (size < (n * n) / 8 + 16) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update("$payload#$block".toByteArray(Charsets.UTF_8))
            addAll(md.digest().toList())
            block++
        }
    }

    var bitIdx = 0
    for (r in 0 until n) {
        for (c in 0 until n) {
            if (!fixed[r][c]) {
                val byteVal = digestBytes[bitIdx / 8].toInt() and 0xFF
                val bit = (byteVal shr (7 - (bitIdx % 8))) and 1
                grid[r][c] = (bit == 1)
                bitIdx++
            }
        }
    }
    return grid
}
