package com.rocket.racing

import kotlin.random.Random

/** Makes a random 8-digit numeric UID. The first digit is never 0. */
fun newUid(): String {
    val first = Random.nextInt(1, 10).toString()
    val rest = (1..7).map { Random.nextInt(0, 10) }.joinToString("")
    return first + rest
}
