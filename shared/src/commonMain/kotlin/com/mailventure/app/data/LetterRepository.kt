package com.mailventure.app.data

import com.mailventure.app.model.Letter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Storage boundary for letters. A persistent implementation will replace the
 * in-memory one without changing the screens.
 */
interface LetterRepository {
    val letters: StateFlow<List<Letter>>

    fun add(letter: Letter)

    fun find(id: String): Letter?
}

class InMemoryLetterRepository(
    initialLetters: List<Letter> = emptyList(),
) : LetterRepository {

    private val state = MutableStateFlow(initialLetters)

    override val letters: StateFlow<List<Letter>> = state.asStateFlow()

    override fun add(letter: Letter) {
        state.value = state.value + letter
    }

    override fun find(id: String): Letter? =
        state.value.firstOrNull { it.id == id }
}
