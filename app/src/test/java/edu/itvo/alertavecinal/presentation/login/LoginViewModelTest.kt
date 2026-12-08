package edu.itvo.alertavecinal.presentation.login

import app.cash.turbine.test
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var autenticacionRepository: AutenticacionRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        autenticacionRepository = mockk()
        viewModel = LoginViewModel(autenticacionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `muestra error y no llama al repositorio cuando el correo es invalido`() = runTest {
        viewModel.onEvento(LoginUiEvent.CambiarCorreo("correo-invalido"))
        viewModel.onEvento(LoginUiEvent.CambiarContrasena("123456"))
        viewModel.onEvento(LoginUiEvent.Enviar)
        advanceUntilIdle()

        assertEquals("Ingresa un correo electrónico válido.", viewModel.estado.value.mensajeError)
        assertFalse(viewModel.estado.value.cargando)
        coVerify(exactly = 0) { autenticacionRepository.iniciarSesion(any(), any()) }
    }

    @Test
    fun `muestra error cuando la contrasena tiene menos de 6 caracteres`() = runTest {
        viewModel.onEvento(LoginUiEvent.CambiarCorreo("vecino@oaxaca.mx"))
        viewModel.onEvento(LoginUiEvent.CambiarContrasena("123"))
        viewModel.onEvento(LoginUiEvent.Enviar)
        advanceUntilIdle()

        assertEquals("La contraseña debe tener al menos 6 caracteres.", viewModel.estado.value.mensajeError)
        coVerify(exactly = 0) { autenticacionRepository.iniciarSesion(any(), any()) }
    }

    @Test
    fun `muestra mensaje de credenciales invalidas cuando Supabase rechaza el acceso`() = runTest {
        coEvery {
            autenticacionRepository.iniciarSesion("vecino@oaxaca.mx", "malaClave")
        } returns ResultadoDominio.Fallo(ErrorDominio.CredencialesInvalidas)

        viewModel.onEvento(LoginUiEvent.CambiarCorreo("vecino@oaxaca.mx"))
        viewModel.onEvento(LoginUiEvent.CambiarContrasena("malaClave"))
        viewModel.onEvento(LoginUiEvent.Enviar)
        advanceUntilIdle()

        assertEquals("Correo o contraseña incorrectos.", viewModel.estado.value.mensajeError)
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `emite AccesoExitoso cuando el inicio de sesion es valido`() = runTest {
        coEvery {
            autenticacionRepository.iniciarSesion("vecino@oaxaca.mx", "segura123")
        } returns ResultadoDominio.Exito(Unit)
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns "uid-123"

        viewModel.efectos.test {
            viewModel.onEvento(LoginUiEvent.CambiarCorreo("vecino@oaxaca.mx"))
            viewModel.onEvento(LoginUiEvent.CambiarContrasena("segura123"))
            viewModel.onEvento(LoginUiEvent.Enviar)
            advanceUntilIdle()

            assertEquals(LoginEfecto.AccesoExitoso, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertNull(viewModel.estado.value.mensajeError)
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `al registrarse con confirmacion de correo activa cambia a inicio de sesion y muestra aviso`() = runTest {
        coEvery {
            autenticacionRepository.registrarse("nuevo@oaxaca.mx", "segura123")
        } returns ResultadoDominio.Exito(Unit)
        coEvery { autenticacionRepository.obtenerUsuarioActualId() } returns null

        viewModel.onEvento(LoginUiEvent.CambiarModo(ModoAcceso.CREAR_CUENTA))
        viewModel.onEvento(LoginUiEvent.CambiarCorreo("nuevo@oaxaca.mx"))
        viewModel.onEvento(LoginUiEvent.CambiarContrasena("segura123"))
        viewModel.onEvento(LoginUiEvent.Enviar)
        advanceUntilIdle()

        assertEquals(ModoAcceso.INICIAR_SESION, viewModel.estado.value.modo)
        assertEquals("", viewModel.estado.value.contrasena)
        assertNotNull(viewModel.estado.value.mensajeInfo)
        assertNull(viewModel.estado.value.mensajeError)
    }
}
