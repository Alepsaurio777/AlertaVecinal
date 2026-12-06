package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CrearReporteUseCaseTest {

    private lateinit var incidenciaRepository: IncidenciaRepository
    private lateinit var autenticacionRepository: AutenticacionRepository
    private lateinit var useCase: CrearReporteUseCase

    @Before
    fun setUp() {
        incidenciaRepository = mockk()
        autenticacionRepository = mockk()
        useCase = CrearReporteUseCase(incidenciaRepository, autenticacionRepository)
    }

    @Test
    fun `devuelve SinSesion si no hay usuario autenticado`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns null

        val resultado = useCase(solicitudValida())

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.SinSesion), resultado)
        coVerify(exactly = 0) { incidenciaRepository.crearReporte(any()) }
    }

    @Test
    fun `devuelve TituloInvalido si el titulo es muy corto`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "user-1"

        val resultado = useCase(solicitudValida(titulo = "Hola"))

        assertEquals(
            ResultadoDominio.Fallo(
                ErrorDominio.TituloInvalido(ReglasDominio.TITULO_MINIMO, ReglasDominio.TITULO_MAXIMO)
            ),
            resultado
        )
        coVerify(exactly = 0) { incidenciaRepository.crearReporte(any()) }
    }

    @Test
    fun `devuelve DescripcionInvalida si la descripcion es muy corta`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "user-1"

        val resultado = useCase(solicitudValida(descripcion = "Corta"))

        assertEquals(
            ResultadoDominio.Fallo(
                ErrorDominio.DescripcionInvalida(
                    ReglasDominio.DESCRIPCION_MINIMA,
                    ReglasDominio.DESCRIPCION_MAXIMA
                )
            ),
            resultado
        )
        coVerify(exactly = 0) { incidenciaRepository.crearReporte(any()) }
    }

    @Test
    fun `devuelve CoordenadasInvalidas si la ubicacion esta fuera de rango`() = runTest {
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "user-1"

        val resultado = useCase(
            solicitudValida(ubicacion = PuntoGeo(latitud = 95.0, longitud = -96.7))
        )

        assertEquals(ResultadoDominio.Fallo(ErrorDominio.CoordenadasInvalidas), resultado)
        coVerify(exactly = 0) { incidenciaRepository.crearReporte(any()) }
    }

    @Test
    fun `crea el reporte cuando hay sesion y la solicitud es valida`() = runTest {
        val solicitud = solicitudValida()
        val reporteEsperado = ReporteIncidencia(
            id = "rep-1",
            autorId = "user-1",
            titulo = solicitud.titulo,
            descripcion = solicitud.descripcion,
            categoria = solicitud.categoria,
            estado = EstadoIncidencia.PENDIENTE,
            ubicacion = solicitud.ubicacion,
            creadoEnMs = 1_000L,
            actualizadoEnMs = 1_000L
        )
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "user-1"
        coEvery { incidenciaRepository.crearReporte(solicitud) } returns
                ResultadoDominio.Exito(reporteEsperado)

        val resultado = useCase(solicitud)

        assertEquals(ResultadoDominio.Exito(reporteEsperado), resultado)
        coVerify(exactly = 1) { incidenciaRepository.crearReporte(solicitud) }
    }

    private fun solicitudValida(
        titulo: String = "Bache profundo en avenida principal",
        descripcion: String = "Hay un bache grande frente al mercado que ya dano varios autos.",
        ubicacion: PuntoGeo = PuntoGeo(latitud = 17.0654, longitud = -96.7236)
    ) = SolicitudCrearReporte(
        titulo = titulo,
        descripcion = descripcion,
        categoria = CategoriaIncidencia.BACHE_VIALIDAD,
        ubicacion = ubicacion
    )
}