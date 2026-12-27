package com.quranengine.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The host app's (Mizan's) Ramadan khitma as the reader shows it. The host
 * counts the pages and writes the texts; same fields as iOS `KhitmaProgress`.
 */
data class KhitmaProgress(
    /** Shrinking the card lasts for this day ("2027-02-19"). */
    val day: String,
    val title: String,
    val percent: String,
    val fraction: Float,
    /** Where today's reading ends on the bar; null once it is done. */
    val todayEnds: Float?,
    /** "Today", over the mark at [todayEnds]. */
    val todayMark: String,
    /** Times through the Qur'an: a notch between each on the bar. */
    val rounds: Int,
    val total: String,
    val today: String,
    val todayDone: Boolean,
    val done: Boolean,
    /** "You read 4 pages", for this visit to the mushaf; null when none counted. */
    val sitting: String?,
    val continueLabel: String,
    val closeLabel: String,
    /**
     * The first page the khitma still needs, where the card's button goes;
     * null when the host can't tell (the button then opens the last page).
     */
    val nextPage: Int? = null,
) {
    companion object {
        fun from(map: Map<*, *>?): KhitmaProgress? {
            if (map == null) return null
            return KhitmaProgress(
                day = map["day"] as? String ?: return null,
                title = map["title"] as? String ?: return null,
                percent = map["percent"] as? String ?: return null,
                fraction = (map["fraction"] as? Number ?: return null).toFloat().coerceIn(0f, 1f),
                todayEnds = (map["todayEnds"] as? Number)?.toFloat()?.coerceIn(0f, 1f),
                todayMark = map["todayMark"] as? String ?: "",
                rounds = ((map["rounds"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                total = map["total"] as? String ?: "",
                today = map["today"] as? String ?: return null,
                todayDone = map["todayDone"] as? Boolean ?: false,
                done = map["done"] as? Boolean ?: false,
                sitting = map["sitting"] as? String,
                continueLabel = map["continueLabel"] as? String ?: "",
                closeLabel = map["closeLabel"] as? String ?: "",
                nextPage = (map["nextPage"] as? Number)?.toInt(),
            )
        }
    }
}

/** Which pages were read, and what to show for them. Main thread only. */
object KhitmaReading {
    /** A page counts after this long on screen. */
    const val MILLIS_PER_PAGE = 10_000L

    private const val PREFS = "mizan_khitma_reader"
    // Named for the builds where the X hid the card.
    private const val SMALL_DAY = "card_hidden_day"
    private const val RETRY_MILLIS = 1_000L

    private val _progress = MutableStateFlow<KhitmaProgress?>(null)

    /** null: no khitma to show or count. */
    val progress: StateFlow<KhitmaProgress?> = _progress.asStateFlow()

    private val _smallDay = MutableStateFlow<String?>(null)

    /** The day the home card is one slim line for. */
    val smallDay: StateFlow<String?> = _smallDay.asStateFlow()

    /**
     * Tells the host that a page was read during visit number `sitting`; it
     * answers with the new progress through the callback, or false when it
     * could not take the page. Set to null while the host's activity is gone;
     * pages read meanwhile wait for the next one.
     */
    var onPageRead: ((page: Int, sitting: Int, answer: (taken: Boolean, progress: Map<*, *>?) -> Unit) -> Unit)? = null
        set(value) {
            field = value
            // An answer still expected from the last host won't come.
            sending = false
            if (value != null) sendPending()
        }

    private val pending = ArrayDeque<Pair<Int, Int>>()
    private var sending = false
    private var sitting = 1
    private val handler by lazy { Handler(Looper.getMainLooper()) }

    /** The host opens the reader. */
    fun open(context: Context, map: Map<*, *>?) {
        _smallDay.value = prefs(context).getString(SMALL_DAY, null)
        _progress.value = KhitmaProgress.from(map)
    }

    /** Shrinks the home card until tomorrow, or opens it again. */
    fun setCardSmall(context: Context, small: Boolean) {
        val day = if (small) _progress.value?.day else null
        _smallDay.value = day
        prefs(context).edit().putString(SMALL_DAY, day).apply()
    }

    fun pagesRead(pages: List<Int>) {
        if (_progress.value == null) return
        pages.forEach { pending.addLast(it to sitting) }
        sendPending()
    }

    /**
     * The reader left the mushaf: ends the visit and returns what to show for
     * it, null when no page counted.
     */
    fun leave(): KhitmaProgress? {
        sitting += 1
        return _progress.value?.takeIf { it.sitting != null }
    }

    /** One page at a time, in order; a page the host could not take waits. */
    private fun sendPending() {
        val send = onPageRead ?: return
        val (page, visit) = pending.firstOrNull() ?: return
        if (sending) return
        sending = true
        send(page, visit) { taken, map ->
            if (onPageRead !== send) return@send
            sending = false
            if (taken) {
                pending.removeFirstOrNull()
                _progress.value = KhitmaProgress.from(map)
                sendPending()
            } else {
                handler.postDelayed(::sendPending, RETRY_MILLIS)
            }
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
