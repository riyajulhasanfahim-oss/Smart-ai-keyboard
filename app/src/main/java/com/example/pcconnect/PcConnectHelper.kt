package com.example.pcconnect

import java.security.SecureRandom

data class PairingSession(
    val pairingCode: String,
    val pairingToken: String,
    val qrPayload: String
)

object PcConnectHelper {
    private val random = SecureRandom()
    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val TOKEN_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    fun generateSession(): PairingSession {
        val codeSuffix = (1..6).map { CODE_CHARS[random.nextInt(CODE_CHARS.length)] }.joinToString("")
        val code = "SAK-${codeSuffix.take(3)}-${codeSuffix.takeLast(3)}"
        val token = (1..24).map { TOKEN_CHARS[random.nextInt(TOKEN_CHARS.length)] }.joinToString("")
        val payload = "smartai://pair?code=$code&token=$token&v=1"
        return PairingSession(pairingCode = code, pairingToken = token, qrPayload = payload)
    }

    /**
     * Generates a deterministic 21x21 visual pairing matrix from the session payload.
     * Note: real camera QR scanning expects a companion desktop code matching smartai://pair?...
     */
    fun buildVisualMatrix(payload: String, size: Int = 21): Array<BooleanArray> {
        val grid = Array(size) { BooleanArray(size) }

        fun drawFinder(row: Int, col: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val onBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val inCenter = r in 2..4 && c in 2..4
                    grid[row + r][col + c] = onBorder || inCenter
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        var seed = payload.hashCode().toLong()
        if (seed == 0L) seed = 42L
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    seed = seed * 6364136223846793005L + 1442695040888963407L
                    grid[r][c] = ((seed ushr 33) and 1L) == 1L
                }
            }
        }
        return grid
    }
}
