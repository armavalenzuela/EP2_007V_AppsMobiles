package com.mpaznotifica.app.data.repository

import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.remote.ApiResult
import com.mpaznotifica.app.data.remote.CausaError
import com.mpaznotifica.app.data.remote.MensajeriaApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/** Modo servidor (FuenteServidor): delega en el repositorio y no completa lo que está pendiente. */
class FuenteServidorTest : FunSpec({

    lateinit var repositorio: MpazRepository
    lateinit var fuente: FuenteServidor

    beforeTest {
        repositorio = mockk(relaxed = true)
        every { repositorio.usuarios } returns flowOf(MockData.usuarios)
        every { repositorio.talleres } returns flowOf(MockData.talleres)
        every { repositorio.apoderados } returns flowOf(MockData.apoderados)
        fuente = FuenteServidor(repositorio) { mockk<MensajeriaApi>() }
    }

    test("no es local y expone los flujos del repositorio") {
        fuente.esLocal shouldBe false
        fuente.usuarios.first() shouldBe MockData.usuarios
        fuente.talleres.first() shouldBe MockData.talleres
        fuente.apoderados.first() shouldBe MockData.apoderados
    }

    test("mensajeria() entrega la API de mensajería creada por el selector") {
        val api = mockk<MensajeriaApi>()
        val propia = FuenteServidor(repositorio) { api }
        propia.mensajeria() shouldBe api
    }

    test("asegurarDatosIniciales y buscarUsuario delegan en el repositorio") {
        fuente.asegurarDatosIniciales()
        coEvery { repositorio.buscarUsuario("x@y.cl") } returns null
        fuente.buscarUsuario("x@y.cl") shouldBe null
        coVerify(exactly = 1) { repositorio.asegurarDatosIniciales() }
    }

    test("iniciarSesion, cerrarSesion y sincronizar delegan en el repositorio") {
        coEvery { repositorio.iniciarSesionRemoto("u", "c") } returns ApiResult.Success(mockk(relaxed = true))
        fuente.iniciarSesion("u", "c").shouldBeInstanceOf<ApiResult.Success<*>>()
        fuente.cerrarSesion("token")
        coEvery { repositorio.sincronizar() } returns ApiResult.Success(Unit)
        fuente.sincronizar().shouldBeInstanceOf<ApiResult.Success<Unit>>()
        coVerify(exactly = 1) { repositorio.cerrarSesionRemota("token") }
    }

    test("restablecer no aplica en modo servidor y devuelve un error local") {
        val resultado = fuente.restablecer()
        val error = resultado.shouldBeInstanceOf<ApiResult.Error>()
        error.causa shouldBe CausaError.LOCAL
    }
})
