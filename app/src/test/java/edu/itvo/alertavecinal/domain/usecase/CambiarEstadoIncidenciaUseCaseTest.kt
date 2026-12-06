package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CambiarEstadoIncidenciaUseCaseTest {

    private lateinit var incidenciaRepository: IncidenciaRepository
    private lateinit var autenticacionRepository: AutenticacionRepository
    private lateinit var useCase: CambiarEstadoIncidenciaUseCase

    @Before
    fun setUp() {
        incidenciaRepository = mockk()
        autenticacionRepository = mockk()
        useCase = CambiarEstadoIncidenciaUseCase(incidenciaRepository, autenticacionRepository)
    }

    @Test
    fun `devuelve SinSesion si no hay usuario autenticado`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns null

        val resultado = useCase("rep-1", EstadoIncidencia.RESUELTO)

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.SinSesion), resultado)
        coVerify(exactly = 0) { incidenciaRepository.cambiarEstado(any(), any()) }
    }

    @Test
    fun `devuelve IncidenciaNoEncontrada si el reporte no existe`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "user-1"
        coEvery { incidenciaRepository.obtenerIncidenciaPorId("rep-999") } returns null

        val resultado = useCase("rep-999", EstadoIncidencia.RESUELTO)

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.IncidenciaNoEncontrada), resultado)
        coVerify(exactly = 0) { incidenciaRepository.cambiarEstado(any(), any()) }
    }

    @Test
    fun `devuelve NoEsAutor si otro usuario intenta cambiar el estado`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "otro-usuario"
        coEvery { incidenciaRepository.obtenerIncidenciaPorId("rep-1") } returns
                reporteDePrueba(autorId = "autor-real", estado = EstadoIncidencia.PENDIENTE)

        val resultado = useCase("rep-1", EstadoIncidencia.RESUELTO)

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.NoEsAutor), resultado)
        coVerify(exactly = 0) { incidenciaRepository.cambiarEstado(any(), any()) }
    }

    @Test
    fun `devuelve TransicionEstadoInvalida si se intenta retroceder un reporte resuelto`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "autor-real"
        coEvery { incidenciaRepository.obtenerIncidenciaPorId("rep-1") } returns
                reporteDePrueba(autorId = "autor-real", estado = EstadoIncidencia.RESUELTO)

        val resultado = useCase("rep-1", EstadoIncidencia.PENDIENTE)

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.TransicionEstadoInvalida), resultado)
        coVerify(exactly = 0) { incidenciaRepository.cambiarEstado(any(), any()) }
    }

    @Test
    fun `cambia el estado cuando el autor realiza una transicion valida`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "autor-real"
        coEvery { incidenciaRepository.obtenerIncidenciaPorId("rep-1") } returns
                reporteDePrueba(autorId = "autor-real", estado = EstadoIncidencia.EN_REVISION)
        coEvery {
            incidenciaRepository.cambiarEstado("rep-1", EstadoIncidencia.RESUELTO)
        } returns ResultadoDominio.Exito(Unit)

        val resultado = useCase("rep-1", EstadoIncidencia.RESUELTO)

        assertEquals(ResultadoDominio.Exito(Unit), resultado)
        coVerify(exactly = 1) {
            incidenciaRepository.cambiarEstado("rep-1", EstadoIncidencia.RESUELTO)
        }
    }

    private fun reporteDePrueba(
        autorId: String,
        estado: EstadoIncidencia
    ) = ReporteIncidencia(
        id = "rep-1",
        autorId = autorId,
        titulo = "Luminaria fundida en parque",
        descripcion = "La lampara de la esquina lleva una semana sin encender.",
        categoria = CategoriaIncidencia.ALUMBRADO,
        estado = estado,
        ubicacion = PuntoGeo(latitud = 17.0654, longitud = -96.7236),
        creadoEnMs = 1_000L,
        actualizadoEnMs = 1_000L
    )
}