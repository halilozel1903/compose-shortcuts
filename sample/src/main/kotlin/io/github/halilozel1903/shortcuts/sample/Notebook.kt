package io.github.halilozel1903.shortcuts.sample

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Note(
    val id: Int,
    val title: String,
    val place: String,
    val day: String,
    val body: String,
    val pinned: Boolean = false,
    val archived: Boolean = false,
)

enum class Section(val title: String) {
    All("All notes"),
    Pinned("Pinned"),
    Archive("Archive"),
}

/** The notes and what is shown of them. */
@Stable
class Notebook {
    private val notes = mutableStateListOf(*FieldNotes.toTypedArray())
    private var nextId = notes.size

    var section by mutableStateOf(Section.All)
        private set
    var query by mutableStateOf("")
    var selectedId by mutableStateOf<Int?>(0)

    val visible: List<Note>
        get() = notes.filter { note ->
            inSection(note, section) && (note.title + note.place + note.body).contains(query.trim(), ignoreCase = true)
        }

    val selected: Note?
        get() = visible.find { it.id == selectedId }

    fun count(section: Section): Int = notes.count { inSection(it, section) }

    fun show(section: Section) {
        this.section = section
        query = ""
        selectedId = visible.firstOrNull()?.id
    }

    fun move(by: Int) {
        val list = visible
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == selectedId }
        selectedId = list[(index + by).coerceIn(list.indices)].id
    }

    fun add() {
        if (section == Section.Archive) section = Section.All
        query = ""
        insert(0, Note(nextId++, "", "", "Today", "", pinned = section == Section.Pinned))
    }

    fun duplicate() {
        val note = selected ?: return
        insert(notes.indexOf(note) + 1, note.copy(id = nextId++, title = "${note.title} (copy)"))
    }

    fun edit(id: Int, change: (Note) -> Note) {
        val index = notes.indexOfFirst { it.id == id }
        if (index >= 0) notes[index] = change(notes[index])
    }

    fun togglePin() = changeSelected { it.copy(pinned = !it.pinned) }

    fun toggleArchive() = changeSelected { it.copy(archived = !it.archived) }

    private fun insert(index: Int, note: Note) {
        notes.add(index, note)
        selectedId = note.id
    }

    /** Keeps a note selected when the change takes the current one out of the list. */
    private fun changeSelected(change: (Note) -> Note) {
        val index = visible.indexOfFirst { it.id == selectedId }
        if (index < 0) return
        edit(visible[index].id, change)
        if (selected == null) selectedId = visible.getOrNull(index.coerceAtMost(visible.lastIndex))?.id
    }

    private fun inSection(note: Note, section: Section) = when (section) {
        Section.All -> !note.archived
        Section.Pinned -> note.pinned && !note.archived
        Section.Archive -> note.archived
    }
}

private val FieldNotes = listOf(
    Note(
        0, "Grey heron at the weir", "Mill Pond", "12 May",
        "Stood on one leg below the weir for eleven minutes before it moved. Took two small roach, both head first.\n\n" +
            "Flew off low towards the reed bed when a dog came down the east path. Neck folded, slow wing beats, about two " +
            "per second.\n\nCheck next week if it uses the same stone. The water was a hand lower than in April.",
        pinned = true,
    ),
    Note(
        1, "First swifts of the year", "Church tower", "9 May",
        "Seven birds over the tower at a quarter past eight, screaming in one tight group. Last year the first ones came on " +
            "the 6th.\n\nTwo went in under the north gutter, so the old nest is in use again.",
        pinned = true,
    ),
    Note(
        2, "Fox tracks in the mud", "Lower field", "7 May",
        "A clean line of prints along the ditch, one in front of the other. About 5 cm long, claws visible.\n\nThe line stops " +
            "at the gap in the hedge.",
    ),
    Note(
        3, "Oak and ash in leaf", "Long Wood", "4 May",
        "The oaks are a full week ahead of the ashes. Bluebells at their best under the old coppice, already going over by " +
            "the road.",
    ),
    Note(
        4, "Bats along the canal", "Lock 14", "2 May",
        "Counted 23 passes in half an hour after sunset. Most kept a metre above the water, so probably Daubenton's bats.\n\n" +
            "Bring the detector next time.",
    ),
    Note(
        5, "Smooth newts", "Garden pond", "28 April",
        "Four males with full crests and at least two females. Eggs folded into the water forget-me-not.",
    ),
    Note(
        6, "Curlew calling at dusk", "North moor", "21 April",
        "One bird circling over the wet corner, long bubbling call. The ground there has not been cut since autumn.",
        pinned = true,
    ),
    Note(
        7, "Starling flock", "Pier", "8 February",
        "Several thousand birds, turning until ten past five and then down under the pier within a minute.",
        archived = true,
    ),
    Note(
        8, "Ice on the pond", "Mill Pond", "14 January",
        "Two fingers thick at the edge. Moorhens walking across to the island.",
        archived = true,
    ),
)
