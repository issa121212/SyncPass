package com.rojas.syncpass

import android.app.Activity
import android.app.Application
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.rojas.syncpass.domain.model.*
import com.rojas.syncpass.ui.home.HomeScreen
import com.rojas.syncpass.ui.home.HomeUiState
import com.rojas.syncpass.ui.home.ProyectoDialog
import com.rojas.syncpass.ui.event.EventoEditorDialog
import com.rojas.syncpass.ui.theme.SyncPassTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

/** Datos ficticios, sin repositorios ni llamadas a la API. Recrea la Activity real. */
class ResponsiveFormsUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private var eventForm = false
    private var homeForm = false
    private var creations = 0
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val callbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityPostCreated(activity: Activity, state: Bundle?) {
            if (activity !is MainActivity) return
            creations++
            activity.setContent { SyncPassTheme {
                if (homeForm) HomeScreen(
                    HomeUiState(perfil = Perfil(usuarioId = 8, nombre = "Ana", email = "qa@example.com", roles = "DOCENTE", qrContenido = "")),
                    {}, {}, {}, {}, { _, _, _, _, _, _ -> }, { _, _, _, _, _, _, _, _, _, _ -> }, {}
                ) else if (eventForm) EventoEditorDialog(
                    listOf(Proyecto(1, "Huerto", null, null, null, null, null, "PLANIFICADO", "Ana", null, 8)), {}, {},
                    inicial = Evento(7, 1, "Huerto", "Taller", "Descripción", "2026-12-04T14:00:45.123",
                        5, 2, 0, null, null, null, null, 200, "EVENTO_7", "PROGRAMADO", false, false, false, null)
                ) else ProyectoDialog({}, { _, _, _, _, _, _ -> })
            } }
        }
        override fun onActivityCreated(a: Activity, b: Bundle?) {}
        override fun onActivityStarted(a: Activity) {}
        override fun onActivityResumed(a: Activity) {}
        override fun onActivityPaused(a: Activity) {}
        override fun onActivityStopped(a: Activity) {}
        override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
        override fun onActivityDestroyed(a: Activity) {}
    }
    private val host = object : ExternalResource() {
        override fun before() {
            val automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
            automation.serviceInfo = automation.serviceInfo.apply {
                flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            }
            application.registerActivityLifecycleCallbacks(callbacks)
        }
        override fun after() { application.unregisterActivityLifecycleCallbacks(callbacks) }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(host).around(compose)

    private fun rotate() {
        val before = creations
        compose.activityRule.scenario.onActivity {
            it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        compose.waitUntil(15_000) { creations > before }
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity {
            assertEquals(Configuration.ORIENTATION_LANDSCAPE, it.resources.configuration.orientation)
        }
    }

    @Test fun projectDraftSurvivesActualRotation() {
        compose.onNodeWithText("Nombre *").performTextInput("Proyecto de prueba")
        compose.onNodeWithText("Descripción").performTextInput("Borrador sin enviar")
        rotate()
        compose.onNodeWithText("Proyecto de prueba").assertExists()
        compose.onNodeWithText("Borrador sin enviar").assertExists()
        compose.onNodeWithText("Guardar").assertIsDisplayed().assertIsEnabled()
    }

    @Test fun homeKeepsProjectEditorOpenAfterRotation() {
        compose.runOnIdle { homeForm = true }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Nuevo proyecto").performScrollTo().performClick()
        compose.onNodeWithText("Nombre *").performTextInput("Borrador desde inicio")
        rotate()
        compose.onNodeWithText("Nuevo proyecto comunitario").assertIsDisplayed()
        compose.onNodeWithText("Borrador desde inicio").assertExists()
    }

    @Test fun eventStepAndDraftSurviveActualRotation() {
        compose.runOnIdle { eventForm = true }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Nombre *").performTextReplacement("Evento editado")
        compose.onNodeWithText("Siguiente").performClick()
        rotate()
        compose.onNodeWithText("Editar evento · 2/3").assertIsDisplayed()
        compose.onNodeWithText("Atrás").performClick()
        compose.onNodeWithText("Evento editado").assertExists()
    }

    @Test fun largeTextAndRealKeyboardKeepProjectActionsAccessible() {
        compose.activityRule.scenario.onActivity {
            org.junit.Assume.assumeTrue("Requiere emulador preparado con font_scale >= 1.5", it.resources.configuration.fontScale >= 1.5f)
        }
        compose.onNodeWithText("Nombre *").performClick().performTextInput("Accesibilidad")
        compose.waitUntil(10_000) {
            // El diálogo tiene su propia ventana; comprobar el foco de la Activity no basta.
            val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.windows.any { it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        }
        compose.onNodeWithText("Guardar").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithText("Fin (AAAA-MM-DD)").performScrollTo().assertIsDisplayed()
    }
}
