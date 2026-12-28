package com.aladhkar.core

data class DuaRepetition(
    val target: Int?,
    val label: Label = Label.Repeat,
    val alternateTarget: Int? = null,
)

// The Arabic edition's bare counts and counts attached to only part of a supplication.
private val reviewedRepetitions = mapOf(
    "31" to listOf(DuaRepetition(3, Label.Takbir), DuaRepetition(3, Label.Tahmid), DuaRepetition(3, Label.Tasbih)),
    "33" to listOf(DuaRepetition(3)),
    "41" to listOf(DuaRepetition(3)),
    "66" to listOf(DuaRepetition(3, Label.SeekingForgiveness)),
    "67" to listOf(DuaRepetition(3, Label.Tahlil)),
    "69" to listOf(DuaRepetition(33, Label.Tasbih), DuaRepetition(33, Label.Tahmid), DuaRepetition(33, Label.Takbir)),
    "72" to listOf(DuaRepetition(10)),
    "92" to listOf(DuaRepetition(10, alternateTarget = 1)),
    "93" to listOf(DuaRepetition(100)),
    "94" to listOf(DuaRepetition(3)),
    "96" to listOf(DuaRepetition(100)),
    "97" to listOf(DuaRepetition(3)),
    "99" to listOf(DuaRepetition(3)),
    "106" to listOf(DuaRepetition(33, Label.Tasbih), DuaRepetition(33, Label.Tahmid), DuaRepetition(34, Label.Takbir)),
    "114" to listOf(DuaRepetition(3, Label.SpitLeft), DuaRepetition(3, Label.SeekingRefuge)),
    "119" to listOf(DuaRepetition(3, Label.Tasbih)),
    "138" to listOf(DuaRepetition(3, Label.SpitLeft)),
    "195" to listOf(DuaRepetition(100)),
    "217" to listOf(DuaRepetition(3, Label.Takbir)),
    "236" to listOf(DuaRepetition(3, Label.SafaAndMarwaDhikr)),
    "243" to listOf(DuaRepetition(3, Label.Basmala), DuaRepetition(7, Label.SeekingRefuge)),
    "248" to listOf(DuaRepetition(null, Label.SeekingForgiveness)),
    "249" to listOf(DuaRepetition(100, Label.RepentanceCount)),
    "253" to listOf(DuaRepetition(100, Label.SeekingForgiveness)),
    "254" to listOf(DuaRepetition(100, Label.TasbihWithPraise)),
    "255" to listOf(DuaRepetition(10, Label.Tahlil)),
    "258" to listOf(DuaRepetition(100, Label.Tasbih)),
)

fun Supplication.readerRepetitions(): List<DuaRepetition> =
    reviewedRepetitions[sourceNumber] ?: listOfNotNull(repetitionCount.takeIf { it > 0 }?.let(::DuaRepetition))
