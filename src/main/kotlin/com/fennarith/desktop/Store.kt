package com.fennarith.desktop

import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.swing.*

/*
 * Microsoft Store access for the MSIX build: the 30-day free trial, purchase,
 * Restore purchase and Store update notices. A port of Duskarith's
 * webcam_store_ui / webcam_store_health / webcam_store_license, with the same
 * rules:
 *
 *  - Every Store query runs in a helper process (store-helper.ps1), so a Store
 *    hang or crash can never take Fennarith down.
 *  - Not one message about the trial or buying until day 30 of the trial.
 *  - The trial's start is saved once, never overwritten, in a hidden
 *    .fennarith-trial folder in the package's own LocalState folder. The
 *    Microsoft Store license still decides when the trial ends.
 *  - A failed check keeps the program running on the last good license; the
 *    trial still ends on its own date, checked locally every second.
 *  - Store fetches are gated: at most every 15 s for the first 5 minutes,
 *    every 15 minutes to the first hour, then once a day.
 *
 * When Fennarith is not running as the Store package (the MSI build, or a
 * developer run), there is no Store license to read, so none of this applies
 * and the whole program is available.
 */

const val TRIAL_DAYS = 30
const val TRIAL_QUIET_UNTIL_DAY = 30
private const val CHECK_OK_MS = 6 * 60 * 60 * 1000
private const val CHECK_LOCKED_MS = 60 * 1000
private val RETRY_MS = intArrayOf(15_000, 30_000, 60_000, 120_000, 300_000, 900_000)
private const val UPDATE_FIRST_MS = 15_000
private const val UPDATE_EVERY_MS = 15 * 60 * 1000

data class StoreLicense(val active: Boolean, val trial: Boolean, val expiration: Instant?, val productId: String = "") {
    /** 'trial', 'expired', 'purchased' or 'unlicensed', as in Duskarith. */
    fun status(now: Instant = Instant.now()): String = when {
        trial -> if (!active || expiration == null || !now.isBefore(expiration)) "expired" else "trial"
        active -> "purchased"
        else -> "unlicensed"
    }

    /** Whole days left in a trial, rounded up. */
    fun trialDaysLeft(now: Instant = Instant.now()): Int? {
        if (!trial || expiration == null) return null
        val seconds = expiration.epochSecond - now.epochSecond
        return if (seconds <= 0) 0 else ((seconds + 86399) / 86400).toInt()
    }
}

class StoreResult(val ok: Boolean, val fields: Map<String, String>, val problem: String = "", val timedOut: Boolean = false) {
    val offline: Boolean get() = !ok && listOf("0x80072ee7", "0x80072efd", "0x8007274c", "0x800704cf", "dns", "timeout", "timed out", "network")
        .any { problem.lowercase().contains(it) }
}

/** Runs Store queries through the helper process, behind the fetch gate. */
object StoreHealth {
    private val programStart = System.nanoTime()
    private var lastFetch: Long? = null
    private const val STARTUP_SECONDS = 300.0
    private const val STARTUP_GAP = 15.0
    private const val STEADY_GAP = 900.0
    private const val FIRST_HOUR = 3600.0
    private const val QUIET_GAP = 86400.0

    private fun clock() = (System.nanoTime() - programStart) / 1e9

    @Synchronized
    fun secondsUntilAllowed(): Double {
        val now = clock()
        if (now >= FIRST_HOUR) {
            var earliest = FIRST_HOUR + QUIET_GAP
            lastFetch?.let { earliest = maxOf(earliest, it / 1e9 + QUIET_GAP) }
            return maxOf(0.0, earliest - now)
        }
        val last = lastFetch ?: return 0.0
        val gap = if (now < STARTUP_SECONDS) STARTUP_GAP else STEADY_GAP
        return maxOf(0.0, last / 1e9 + gap - now)
    }

    @Synchronized
    private fun takeTurn() { lastFetch = (clock() * 1e9).toLong() }

    private val script: File? by lazy {
        try {
            val text = StoreHealth::class.java.getResourceAsStream("/store-helper.ps1")?.readBytes() ?: return@lazy null
            val dir = File(System.getProperty("java.io.tmpdir"), "fennarith-store").apply { mkdirs() }
            File(dir, "store-helper.ps1").apply { writeBytes(text) }
        } catch (e: Exception) { null }
    }

    /** Runs one helper query; never throws. Waits for the fetch gate unless [gated] is false. */
    fun query(kind: String, gated: Boolean = true): StoreResult {
        if (!System.getProperty("os.name").lowercase().contains("windows")) {
            return StoreResult(false, emptyMap(), "not Windows")
        }
        if (gated) {
            while (true) {
                val wait = secondsUntilAllowed()
                if (wait <= 0) break
                Thread.sleep(minOf((wait * 1000).toLong(), 1000L))
            }
            takeTurn()
        }
        val file = script ?: return StoreResult(false, emptyMap(), "the Store helper is missing from this build")
        return try {
            val process = ProcessBuilder(
                "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-File", file.absolutePath, kind,
            ).redirectErrorStream(true).start()
            val timeout = if (kind == "updates") 60L else 45L
            if (!process.waitFor(timeout, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return StoreResult(false, emptyMap(), "Microsoft Store did not answer (timed out)", timedOut = true)
            }
            val line = process.inputStream.bufferedReader().readLines().lastOrNull { it.startsWith("FENNARITH-STORE ") }
                ?: return StoreResult(false, emptyMap(), "the Store helper gave no answer")
            val fields = parseFlatJson(line.removePrefix("FENNARITH-STORE "))
            if (fields["ok"] == "true") StoreResult(true, fields) else StoreResult(false, fields, fields["problem"] ?: "unknown problem")
        } catch (e: Exception) {
            StoreResult(false, emptyMap(), e.message ?: e.toString())
        }
    }

    /** Reads a flat JSON object of strings, numbers, booleans and nulls. */
    fun parseFlatJson(json: String): Map<String, String> {
        val out = mutableMapOf<String, String>()
        Regex("\"([^\"]+)\"\\s*:\\s*(\"((?:\\\\.|[^\"\\\\])*)\"|true|false|null|-?[0-9.eE+-]+)").findAll(json).forEach { m ->
            val raw = m.groupValues[2]
            out[m.groupValues[1]] = if (raw.startsWith("\"")) m.groupValues[3].replace("\\\"", "\"").replace("\\\\", "\\") else raw
        }
        return out
    }

    fun licenseFrom(fields: Map<String, String>): StoreLicense = StoreLicense(
        active = fields["active"] == "true",
        trial = fields["trial"] == "true",
        expiration = fields["expiration"]?.takeIf { it.isNotBlank() && it != "null" }?.let { runCatching { Instant.parse(it) }.getOrNull() },
        productId = fields["productId"] ?: "",
    )
}

/** Package family, the hidden trial folder and the saved state files. */
object StoreFiles {
    /** This package's family name, or null when not running as the Store package. */
    val family: String? by lazy {
        val env = System.getenv("FENNARITH_PACKAGE_FAMILY")
        if (!env.isNullOrBlank()) return@lazy env
        val r = StoreHealth.query("family", gated = false)
        r.fields["family"]?.takeIf { r.ok && it.isNotBlank() && it != "null" }
    }

    private fun localAppData(): File = File(System.getenv("LOCALAPPDATA") ?: (System.getProperty("user.home") + "/AppData/Local"))

    fun trialFolder(fam: String): File = File(localAppData(), "Packages/$fam/LocalState/.fennarith-trial")

    val stateDir: File get() = (family?.let { File(localAppData(), "Packages/$it/LocalState") }
        ?: File(System.getProperty("user.home"), ".fennarith")).apply { mkdirs() }

    fun read(file: File): Map<String, String> = try { StoreHealth.parseFlatJson(file.readText()) } catch (e: Exception) { emptyMap() }

    fun write(file: File, data: Map<String, String?>) {
        try {
            file.parentFile.mkdirs()
            file.writeText(data.entries.joinToString(",", "{", "}") { (k, v) ->
                "\"$k\":" + if (v == null) "null" else "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
            })
        } catch (e: Exception) { }
    }

    private fun hide(folder: File) {
        try { Files.setAttribute(folder.toPath(), "dos:hidden", true) } catch (e: Exception) { }
    }

    fun readTrialStart(fam: String?): Instant? = fam?.let {
        read(File(trialFolder(it), "trial-start.json"))["started_utc"]?.let { s -> runCatching { Instant.parse(s) }.getOrNull() }
    }

    /** Saves the trial start the first time a trial is seen. Never overwritten. */
    fun recordTrialStart(fam: String?, found: StoreLicense?, now: Instant = Instant.now()): Instant? {
        if (fam == null || found == null || !found.trial) return null
        readTrialStart(fam)?.let { return it }
        var started = now
        found.expiration?.let { exp ->
            val implied = exp.minusSeconds(TRIAL_DAYS * 86400L)
            if (implied.isBefore(started)) started = implied
        }
        val folder = trialFolder(fam)
        folder.mkdirs()
        hide(folder)
        write(File(folder, "trial-start.json"), mapOf(
            "started_utc" to started.toString(), "recorded_utc" to now.toString(),
            "store_expiration_utc" to found.expiration?.toString(), "package_family" to fam,
        ))
        return started
    }
}

/** Which day of the trial it is, 1 to 30, or null when not a trial. */
fun trialDay(found: StoreLicense?, started: Instant?, now: Instant = Instant.now()): Int? {
    if (found == null || !found.trial) return null
    val days = mutableListOf<Int>()
    found.trialDaysLeft(now)?.let { days += TRIAL_DAYS - it + 1 }
    started?.let { days += ((now.epochSecond - it.epochSecond) / 86400).toInt() + 1 }
    if (days.isEmpty()) return null
    return days.max().coerceIn(1, TRIAL_DAYS)
}

/** True on trial days 1 to 29, while no trial or purchase message may be shown. */
fun trialQuiet(found: StoreLicense?, started: Instant?, now: Instant = Instant.now()): Boolean {
    val day = trialDay(found, started, now) ?: return false
    return day < TRIAL_QUIET_UNTIL_DAY
}

/** Opens a Microsoft Store link: the product page, or Downloads and updates. */
fun openStore(url: String): Boolean {
    try { if (java.awt.Desktop.isDesktopSupported()) { java.awt.Desktop.getDesktop().browse(java.net.URI(url)); return true } } catch (e: Exception) { }
    return try { ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start(); true } catch (e: Exception) { false }
}

fun purchaseUrl(family: String?, productId: String): String =
    "ms-windows-store://pdp/?" + if (productId.isNotBlank()) "ProductId=$productId" else "PFN=${family ?: ""}"

/**
 * The Store gatekeeper. With a trial or a purchase it opens Fennarith; when
 * the trial has ended, or there is no license, its window stands in for the
 * program, with Buy, Check license again and Restore purchase.
 */
class StoreAccess(private val openMain: () -> JFrame) {
    val family: String? = StoreFiles.family
    val packaged: Boolean get() = family != null
    var license: StoreLicense? = null
        private set
    private var window: JFrame? = null
    private var checking = false
    private var failures = 0
    private var restoreReport: ((String) -> Unit)? = null
    private var asked = false
    private var popupOpen = false
    private var popupShownForStreak = false
    private val licenseCache = File(StoreFiles.stateDir, "store-license.json")
    private val reminderFile = File(StoreFiles.stateDir, "store-trial-reminder.json")

    private val gate = JFrame("Fennarith · Microsoft Store")
    private val heading = JLabel("Fennarith").apply { font = font.deriveFont(Font.BOLD, 24f) }
    private val message = JTextArea("Checking your Microsoft Store license…").apply {
        isEditable = false; lineWrap = true; wrapStyleWord = true; isOpaque = false
        font = font.deriveFont(17f)
    }
    private val buy = JButton("Buy Fennarith")
    private val checkAgain = JButton("Check license again")
    private val restore = JButton("Restore purchase")
    private val refreshTimer = Timer(1000) { check() }.apply { isRepeats = false }
    private val expirationTimer = Timer(1000) { checkExpiration() }
    private var updateTimer: Timer? = null
    private var updateFound = false
    private var updateNotified = false
    private var updateBusy = false

    fun start() {
        if (!packaged) {
            // The MSI build or a developer run: no Store license exists to check.
            window = openMain()
            return
        }
        buildGate()
        gate.isVisible = true
        check()
        expirationTimer.start()
    }

    private fun buildGate() {
        gate.isAlwaysOnTop = true
        gate.defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
        gate.addWindowListener(object : java.awt.event.WindowAdapter() {
            override fun windowClosing(e: java.awt.event.WindowEvent) { confirmClose() }
        })
        gate.minimumSize = Dimension(680, 440)
        gate.contentPane.add(JPanel(BorderLayout(0, 16)).apply {
            border = BorderFactory.createEmptyBorder(28, 32, 24, 32)
            add(heading, BorderLayout.NORTH)
            add(JScrollPane(message).apply { border = null; isOpaque = false; viewport.isOpaque = false }, BorderLayout.CENTER)
            add(JPanel(FlowLayout(FlowLayout.TRAILING, 10, 0)).apply {
                listOf(restore, checkAgain, buy).forEach { b ->
                    b.font = b.font.deriveFont(16f)
                    b.preferredSize = Dimension(b.preferredSize.width + 20, 42)
                    add(b)
                }
            }, BorderLayout.SOUTH)
        })
        buy.addActionListener { buy() }
        checkAgain.addActionListener { asked = true; check() }
        restore.addActionListener { restorePurchase(::restoreMessage) }
        gate.rootPane.defaultButton = buy
        gate.pack()
        gate.setLocationRelativeTo(null)
    }

    // ---- checking ----

    fun check() {
        if (checking || !packaged) return
        checking = true
        checkAgain.isEnabled = false
        val wait = StoreHealth.secondsUntilAllowed()
        if (wait > 2) {
            // Not the Store's turn yet; the trial's end date is still enforced locally.
            checking = false
            checkAgain.isEnabled = true
            val report = restoreReport.also { restoreReport = null }
            asked = false
            val at = java.time.LocalDateTime.now().plusSeconds(wait.toLong() + 1)
            val note = "The next Microsoft Store license check is at " +
                at.format(DateTimeFormatter.ofPattern(if (wait < 12 * 3600) "h:mm a" else "EEE MMM d, h:mm a")) + "."
            report?.invoke("$note Your purchase will be restored then if Microsoft Store confirms it.")
            if (window == null) message.text = note
            schedule((wait * 1000).toInt() + 1000)
            return
        }
        Thread({
            val result = StoreHealth.query("license")
            SwingUtilities.invokeLater {
                try { handle(result) } catch (e: Exception) { schedule(RETRY_MS[0]) }
            }
        }, "store-license").apply { isDaemon = true }.start()
    }

    /** Restore purchase: a fresh Store check whose outcome is reported to [report]. */
    fun restorePurchase(report: (String) -> Unit) {
        if (!packaged) {
            report("Restore purchase works in the Microsoft Store version of Fennarith. " +
                "This copy is not the Store package, so it has nothing to restore and every feature is already available.")
            return
        }
        restoreReport = report
        asked = true
        check()
    }

    private fun handle(result: StoreResult) {
        checking = false
        checkAgain.isEnabled = true
        val report = restoreReport.also { restoreReport = null }
        val wasAsked = asked.also { asked = false }
        if (!result.ok) {
            failures++
            report?.invoke("Could not verify your purchase. Connect to the internet, sign in to Microsoft Store, and try again.")
            if (license == null) {
                val cached = cachedLicense()
                if (cached != null) { license = cached; apply() }
                else if (window == null) message.text = "Could not check your Fennarith registration. Connect to the internet " +
                    "first, then check your license again, or continue to the Microsoft Store to purchase Fennarith."
            }
            val quiet = license?.status() == "trial" && trialQuiet(license, StoreFiles.readTrialStart(family))
            if (!(quiet && !wasAsked) && (wasAsked || !popupShownForStreak)) {
                popupShownForStreak = true
                registrationPopup(result.offline)
            }
            schedule(RETRY_MS[minOf(failures, RETRY_MS.size) - 1])
            return
        }
        failures = 0
        popupShownForStreak = false
        val found = StoreHealth.licenseFrom(result.fields)
        license = found
        cacheLicense(found)
        report?.invoke(if (found.status() == "purchased") "Purchase restored. Microsoft Store confirmed your full license."
            else "No purchase found. Sign in to Microsoft Store with the account you used to buy Fennarith.")
        apply()
        schedule(if (found.status() == "trial" || found.status() == "purchased") CHECK_OK_MS else CHECK_LOCKED_MS)
    }

    private fun schedule(ms: Int) {
        refreshTimer.stop()
        refreshTimer.initialDelay = ms
        refreshTimer.start()
    }

    private fun cacheLicense(found: StoreLicense) = StoreFiles.write(licenseCache, mapOf(
        "active" to found.active.toString(), "trial" to found.trial.toString(),
        "expiration" to found.expiration?.toString(), "productId" to found.productId, "family" to family,
    ))

    private fun cachedLicense(): StoreLicense? {
        val data = StoreFiles.read(licenseCache)
        if (data.isEmpty() || data["family"] != family) return null
        return StoreHealth.licenseFrom(data.mapValues { (k, v) -> if (k == "active" || k == "trial") v.lowercase() else v })
    }

    // ---- the trial and the license ----

    private fun checkExpiration() {
        if (window != null && license?.status() == "expired") { apply(); check() }
    }

    /** What the Settings page shows about the license, honouring the quiet trial days. */
    fun statusText(): String {
        if (!packaged) return "This copy is not the Microsoft Store package, so every feature is available without a license."
        val found = license ?: return "Checking your Microsoft Store license…"
        return when (found.status()) {
            "purchased" -> "Full version: Microsoft Store confirmed your purchase. Thank you!"
            "trial" -> if (trialQuiet(found, StoreFiles.readTrialStart(family))) "Licensed through Microsoft Store."
                else "Free trial: ${found.trialDaysLeft()} day(s) left · ends " + endsText(found)
            else -> "Not licensed."
        }
    }

    private fun endsText(found: StoreLicense) = found.expiration?.atZone(ZoneId.systemDefault())
        ?.format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")) ?: ""

    private fun apply() {
        val found = license ?: return
        when (val status = found.status()) {
            "trial", "purchased" -> {
                if (window == null) {
                    window = openMain()
                    gate.isVisible = false
                    startUpdateChecks()
                }
                if (status == "trial") {
                    val started = StoreFiles.recordTrialStart(family, found)
                    if (!trialQuiet(found, started)) {
                        // Day 30: the first day the trial is mentioned at all.
                        val days = found.trialDaysLeft() ?: 0
                        Timer(1500) { trialReminder(days) }.apply { isRepeats = false; start() }
                    }
                }
            }
            else -> {
                if (status == "expired") {
                    heading.text = "Your free trial has ended"
                    message.text = "Thank you for spending the last 30 days with Fennarith. We hope it has made " +
                        "algebra, calculus and every problem in between a little clearer.\n\n" +
                        "Buy Fennarith once and keep every tool: worked solutions with every step, the math " +
                        "keyboard, graphs, the Math Tutor and College Math.\n\n" +
                        "Your settings are all still here. Buy Fennarith and it picks up right where you left off.\n\n" +
                        "Already bought Fennarith? If this window reached you in error, check that you are " +
                        "connected to the internet, then choose Restore purchase."
                } else {
                    heading.text = "Get Fennarith"
                    message.text = "Get Fennarith from Microsoft Store to start a free trial or use a purchased license."
                }
                gate.rootPane.defaultButton = buy
                gate.isVisible = true
                gate.toFront()
                window?.let { w -> window = null; w.dispose() }
            }
        }
    }

    private fun trialReminder(days: Int) {
        val w = window ?: return
        if (popupOpen || trialQuiet(license, StoreFiles.readTrialStart(family))) return
        val today = LocalDate.now().toString()
        if (StoreFiles.read(reminderFile)["shown"] == today) return
        StoreFiles.write(reminderFile, mapOf("shown" to today))
        val whenText = when { days <= 0 -> "today"; days == 1 -> "tomorrow"; else -> "in $days days" }
        popupOpen = true
        try {
            val choice = JOptionPane.showOptionDialog(w,
                "Your 30-day free trial ends $whenText.\n\nBuy Fennarith in Microsoft Store to keep every tool without interruption.",
                "Fennarith free trial", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null,
                arrayOf("Buy Fennarith", "Later"), "Buy Fennarith")
            if (choice == 0) buy()
        } finally { popupOpen = false }
    }

    private fun registrationPopup(offline: Boolean) {
        if (popupOpen) return
        popupOpen = true
        val choice = try {
            val lines = mutableListOf<String>()
            if (offline) lines += "Microsoft Store could not be reached."
            lines += "Please connect to the internet first, then check your registration again, or continue to " +
                "the Microsoft Store to purchase Fennarith."
            if (window != null) lines += "Fennarith keeps running in the meantime."
            JOptionPane.showOptionDialog(window ?: gate, lines.joinToString("\n\n"),
                "Could not check your Fennarith registration", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, arrayOf("Close", "Restore purchase", "Continue to Microsoft Store", "Check registration again"),
                "Check registration again")
        } finally { popupOpen = false }
        when (choice) {
            1 -> restorePurchase(::restoreMessage)
            2 -> buy()
            3 -> { asked = true; check() }
        }
    }

    /** Closing the license window while it stands in for the program closes Fennarith. */
    private fun confirmClose() {
        if (window != null) { gate.isVisible = false; return }
        val choice = JOptionPane.showOptionDialog(gate,
            "Fennarith will close. Your settings are kept, and you can buy Fennarith in Microsoft Store at any time.",
            "Close Fennarith?", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
            arrayOf("Go back", "Close Fennarith"), "Go back")
        if (choice == 1) {
            refreshTimer.stop(); expirationTimer.stop(); updateTimer?.stop()
            gate.dispose()
            System.exit(0)
        }
    }

    fun restoreMessage(text: String) {
        JOptionPane.showMessageDialog(window ?: gate, text, "Fennarith · Restore purchase", JOptionPane.INFORMATION_MESSAGE)
    }

    private fun buy() {
        if (!openStore(purchaseUrl(family, license?.productId ?: ""))) {
            message.text = "Could not open Microsoft Store. Open it and search for Fennarith."
        }
    }

    // ---- Store updates: 15 s after start, then every 15 minutes, as in Duskarith ----

    private var updateDue = 0L

    private fun startUpdateChecks() {
        if (!packaged || updateTimer != null) return
        updateDue = System.currentTimeMillis() + UPDATE_FIRST_MS
        updateTimer = Timer(5000) { updateTick() }.apply { start() }
    }

    private fun updateTick() {
        if (updateNotified || window == null) return
        if (updateFound) { updateNotified = true; showUpdate(); return }
        if (updateBusy || System.currentTimeMillis() < updateDue || StoreHealth.secondsUntilAllowed() > 0) return
        updateBusy = true
        Thread({
            val r = StoreHealth.query("updates")
            SwingUtilities.invokeLater {
                updateBusy = false
                updateDue = System.currentTimeMillis() + UPDATE_EVERY_MS
                if (r.ok && (r.fields["updates"]?.toIntOrNull() ?: 0) > 0) updateFound = true
            }
        }, "store-updates").apply { isDaemon = true }.start()
    }

    /** Manual check from Settings: reports the outcome either way. */
    fun checkForUpdatesNow(report: (String) -> Unit) {
        if (!packaged) {
            report("Updates come from Microsoft Store for the Store version of Fennarith. This copy is not the Store package.")
            return
        }
        Thread({
            val r = StoreHealth.query("updates")
            SwingUtilities.invokeLater {
                when {
                    !r.ok -> report("Could not reach Microsoft Store to check for updates. Connect to the internet and try again.")
                    (r.fields["updates"]?.toIntOrNull() ?: 0) > 0 -> { updateNotified = true; showUpdate() }
                    else -> report("Fennarith is up to date.")
                }
            }
        }, "store-updates-now").apply { isDaemon = true }.start()
    }

    private fun showUpdate() {
        val w = window ?: return
        val choice = JOptionPane.showOptionDialog(w,
            "Open Microsoft Store to install it. Your work carries on until Fennarith restarts for the update.",
            "A new version of Fennarith is available", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null,
            arrayOf("Later", "Open Microsoft Store"), "Open Microsoft Store")
        if (choice == 1) openStore("ms-windows-store://downloadsandupdates")
    }
}
