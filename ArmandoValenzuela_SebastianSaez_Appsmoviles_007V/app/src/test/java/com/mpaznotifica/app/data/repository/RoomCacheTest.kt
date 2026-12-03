package com.mpaznotifica.app.data.repository

import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.local.aEntidad
import com.mpaznotifica.app.model.CanalDespacho
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first

/** Caché local en Room (RoomCache) probada con DAO mockeados: lecturas, escrituras y transacciones. */
class RoomCacheTest : FunSpec({

    lateinit var base: BaseRoomFalsa
    lateinit var cache: RoomCache

    beforeTest {
        base = BaseRoomFalsa()
        instalarTransaccion()
        cache = RoomCache(base.db)
    }

    afterTest { desinstalarTransaccion() }

    context("lecturas que alimentan las pantallas") {
        test("usuarios se convierten a modelo") {
            cache.usuarios.first().map { it.id } shouldBe MockData.usuarios.map { it.id }
        }

        test("talleres se convierten a modelo") {
            cache.talleres.first().map { it.id } shouldBe MockData.talleres.map { it.id }
        }

        test("estudiantes incluyen sus talleres inscritos") {
            val estudiantes = cache.estudiantes.first()
            estudiantes.map { it.id } shouldBe MockData.estudiantes.map { it.id }
            val conTalleres = estudiantes.first { it.talleresIds.isNotEmpty() }
            conTalleres.talleresIds shouldBe MockData.estudiantes.first { it.id == conTalleres.id }.talleresIds
        }

        test("apoderados reciben sus pupilos") {
            val apoderados = cache.apoderados.first()
            val ap = MockData.apoderados.first()
            apoderados.first { it.id == ap.id }.pupilosIds.toSet() shouldBe ap.pupilosIds.toSet()
        }

        test("comunicaciones y envíos se convierten a modelo") {
            cache.comunicaciones.first() shouldHaveSize MockData.comunicados.size
            cache.envios.first() shouldHaveSize MockData.envios.size
        }
    }

    context("asegurarDatosIniciales") {
        test("con base vacía inserta todos los datos de ejemplo una sola vez") {
            coEvery { base.usuarioDao.contar() } returns 0
            cache.asegurarDatosIniciales()
            cache.asegurarDatosIniciales() // la segunda llamada no vuelve a sembrar

            coVerify(exactly = 1) { base.usuarioDao.insertarTodos(MockData.usuarios.map { it.aEntidad() }) }
            coVerify(exactly = 1) { base.apoderadoDao.insertarTodos(MockData.apoderados.map { it.aEntidad() }) }
            coVerify(exactly = 1) { base.estudianteDao.insertarTalleres(any()) }
            coVerify(exactly = 1) { base.estudianteDao.insertarEstudiantes(any()) }
            coVerify(exactly = 1) { base.estudianteDao.insertarInscripciones(any()) }
            coVerify(exactly = 1) { base.comunicacionDao.insertarEnvios(any()) }
        }

        test("con datos ya existentes no siembra nada") {
            coEvery { base.usuarioDao.contar() } returns 5
            cache.asegurarDatosIniciales()
            coVerify(exactly = 0) { base.usuarioDao.insertarTodos(any()) }
        }
    }

    context("restablecer") {
        test("borra la bitácora local y vuelve a cargar los datos de ejemplo") {
            cache.restablecer()
            coVerify(exactly = 1) { base.comunicacionDao.borrarEnvios() }
            coVerify(exactly = 1) { base.comunicacionDao.borrarComunicaciones() }
            coVerify(exactly = 1) { base.apoderadoDao.upsertTodos(MockData.apoderados.map { it.aEntidad() }) }
            coVerify(exactly = MockData.comunicados.size) { base.comunicacionDao.insertar(any()) }
        }
    }

    context("buscarUsuario") {
        test("ignora espacios en el correo y devuelve el usuario") {
            val u = MockData.usuarios.first()
            coEvery { base.usuarioDao.buscarPorUsuario(u.usuario) } returns u.aEntidad()
            cache.buscarUsuario("  ${u.usuario}  ")?.id shouldBe u.id
        }

        test("correo desconocido devuelve null") {
            coEvery { base.usuarioDao.buscarPorUsuario(any()) } returns null
            cache.buscarUsuario("nadie@ejemplo.cl") shouldBe null
        }
    }

    context("guardarReferencia") {
        val referencia = ReferenciaRemota(
            usuarios = MockData.usuarios,
            talleres = MockData.talleres,
            estudiantes = MockData.estudiantes.map {
                EstudianteRemoto(it, MockData.apoderados.first { ap -> it.id in ap.pupilosIds }.id)
            },
            apoderados = MockData.apoderados
        )

        test("actualiza usuarios existentes sin insertarlos de nuevo") {
            coEvery { base.usuarioDao.actualizarDatos(any(), any(), any(), any(), any()) } returns 1
            cache.guardarReferencia(referencia)
            coVerify(exactly = 0) { base.usuarioDao.insertarTodos(any()) }
            coVerify(exactly = MockData.usuarios.size) {
                base.usuarioDao.actualizarDatos(any(), any(), any(), any(), any())
            }
        }

        test("inserta usuarios que no existían localmente") {
            coEvery { base.usuarioDao.actualizarDatos(any(), any(), any(), any(), any()) } returns 0
            cache.guardarReferencia(referencia)
            coVerify(exactly = MockData.usuarios.size) { base.usuarioDao.insertarTodos(any()) }
        }

        test("reemplaza apoderados, talleres, estudiantes e inscripciones") {
            coEvery { base.usuarioDao.actualizarDatos(any(), any(), any(), any(), any()) } returns 1
            cache.guardarReferencia(referencia)
            coVerify(exactly = 1) { base.apoderadoDao.upsertTodos(any()) }
            coVerify(exactly = 1) { base.estudianteDao.upsertTalleres(any()) }
            coVerify(exactly = 1) { base.estudianteDao.upsertEstudiantes(any()) }
            coVerify(atLeast = 1) { base.estudianteDao.borrarInscripcionesDe(any()) }
            coVerify(exactly = 1) { base.estudianteDao.insertarInscripciones(any()) }
        }
    }

    context("reemplazarBitacora") {
        test("vacía y vuelve a llenar la bitácora local con lo que entregó el servidor") {
            cache.reemplazarBitacora(MockData.comunicados, MockData.envios)
            coVerify(exactly = 1) { base.comunicacionDao.borrarEnvios() }
            coVerify(exactly = 1) { base.comunicacionDao.borrarComunicaciones() }
            coVerify(exactly = MockData.comunicados.size) { base.comunicacionDao.insertar(any()) }
            coVerify(exactly = 1) { base.comunicacionDao.insertarEnvios(MockData.envios.map { it.aEntidad() }) }
        }
    }

    context("guardarRegistro y guardarCanal") {
        test("guardarRegistro inserta el comunicado y sus envíos ignorando duplicados") {
            val c = MockData.comunicados.first()
            val envios = MockData.envios.filter { it.comunicacionId == c.id }
            cache.guardarRegistro(c, envios)
            coVerify(exactly = 1) { base.comunicacionDao.insertarOIgnorar(c.aEntidad()) }
            coVerify(exactly = 1) { base.comunicacionDao.insertarEnviosOIgnorar(envios.map { it.aEntidad() }) }
        }

        test("guardarCanal devuelve true si el apoderado existe") {
            coEvery { base.apoderadoDao.actualizarCanal(any(), any()) } returns 1
            cache.guardarCanal("AP1", CanalDespacho.SMS) shouldBe true
            coVerify(exactly = 1) { base.apoderadoDao.actualizarCanal("AP1", "SMS") }
        }

        test("guardarCanal devuelve false si el apoderado no existe") {
            coEvery { base.apoderadoDao.actualizarCanal(any(), any()) } returns 0
            cache.guardarCanal("NO-EXISTE", CanalDespacho.EMAIL) shouldBe false
        }
    }
})
