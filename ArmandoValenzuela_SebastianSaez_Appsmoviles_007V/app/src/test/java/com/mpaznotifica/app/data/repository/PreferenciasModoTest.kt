package com.mpaznotifica.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs

/**
 * Preferencia del modo (local / servidor) en SharedPreferences. Las preferencias se simulan con un
 * mapa en memoria: no hace falta un dispositivo ni Robolectric.
 */
class PreferenciasModoTest : FunSpec({

    val almacen = mutableMapOf<String, Any>()

    fun contextoFalso(): Context {
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putBoolean(any(), any()) } answers {
            almacen[firstArg()] = secondArg<Boolean>()
            editor
        }
        every { editor.apply() } just Runs

        val prefs = mockk<SharedPreferences>(relaxed = true)
        every { prefs.edit() } returns editor
        every { prefs.contains(any()) } answers { almacen.containsKey(firstArg()) }
        every { prefs.getBoolean(any(), any()) } answers {
            (almacen[firstArg()] as? Boolean) ?: secondArg()
        }

        val contexto = mockk<Context>(relaxed = true)
        every { contexto.applicationContext } returns contexto
        every { contexto.getSharedPreferences(any(), any()) } returns prefs
        return contexto
    }

    beforeTest { almacen.clear() }

    test("sin elección guardada vale el valor inicial de compilación (local)") {
        val preferencia = PreferenciasModo(contextoFalso(), inicialLocal = true)
        preferencia.esLocal() shouldBe true
        preferencia.modoLocal.value shouldBe true
    }

    test("sin elección guardada vale el valor inicial de compilación (servidor)") {
        val preferencia = PreferenciasModo(contextoFalso(), inicialLocal = false)
        preferencia.esLocal() shouldBe false
    }

    test("cambiar guarda la elección y actualiza el estado observable") {
        val contexto = contextoFalso()
        val preferencia = PreferenciasModo(contexto, inicialLocal = true)
        preferencia.cambiar(local = false)
        preferencia.esLocal() shouldBe false
        preferencia.modoLocal.value shouldBe false
    }

    test("una nueva instancia recupera la elección guardada") {
        val contexto = contextoFalso()
        PreferenciasModo(contexto, inicialLocal = true).cambiar(local = false)
        PreferenciasModo(contexto, inicialLocal = true).esLocal() shouldBe false
    }
})
