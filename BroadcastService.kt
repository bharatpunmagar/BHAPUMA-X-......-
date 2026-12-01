private suspend fun run() {
    Log.add("चालु — ${file.name}")
    var round = 0
    while (isActive) {
        round++
        if (!adapter.isEnabled) { delay(10_000); continue }
        SeenStore.fresh(this).forEach { push(it) }
        val found = discoverOnce(12_000)
        Log.add("round $round: ${found.size} नयाँ")
        found.forEach { SeenStore.add(this, it); push(it) }
        delay(60_000)
    }
}
