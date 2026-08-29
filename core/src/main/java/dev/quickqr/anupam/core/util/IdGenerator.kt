package dev.quickqr.anupam.core.util

import java.util.UUID

object IdGenerator {
    fun next(): String = UUID.randomUUID().toString()
}
