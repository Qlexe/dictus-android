package dev.pivisolutions.dictus.model

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

/**
 * The catalog's descriptions and quality labels are string resources (#236): an English UI
 * reads English, a Ukrainian or Russian UI reads translated strings.
 */
@RunWith(RobolectricTestRunner::class)
class ModelCatalogStringsTest {

    private fun contextIn(locale: Locale): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    private fun descriptions(context: Context) = ModelCatalog.ALL.associate { it.key to context.getString(it.descriptionRes) }

    private fun qualityLabels(context: Context) = ModelCatalog.ALL.associate { it.key to context.getString(it.qualityLabelRes) }

    @Test
    fun `descriptions resolve in English`() {
        assertEquals(
            mapOf(
                "tiny" to "Fast and light",
                "base" to "Accurate and balanced",
                "small" to "High accuracy",
                "small-q5_1" to "Best trade-off",
                "medium-q5_0" to "Best accuracy",
                "parakeet-ctc-110m-int8" to "Fast and accurate",
                "parakeet-tdt-0.6b-v3" to "Automatic language detection",
            ),
            descriptions(contextIn(Locale.ENGLISH)),
        )
    }

    @Test
    fun `descriptions resolve in Ukrainian`() {
        assertEquals(
            mapOf(
                "tiny" to "Швидка й легка",
                "base" to "Точна й збалансована",
                "small" to "Висока точність",
                "small-q5_1" to "Найкращий компроміс",
                "medium-q5_0" to "Найвища точність",
                "parakeet-ctc-110m-int8" to "Швидка й точна",
                "parakeet-tdt-0.6b-v3" to "Автоматичне визначення мови",
            ),
            descriptions(contextIn(Locale("uk"))),
        )
    }

    @Test
    fun `descriptions resolve in Russian`() {
        assertEquals(
            mapOf(
                "tiny" to "Быстрая и лёгкая",
                "base" to "Точная и сбалансированная",
                "small" to "Высокая точность",
                "small-q5_1" to "Лучший компромисс",
                "medium-q5_0" to "Наивысшая точность",
                "parakeet-ctc-110m-int8" to "Быстрая и точная",
                "parakeet-tdt-0.6b-v3" to "Автоматическое определение языка",
            ),
            descriptions(contextIn(Locale("ru"))),
        )
    }

    @Test
    fun `quality labels resolve in English, Ukrainian and Russian`() {
        assertEquals(
            mapOf(
                "tiny" to "Fast", "base" to "Balanced", "small" to "Accurate", "small-q5_1" to "Accurate",
                "medium-q5_0" to "Accurate", "parakeet-ctc-110m-int8" to "Fast", "parakeet-tdt-0.6b-v3" to "Premium",
            ),
            qualityLabels(contextIn(Locale.ENGLISH)),
        )
        assertEquals(
            mapOf(
                "tiny" to "Швидка", "base" to "Збалансована", "small" to "Точна", "small-q5_1" to "Точна",
                "medium-q5_0" to "Точна", "parakeet-ctc-110m-int8" to "Швидка", "parakeet-tdt-0.6b-v3" to "Преміум",
            ),
            qualityLabels(contextIn(Locale("uk"))),
        )
        assertEquals(
            mapOf(
                "tiny" to "Быстрая", "base" to "Сбалансированная", "small" to "Точная", "small-q5_1" to "Точная",
                "medium-q5_0" to "Точная", "parakeet-ctc-110m-int8" to "Быстрая", "parakeet-tdt-0.6b-v3" to "Премиум",
            ),
            qualityLabels(contextIn(Locale("ru"))),
        )
    }
}
