package com.davi.dev.scannermlkit

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.repository.BillingEvent
import com.davi.dev.scannermlkit.domain.repository.BillingRepository
import com.davi.dev.scannermlkit.domain.repository.Plan
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.PdfWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.junit.Assert.fail
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

fun app(): Application = ApplicationProvider.getApplicationContext()

fun Application.clearPdfs() {
    filesDir.listFiles()?.forEach { it.delete() }
}

/** Writes a PDF into the app files dir; each page gets a distinct width so order can be checked. */
fun Application.pdf(
    name: String,
    vararg widths: Float,
): File = File(filesDir, name).also { file ->
    PdfDocument(PdfWriter(file)).use { doc -> widths.forEach { doc.addNewPage(PageSize(it, 200f)) } }
}

fun File.uri(): Uri = Uri.fromFile(this)

fun File.widths(): List<Float> = PdfDocument(PdfReader(this)).use { d -> (1..d.numberOfPages).map { d.getPage(it).pageSize.width } }

/** Collects a [SharedFlow] from the moment it is created (the view models emit without replay). */
class Collector<T>(
    flow: SharedFlow<T>,
) {
    val items = CopyOnWriteArrayList<T>()
    private val job = CoroutineScope(Dispatchers.Unconfined).launch { flow.collect { items += it } }

    fun stop() = job.cancel()
}

/** View models work on Dispatchers.IO and post to the main looper, which Robolectric only runs when told to. */
fun waitUntil(
    timeoutMs: Long = 10_000,
    condition: () -> Boolean,
) {
    val end = System.currentTimeMillis() + timeoutMs
    while (!condition()) {
        shadowOf(Looper.getMainLooper()).idle()
        if (System.currentTimeMillis() > end) fail("condition not met in ${timeoutMs}ms")
        Thread.sleep(20)
    }
}

/** In-memory [UsageRepository] with the real limits, so view model tests do not touch Room or Supabase. */
class FakeUsageRepository(
    used: Map<Feature, Int> = emptyMap(),
    var signedInWithGoogle: Boolean = true,
) : UsageRepository {
    private val usedByFeature = MutableStateFlow(used)
    val registered = CopyOnWriteArrayList<Feature>()

    private fun left(feature: Feature) = (feature.freeUses - (usedByFeature.value[feature] ?: 0)).coerceAtLeast(0)

    override fun remaining(feature: Feature): Flow<Int?> = usedByFeature.map { if (signedInWithGoogle) left(feature) else null }

    override suspend fun check(feature: Feature) = when {
        !signedInWithGoogle -> UseCheck.LOGIN_REQUIRED
        left(feature) > 0 -> UseCheck.ALLOWED
        else -> UseCheck.LIMIT_REACHED
    }

    override suspend fun registerUse(feature: Feature) {
        registered += feature
        usedByFeature.value += feature to ((usedByFeature.value[feature] ?: 0) + 1)
    }

    override suspend fun refresh() = Unit
}

class FakeBillingRepository(
    var owned: Boolean = false,
    var offered: Plan? = Plan("R$ 4,99", trialDays = 7),
) : BillingRepository {
    private val premium = MutableStateFlow(false)
    override val isPremium: StateFlow<Boolean> = premium
    val billingEvents = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 4)
    override val events: Flow<BillingEvent> = billingEvents
    val purchasedBy = CopyOnWriteArrayList<String>()
    var canOpenSheet = true

    override suspend fun refresh(): Boolean {
        premium.value = owned
        return owned
    }

    override suspend fun plan() = offered

    override suspend fun purchase(
        activity: Activity,
        userId: String,
    ): Boolean {
        purchasedBy += userId
        return canOpenSheet
    }
}
