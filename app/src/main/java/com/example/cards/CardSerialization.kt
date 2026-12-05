package com.example.cards

import org.json.JSONArray
import org.json.JSONObject

object CardSerialization {
    fun cardToJson(card: PlayingCard): JSONObject = JSONObject().apply {
        put("s", card.suit.name)
        put("r", card.rank.name)
        put("u", card.isFaceUp)
    }

    fun cardFromJson(obj: JSONObject): PlayingCard {
        val suit = Suit.valueOf(obj.getString("s"))
        val rank = Rank.valueOf(obj.getString("r"))
        val isFaceUp = obj.optBoolean("u", true)
        return PlayingCard(suit = suit, rank = rank, isFaceUp = isFaceUp)
    }

    fun cardListToJson(cards: List<PlayingCard>): JSONArray = JSONArray().apply {
        cards.forEach { put(cardToJson(it)) }
    }

    fun cardListFromJson(arr: JSONArray): List<PlayingCard> = List(arr.length()) { i ->
        cardFromJson(arr.getJSONObject(i))
    }

    fun nullableCardListToJson(cards: List<PlayingCard?>): JSONArray = JSONArray().apply {
        cards.forEach { card ->
            if (card == null) put(JSONObject.NULL) else put(cardToJson(card))
        }
    }

    fun nullableCardListFromJson(arr: JSONArray): List<PlayingCard?> = List(arr.length()) { i ->
        if (arr.isNull(i)) null else cardFromJson(arr.getJSONObject(i))
    }

    fun pilesToJson(piles: List<List<PlayingCard>>): JSONArray = JSONArray().apply {
        piles.forEach { pile -> put(cardListToJson(pile)) }
    }

    fun pilesFromJson(arr: JSONArray): List<List<PlayingCard>> = List(arr.length()) { i ->
        cardListFromJson(arr.getJSONArray(i))
    }
}
