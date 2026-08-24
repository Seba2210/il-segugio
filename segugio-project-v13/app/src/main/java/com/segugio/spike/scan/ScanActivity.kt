package com.segugio.spike.scan

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore

/**
 * Schermata di scansione animata (vedi brief, sezione 9bis).
 *
 * Il ritardo tra un'app e l'altra è VOLUTO e cosmetico: il confronto vero
 * con la baseline è quasi istantaneo, ma mostrarlo tutto insieme non
 * comunicherebbe che il Segugio sta "lavorando" con calma. Non va rimosso
 * pensando sia un problema di performance.
 */
class ScanActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var rows: MutableList<ScanRow>
    private lateinit var currentApps: List<AppInfoLite>
    private lateinit var adapter: ScanAdapter
    private var currentIndex = -1
    private var mascotAnimator: Animator? = null

    // Ritmo rallentato rispetto a prima (era 500ms fissi), con una leggera
    // variazione casuale: fa sembrare che ogni app richieda un controllo
    // leggermente diverso, invece di un ritmo meccanico sempre identico.
    private fun nextDelayMillis(): Long = (900L..1400L).random()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)

        currentApps = AppRepository.getVisibleApps(this)
        val knownPackages = BaselineStore.getKnownPackages(this)
        val isFirstScan = !BaselineStore.hasBaseline(this)

        rows = currentApps
            .map { app ->
                val isKnown = isFirstScan || knownPackages.contains(app.packageName)
                ScanRow(app = app, status = RowStatus.WAITING, isKnownForSummary = isKnown)
            }
            .toMutableList()

        adapter = ScanAdapter(this, rows)
        findViewById<ListView>(R.id.listApps).adapter = adapter

        // NOTA: la baseline viene salvata solo a scansione COMPLETATA (vedi
        // showSummary()), non qui: se l'utente chiude l'app a metà scansione,
        // la baseline non deve restare corrotta/parziale.

        startMascotAnimation()
        handler.postDelayed(::advanceScan, 400L)
    }

    /**
     * Fa camminare per davvero la mascotte avanti e indietro, invece del
     * vecchio effetto scala+rotazione che finiva per sembrare un dondolio
     * sul posto. Usa l'immagine che raffigura già il Segugio a metà passo
     * (ic_segugio_mascot_scanning): la facciamo scorrere a destra e a
     * sinistra, capovolta quando cambia direzione, con un piccolo rimbalzo
     * verticale che simula i passi. Si ferma da sola quando il controllo è
     * completato (vedi showSummary()).
     */
    private fun startMascotAnimation() {
        val mascot = findViewById<ImageView>(R.id.imgSegugioMascot)
        val density = resources.displayMetrics.density
        val walkDistance = 60f * density

        val pace = ObjectAnimator.ofFloat(mascot, "translationX", 0f, walkDistance).apply {
            duration = 1500
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        // Ribalta la mascotte ad ogni cambio di direzione, così sembra
        // voltarsi invece di scivolare lateralmente sempre nella stessa posa.
        var facingRight = true
        pace.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationRepeat(animation: Animator) {
                facingRight = !facingRight
                mascot.scaleX = if (facingRight) 1f else -1f
            }
        })

        val bounce = ObjectAnimator.ofFloat(mascot, "translationY", 0f, -6f * density).apply {
            duration = 220
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val set = AnimatorSet()
        set.playTogether(pace, bounce)
        set.start()

        mascotAnimator = set
    }

    private fun stopMascotAnimation() {
        mascotAnimator?.cancel()
        mascotAnimator = null
        findViewById<ImageView>(R.id.imgSegugioMascot).apply {
            translationX = 0f
            translationY = 0f
            scaleX = 1f
            scaleY = 1f
            rotation = 0f
        }
    }

    private fun advanceScan() {
        if (currentIndex in rows.indices) {
            rows[currentIndex].status =
                if (rows[currentIndex].isKnownForSummary) RowStatus.OK else RowStatus.FLAGGED
        }
        currentIndex++

        if (currentIndex < rows.size) {
            rows[currentIndex].status = RowStatus.ACTIVE
            adapter.notifyDataSetChanged()
            findViewById<ListView>(R.id.listApps).smoothScrollToPosition(currentIndex)
            handler.postDelayed(::advanceScan, nextDelayMillis())
        } else {
            adapter.notifyDataSetChanged()
            showSummary()
        }
    }

    private fun showSummary() {
        stopMascotAnimation()
        findViewById<TextView>(R.id.txtScanStatus).text = getString(R.string.scan_completed)

        // Salviamo la baseline solo ora che la scansione è davvero completata.
        BaselineStore.saveBaseline(this, currentApps)

        val unknownApps = rows.filter { !it.isKnownForSummary }

        // Il Segugio cambia espressione in base all'esito: resta vigile se
        // tutto è in ordine, passa a un'espressione allerta se ha trovato
        // qualcosa di sospetto durante la scansione.
        findViewById<ImageView>(R.id.imgSegugioMascot).setImageResource(
            if (unknownApps.isEmpty()) R.drawable.ic_segugio_mascot_scanning
            else R.drawable.ic_segugio_mascot_alert
        )

        val summaryText = if (unknownApps.isEmpty()) {
            getString(R.string.scan_summary_all_known, rows.size)
        } else {
            getString(
                R.string.scan_summary_unknown_found,
                rows.size,
                unknownApps.size,
                unknownApps.joinToString(", ") { it.app.appName }
            )
        }

        DiaryStore.addEntry(
            this,
            summaryText,
            if (unknownApps.isEmpty()) DiaryEntry.Tone.CALM else DiaryEntry.Tone.ALERT
        )

        findViewById<TextView>(R.id.txtSummary).apply {
            text = summaryText
            visibility = TextView.VISIBLE
        }
        findViewById<Button>(R.id.btnDone).apply {
            visibility = Button.VISIBLE
            setOnClickListener { finish() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        mascotAnimator?.cancel()
    }
}
