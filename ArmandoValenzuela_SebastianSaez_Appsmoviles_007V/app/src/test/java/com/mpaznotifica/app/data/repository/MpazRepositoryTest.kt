package com.mpaznotifica.app.data.repository

import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.local.aEntidad
import com.mpaznotifica.app.model.CanalDespacho
import com.mpaznotifica.app.model.EnvioDestinatario
import com.mpaznotifica.app.model.EstadoEnvio
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first

/**
 * Repositorio (MpazRepository) en su parte local: flujos de lectura, siembra inicial, registro de
 * envíos y cambio de canal, todo sobre DAO mockeados. Las funciones de API quedan fuera hasta
 * que se implementen los TODO(E3-6 a E3-8).
 */
class MpazRepositoryTest : FunSpec({

    lateinit var base: BaseRoomFalsa
    lateinit var repo: MpazRepository

    beforeTest {
        base = BaseRoomFalsa()
        instalarTransaccion()
        repo = MpazRepository(base.db)
    }

    afterTest { desinstalarTransaccion() }

    context("flujos de lectura") {
        test("usuarios, talleres, apoderados, comunicaciones y envíos entregan los datos de la base") {
            repo.usuarios.first() shouldHaveSize MockData.usuarios.size
            repo.talleres.first() shouldHaveSize MockData.talleres.size
            repo.apoderados.first() shouldHaveSize MockData.apoderados.size
            repo.comunicaciones.first() shouldHaveSize MockData.comunicados.size
            repo.envios.first() shouldHaveSize MockData.envios.size
        }

        test("estudiantes combinan datos e inscripciones a talleres") {
            val estudiantes = repo.estudiantes.first()
            estudiantes shouldHaveSize MockData.estudiantes.size
            val conTalleres = estudiantes.first { it.talleresIds.isNotEmpty() }
            conTalleres.talleresIds shouldBe MockData.estudiantes.first { it.id == conTalleres.id }.talleresIds
        }
    }

    context("asegurarDatosIniciales") {
        test("siembra la base vacía una sola vez") {
            coEvery { base.usuarioDao.contar() } returns 0
            repo.asegurarDatosIniciales()
            repo.asegurarDatosIniciales()
            coVerify(exactly = 1) { base.usuarioDao.insertarTodos(MockData.usuarios.map { it.aEntidad() }) }
            coVerify(exactly = 1) { base.comunicacionDao.insertarEnvios(any()) }
        }

        test("si ya hay usuarios no vuelve a sembrar") {
            coEvery { base.usuarioDao.contar() } returns 3
            repo.asegurarDatosIniciales()
            coVerify(exactly = 0) { base.usuarioDao.insertarTodos(any()) }
        }
    }

    context("buscarUsuario") {
        test("ignora espacios y devuelve el usuario") {
            val u = MockData.usuarios.first()
            coEvery { base.usuarioDao.buscarPorUsuario(u.usuario) } returns u.aEntidad()
            repo.buscarUsuario("  ${u.usuario} ")?.id shouldBe u.id
        }

        test("usuario inexistente devuelve null") {
            coEvery { base.usuarioDao.buscarPorUsuario(any()) } returns null
            repo.buscarUsuario("nadie") shouldBe null
        }
    }

    context("registrarEnvio") {
        val comunicacion = MockData.comunicados.first()
        val envios = MockData.envios.filter { it.comunicacionId == comunicacion.id }

        test("guarda el comunicado y sus envíos en una transacción") {
            repo.registrarEnvio(comunicacion, envios)
            coVerify(exactly = 1) { base.comunicacionDao.insertar(comunicacion.aEntidad()) }
            coVerify(exactly = 1) { base.comunicacionDao.insertarEnvios(envios.map { it.aEntidad() }) }
        }

        test("rechaza envíos que no pertenecen al comunicado") {
            val ajeno = EnvioDestinatario("X", "OTRO", "AP1", CanalDespacho.EMAIL, EstadoEnvio.DESPACHADO)
            shouldThrow<IllegalArgumentException> {
                repo.registrarEnvio(comunicacion, listOf(ajeno))
            }
            coVerify(exactly = 0) { base.comunicacionDao.insertar(any()) }
        }
    }

    context("actualizarCanalPreferente") {
        test("devuelve true cuando el DAO actualiza una fila") {
            coEvery { base.apoderadoDao.actualizarCanal("AP1", "WHATSAPP") } returns 1
            repo.actualizarCanalPreferente("AP1", CanalDespacho.WHATSAPP) shouldBe true
        }

        test("devuelve false cuando el apoderado no existe") {
            coEvery { base.apoderadoDao.actualizarCanal(any(), any()) } returns 0
            repo.actualizarCanalPreferente("NO-EXISTE", CanalDespacho.SMS) shouldBe false
        }
    }
})
