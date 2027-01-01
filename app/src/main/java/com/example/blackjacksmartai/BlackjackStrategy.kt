package com.example.blackjacksmartai

data class HandValue(val total: Int, val soft: Boolean, val bust: Boolean)

enum class Move(val label: String, val detail: String) {
    HIT("HIT", "Ambil satu kartu lagi."),
    STAND("STAND", "Berhenti mengambil kartu."),
    DOUBLE("DOUBLE", "Gandakan taruhan dan ambil tepat satu kartu."),
    SPLIT("SPLIT", "Pisahkan pasangan menjadi dua tangan."),
    SURRENDER("SURRENDER", "Menyerah dan kehilangan setengah taruhan (jika tersedia).")
}

object BlackjackStrategy {
    private fun rank(raw: String): Int? = when (raw.trim().uppercase()) {
        "A", "ACE" -> 11
        "K", "Q", "J", "10", "T" -> 10
        "9" -> 9; "8" -> 8; "7" -> 7; "6" -> 6; "5" -> 5
        "4" -> 4; "3" -> 3; "2" -> 2
        else -> null
    }

    fun parseCards(raw: String): List<Int>? {
        val tokens = raw.split(',', ' ', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        return tokens.map { rank(it) ?: return null }
    }

    fun value(cards: List<Int>): HandValue {
        var total = cards.sum()
        var aces = cards.count { it == 11 }
        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }
        return HandValue(total, aces > 0, total > 21)
    }

    fun recommend(cards: List<Int>, dealer: Int, doubleAllowed: Boolean = true,
                  surrenderAllowed: Boolean = false): Pair<Move, String> {
        val hand = value(cards)
        if (hand.bust) return Move.STAND to "Total melewati 21. Tangan sudah bust."
        if (cards.size == 2 && cards[0] == cards[1]) {
            val pair = cards[0]
            val split = when (pair) {
                11, 8 -> true
                10 -> false
                9 -> dealer in listOf(2,3,4,5,6,8,9)
                7 -> dealer in 2..7
                6 -> dealer in 2..6
                5 -> false
                4 -> dealer in 5..6
                3, 2 -> dealer in 2..7
                else -> false
            }
            if (split) return Move.SPLIT to "Pasangan ini disarankan untuk dipisah menurut basic strategy."
        }

        if (!hand.soft) {
            val total = hand.total
            if (surrenderAllowed && cards.size == 2 && total == 16 && dealer in listOf(9,10,11))
                return Move.SURRENDER to "Late surrender tersedia dan biasanya mengurangi kerugian pada situasi ini."
            if (surrenderAllowed && cards.size == 2 && total == 15 && dealer == 10)
                return Move.SURRENDER to "Late surrender tersedia dan biasanya mengurangi kerugian pada situasi ini."
            if (total >= 17) return Move.STAND to "Hard 17 atau lebih: stand."
            if (total in 13..16) return if (dealer in 2..6) Move.STAND to "Dealer menunjukkan kartu lemah (2–6); stand." else Move.HIT to "Dealer menunjukkan kartu kuat; hit."
            if (total == 12) return if (dealer in 4..6) Move.STAND to "Hard 12 stand melawan dealer 4–6." else Move.HIT to "Hard 12 hit melawan dealer selain 4–6."
            if (total == 11) return if (doubleAllowed && cards.size == 2 && dealer <= 10) Move.DOUBLE to "Hard 11: double melawan dealer 2–10; jika tidak diizinkan, hit." else Move.HIT to "Hard 11 melawan Ace atau double tidak tersedia: hit."
            if (total == 10) return if (doubleAllowed && cards.size == 2 && dealer <= 9) Move.DOUBLE to "Hard 10: double melawan dealer 2–9." else Move.HIT to "Hard 10: hit."
            if (total == 9) return if (doubleAllowed && cards.size == 2 && dealer in 3..6) Move.DOUBLE to "Hard 9: double melawan dealer 3–6." else Move.HIT to "Hard 9: hit."
            if (total == 8 && doubleAllowed && cards.size == 2 && dealer in 5..6)
                return Move.DOUBLE to "Hard 8: double melawan dealer 5–6 bila diizinkan."
            return Move.HIT to "Total rendah: hit."
        } else {
            val total = hand.total
            if (total >= 20) return Move.STAND to "Soft 20: stand."
            if (total == 19) return if (doubleAllowed && cards.size == 2 && dealer == 6) Move.DOUBLE to "Soft 19: double melawan dealer 6 bila diizinkan." else Move.STAND to "Soft 19: stand."
            if (total == 18) {
                if (doubleAllowed && cards.size == 2 && dealer in 3..6) return Move.DOUBLE to "Soft 18: double melawan dealer 3–6 bila diizinkan."
                return if (dealer in 9..11) Move.HIT to "Soft 18: hit melawan dealer kuat." else Move.STAND to "Soft 18: stand melawan dealer 2, 7, atau 8."
            }
            if (total == 17 && doubleAllowed && cards.size == 2 && dealer in 3..6)
                return Move.DOUBLE to "Soft 17: double melawan dealer 3–6 bila diizinkan."
            return Move.HIT to "Soft total rendah: hit untuk memperbaiki tangan."
        }
    }
}
