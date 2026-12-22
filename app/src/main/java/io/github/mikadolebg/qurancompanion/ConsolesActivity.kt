package io.github.mikadolebg.qurancompanion

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView

/** The consoles of the network whose remote control is on, to choose one. */
class ConsolesActivity : Activity() {
    private var consoles = emptyList<Console>()
    private var place: LocalNetwork.Place? = null
    private var search: ConsoleSearch? = null
    /** The consoles that were on without their remote control, at the last search. */
    private var silent = emptyList<String>()

    private lateinit var network: LocalNetwork
    private lateinit var list: ListView

    private val rows = object : BaseAdapter() {
        override fun getCount() = consoles.size
        override fun getItem(position: Int) = consoles[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, view: View?, parent: ViewGroup): View {
            val row = view ?: layoutInflater.inflate(R.layout.row_console, parent, false)
            row.findViewById<TextView>(R.id.name).text = consoles[position].name
            row.findViewById<TextView>(R.id.address).text = consoles[position].address
            return row
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_consoles)
        keepClear(findViewById(R.id.band), findViewById(R.id.content))
        list = findViewById(R.id.consoles)
        list.adapter = rows
        list.setOnItemClickListener { _, _, position, _ ->
            startActivity(RemoteActivity.intent(this, consoles[position]))
        }
        findViewById<View>(R.id.search).setOnClickListener { startSearch() }
        findViewById<View>(R.id.search_again).setOnClickListener { startSearch() }
        network = LocalNetwork(this) {
            place = it
            stopSearch()
            if (it == null) consoles = emptyList()
            startSearch()
        }
    }

    // A search each time the screen comes back: nothing runs while it is away.
    override fun onStart() {
        super.onStart()
        network.start()
    }

    override fun onStop() {
        super.onStop()
        network.stop()
        stopSearch()
    }

    private fun startSearch() {
        val place = place
        if (place != null && search == null) {
            val found = mutableListOf<Console>()
            lateinit var current: ConsoleSearch
            current = ConsoleSearch(place.subnet, place, object : ConsoleSearch.Listener {
                override fun onFound(console: Console) = whileCurrent {
                    found += console
                    // Those of the last search stay until this one ends: the list does not blink.
                    consoles = (consoles.filter { it.address != console.address } + console).sorted()
                }

                override fun onEnd(silent: List<String>) = whileCurrent {
                    consoles = found.sorted()
                    this@ConsolesActivity.silent = silent
                    search = null
                }

                private fun whileCurrent(change: () -> Unit) = runOnUiThread {
                    if (search === current) {
                        change()
                        show()
                    }
                }
            })
            search = current
            current.start()
        }
        show()
    }

    private fun stopSearch() {
        search?.stop()
        search = null
    }

    private fun show() {
        val searching = search != null
        rows.notifyDataSetChanged()
        findViewById<View>(R.id.searching).show(searching)
        findViewById<View>(R.id.search).show(!searching && place != null)
        list.show(consoles.isNotEmpty())
        findViewById<View>(R.id.message).show(consoles.isEmpty())
        if (consoles.isNotEmpty()) return

        val path = getString(R.string.remote_path)
        val (title, how) = when {
            place == null -> getString(R.string.offline) to getString(R.string.offline_how)
            searching -> getString(R.string.searching) to ""
            silent.isNotEmpty() ->
                getString(R.string.remote_off, silent.joinToString()) to getString(R.string.remote_off_how, path)
            else -> getString(R.string.none) to getString(R.string.none_how, path)
        }
        findViewById<TextView>(R.id.message_title).text = title
        findViewById<TextView>(R.id.message_how).run {
            text = how
            show(how.isNotEmpty())
        }
        findViewById<View>(R.id.search_again).show(!searching && place != null)
    }

    private fun List<Console>.sorted() = sortedWith(compareBy(Console::name, Console::address))
}

fun View.show(shown: Boolean) {
    visibility = if (shown) View.VISIBLE else View.GONE
}
