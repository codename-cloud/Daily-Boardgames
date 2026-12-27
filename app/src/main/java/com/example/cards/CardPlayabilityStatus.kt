package com.example.cards

/**
 * Result of a spoiler-free deadlock / winnability check on a card game board.
 */
enum class CardPlayabilityStatus {
    /** A winning sequence exists, or a move sequence can still uncover a face-down card / deal from stock. */
    PLAYABLE,

    /** Provably no sequence of legal moves can win or uncover any remaining face-down card. */
    NO_MORE_MOVES,

    /** Search budget was reached before proving either outcome (do not alarm the player). */
    UNKNOWN
}
