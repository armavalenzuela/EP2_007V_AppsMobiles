package com.mpaznotifica.app.data.repository

import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.local.AppDatabase
import com.mpaznotifica.app.data.local.ApoderadoDao
import com.mpaznotifica.app.data.local.ComunicacionDao
import com.mpaznotifica.app.data.local.EstudianteDao
import com.mpaznotifica.app.data.local.UsuarioDao
import com.mpaznotifica.app.data.local.aEntidad
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.flowOf

/**
 * Base de datos de mentira para las pruebas JVM: los DAO son mocks (MockK) con los datos de
 * MockData ya convertidos a entidades. No hay Android ni Robolectric: [instalarTransaccion]
 * ejecuta el bloque de `withTransaction` directamente, como lo haría Room en una transacción.
 */
class BaseRoomFalsa {
    val db: AppDatabase = mockk(relaxed = true)
    val usuarioDao: UsuarioDao = mockk(relaxed = true)
    val apoderadoDao: ApoderadoDao = mockk(relaxed = true)
    val estudianteDao: EstudianteDao = mockk(relaxed = true)
    val comunicacionDao: ComunicacionDao = mockk(relaxed = true)

    init {
        every { db.usuarioDao() } returns usuarioDao
        every { db.apoderadoDao() } returns apoderadoDao
        every { db.estudianteDao() } returns estudianteDao
        every { db.comunicacionDao() } returns comunicacionDao
        // Datos que devuelven los Flow de lectura: los mismos de MockData, como entidades.
        every { usuarioDao.observarTodos() } returns flowOf(MockData.usuarios.map { it.aEntidad() })
        every { apoderadoDao.observarTodos() } returns flowOf(MockData.apoderados.map { it.aEntidad() })
        every { estudianteDao.observarEstudiantes() } returns flowOf(MockData.estudiantes.map {
            com.mpaznotifica.app.data.local.EstudianteEntity(
                it.id, it.nombreReferencial, it.curso,
                MockData.apoderados.first { ap -> it.id in ap.pupilosIds }.id
            )
        })
        every { estudianteDao.observarTalleres() } returns flowOf(MockData.talleres.map {
            com.mpaznotifica.app.data.local.TallerEntity(it.id, it.nombre)
        })
        every { estudianteDao.observarInscripciones() } returns flowOf(MockData.estudiantes.flatMap { e ->
            e.talleresIds.map { com.mpaznotifica.app.data.local.EstudianteTallerEntity(e.id, it) }
        })
        every { comunicacionDao.observarTodas() } returns flowOf(MockData.comunicados.map { it.aEntidad() })
        every { comunicacionDao.observarEnvios() } returns flowOf(MockData.envios.map { it.aEntidad() })
    }
}

/** Sustituye `RoomDatabase.withTransaction` por la ejecución directa del bloque. Llamar en cada prueba. */
fun instalarTransaccion() {
    mockkStatic("androidx.room.RoomDatabaseKt")
    coEvery { any<RoomDatabase>().withTransaction(any<suspend () -> Any?>()) } coAnswers {
        secondArg<suspend () -> Any?>().invoke()
    }
}

fun desinstalarTransaccion() = unmockkStatic("androidx.room.RoomDatabaseKt")
