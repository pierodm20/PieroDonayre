package edu.pe.cibertec.taller.bdd;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import edu.pe.cibertec.taller.excepcion.HorarioNoPermitidoException;
import edu.pe.cibertec.taller.modelo.*;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalDateTime;
import java.util.Optional;

public class GestionCitasSteps {

	private RepositorioMecanicos repositorioMecanicos;
	private RepositorioCitas repositorioCitas;
	private ProveedorFechaHora proveedorFechaHora;
	private ServicioNotificaciones servicioNotificaciones;
	private ServicioCitasImpl servicioCitas;

	private final int mi_dia = 14;
	private Mecanico mecanicoTransmision;
	private LocalDateTime fechaActual;
	private Exception excepcionCapturada;
	private Cita citaEncontrada;
	private ResultadoCancelacion resultadoCancel;

	@Before
	public void inicializar() {
		repositorioMecanicos = mock(RepositorioMecanicos.class);
		repositorioCitas = mock(RepositorioCitas.class);
		proveedorFechaHora = mock(ProveedorFechaHora.class);
		servicioNotificaciones = mock(ServicioNotificaciones.class);
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);
	}

	// TODO: implementar aqui los pasos de los escenarios con
	// @Given, @When, @Then y @And (io.cucumber.java.en)

	@Given("el mecanico con id {long} esta registrado con especialidad {string}")
	public void queElMecanicoConIdEstaRegistradoConEspecialidad(Long id, String especialidad) {
		mecanicoTransmision = new Mecanico();
		mecanicoTransmision.setId(id);
		mecanicoTransmision.setNombre("Mecánico Especialista Transmisión");
		mecanicoTransmision.setEspecialidad(TipoServicio.valueOf(especialidad));

		when(repositorioMecanicos.findById(id)).thenReturn(Optional.of(mecanicoTransmision));
	}

	@And("la fecha y hora actual del reloj es el dia a las {word}")
	public void laFechaYHoraActualDelRelojEsElDiaALas(String horaTexto) {
		String[] partes = horaTexto.split(":");
		int hora = Integer.parseInt(partes[0]);
		int minuto = Integer.parseInt(partes[1]);
		fechaActual = LocalDateTime.of(2026, 9, mi_dia, hora, minuto);
		when(proveedorFechaHora.ahora()).thenReturn(fechaActual);
	}

	@When("se intenta agendar una cita de {string} para la placa {string} el dia a las {int}:{int}")
	public void seIntentaAgendarUnaCitaDeParaLaPlacaElDiaALas(String tipoServicioStr, String placa, int hora, int minuto) {
		LocalDateTime fechaCita = LocalDateTime.of(2026, 9, mi_dia, hora, minuto);
		TipoServicio tipoServicio = TipoServicio.valueOf(tipoServicioStr);

		try {
			servicioCitas.agendarCita(mecanicoTransmision.getId(), placa, tipoServicio, fechaCita);
		} catch (Exception e) {
			this.excepcionCapturada = e;
		}
	}

	@Then("el sistema debe rechazar el registro por horario no permitido")
	public void elSistemaDebeRechazarElRegistroPorHorarioNoPermitido() {
		assertNotNull(excepcionCapturada, "Se esperaba una excepción al agendar la cita");
		assertInstanceOf(HorarioNoPermitidoException.class, excepcionCapturada);
		verify(repositorioCitas, never()).save(any());
	}

	// =========================================================================
	// ESCENARIO 2: Cancelación anticipada de cita
	// =========================================================================

	@Given("existe uan cita programada con id {long} para dentro de {int} dias")
	public void queExisteUnaCitaProgramadaConIdParaDentroDeDias(Long idCita, int diasAdelanto) {
		LocalDateTime fechaCitaFutura = LocalDateTime.of(2026, 9, mi_dia + diasAdelanto, 10, 0);

		citaEncontrada = new Cita();
		citaEncontrada.setId(idCita);
		citaEncontrada.setFechaHoraInicio(fechaCitaFutura);
		citaEncontrada.setEstado(EstadoCita.PROGRAMADA);

		when(repositorioCitas.findById(idCita)).thenReturn(Optional.of(citaEncontrada));
	}

	@And("la fecha y hora actual del sistema es hoy")
	public void laFechaYHoraActualDelSistemaEsHoy() {
		fechaActual = LocalDateTime.of(2026, 9, mi_dia, 8, 0);
		when(proveedorFechaHora.ahora()).thenReturn(fechaActual);
	}

	@When("se solicita la cancelacion de la cita con id {long}")
	public void seSolicitaLaCancelacionDeLaCitaConId(Long idCita) {
		resultadoCancel = servicioCitas.cancelarCita(idCita);
	}

	@Then("la cancelacion debe ser exitosa y un monto de penalidad {double}")
	public void laCancelacionDebeSerExitosaConUnMontoDePenalidadDe(Double penalidadEsperada) {
		assertNotNull(resultadoCancel);
		assertTrue(resultadoCancel.isExitoso());
		assertEquals(penalidadEsperada, resultadoCancel.getMontoPenalidad());
	}

	@And("el estado final de la cita debe ser {string}")
	public void elEstadoFinalDeLaCitaDebeSer(String estadoEsperado) {
		assertEquals(EstadoCita.valueOf(estadoEsperado), citaEncontrada.getEstado());
		verify(repositorioCitas).save(citaEncontrada);
		verify(servicioNotificaciones).notificarCitaCancelada(citaEncontrada);
	}






}
