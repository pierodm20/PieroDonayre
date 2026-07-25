package edu.pe.cibertec.taller.servicio;

import edu.pe.cibertec.taller.excepcion.*;
import edu.pe.cibertec.taller.modelo.Cita;
import edu.pe.cibertec.taller.modelo.EstadoCita;
import edu.pe.cibertec.taller.modelo.Mecanico;
import edu.pe.cibertec.taller.modelo.TipoServicio;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import io.cucumber.java.an.E;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioCitasImplTest {

	@Mock
	private RepositorioMecanicos repositorioMecanicos;

	@Mock
	private RepositorioCitas repositorioCitas;

	@Mock
	private ProveedorFechaHora proveedorFechaHora;

	@Mock
	private ServicioNotificaciones servicioNotificaciones;

	private ServicioCitasImpl servicioCitas;

	private final String mi_placa = "DON-564"; // Ej: ROJAS + termina en 345
	private final int mi_dia = 14;              // Ej: código termina en 4 (4 + 10 = 14)
	private final String mi_nombre_mecanico = "Piero Donayre";

	private Mecanico mecanicoLigero;
	private Mecanico mecanicoPesado;
	private Mecanico mecanicoMantenLigero;
	private LocalDateTime ahora;
	private Cita citaExistente10a12;

	@BeforeEach
	void inicializar() {
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);
		// TODO: crear aqui los datos comunes que necesiten los tests
		ahora = LocalDateTime.of(2026, 9, mi_dia, 8, 0);

		mecanicoLigero = new Mecanico();
		mecanicoLigero.setId(1L);
		mecanicoLigero.setNombre(mi_nombre_mecanico);
		mecanicoLigero.setEspecialidad(TipoServicio.CAMBIO_ACEITE);

		mecanicoPesado = new Mecanico();
		mecanicoPesado.setId(2L);
		mecanicoPesado.setNombre("Mecánico Pesado");
		mecanicoPesado.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		mecanicoMantenLigero = new Mecanico();
		mecanicoMantenLigero.setId(3L);
		mecanicoMantenLigero.setNombre("Mecánico Ligero");
		mecanicoMantenLigero.setEspecialidad(TipoServicio.MANTENIMIENTO_LIGERO);

		citaExistente10a12 = new Cita();
		citaExistente10a12.setId(100L);
		citaExistente10a12.setMecanico(mecanicoMantenLigero);
		citaExistente10a12.setFechaHoraInicio(LocalDateTime.of(2026, 9, mi_dia, 10, 0));
		citaExistente10a12.setDuracionHoras(2);
		citaExistente10a12.setEstado(EstadoCita.PROGRAMADA);

	}
	@Test
	@DisplayName("Reloj marca un día después del DÍA y se intenta registrar a las 10:00 -> Lanza FechaInvalidaException y no guarda")
	void relojMarcaDiaDespuesDelDia_IntentoRegsitrar(){
		LocalDateTime fechaReloj = LocalDateTime.of(2026, 9, mi_dia + 1, 10, 0); // Un día después
		LocalDateTime fechaCita = LocalDateTime.of(2026, 9, mi_dia, 10, 0);    // DÍA a las 10:00

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanicoLigero));
		when(proveedorFechaHora.ahora()).thenReturn(fechaReloj);

		// Act & Assert
		assertThrows(FechaInvalidaException.class, () ->
				servicioCitas.agendarCita(1L, mi_placa, TipoServicio.CAMBIO_ACEITE, fechaCita)
		);

		verify(repositorioCitas, never()).save(any());
		verify(servicioNotificaciones, never()).notificarCitaAgendada(any());
	}

	@Test
	@DisplayName("Fecha solicitada igual a la hora del reloj simulado -> Lanza FechaInvalidaException")
	void fechaSolicitadaIgualHoraRelojSimulada() {
		// Arrange
		LocalDateTime fechaExacta = LocalDateTime.of(2026, 9, mi_dia, 10, 0);

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanicoLigero));
		when(proveedorFechaHora.ahora()).thenReturn(fechaExacta);

		// Act & Assert (Dado que no es strictly 'after', el servicio lanza FechaInvalidaException)
		assertThrows(FechaInvalidaException.class, () ->
				servicioCitas.agendarCita(1L, mi_placa, TipoServicio.CAMBIO_ACEITE, fechaExacta)
		);
	}

	@Test
	@DisplayName("Registro correcto de un CAMBIO_ACEITE un dia despues del reloj simulado")
	void cambioDeAceiteUnDiaDespuesDelRelojSimulado(){
		LocalDateTime fechaCita = LocalDateTime.of(2026, 9, mi_dia + 1, 10, 0);

		when(repositorioMecanicos.findById(1L)).thenReturn(Optional.of(mecanicoLigero));
		when(proveedorFechaHora.ahora()).thenReturn(ahora);
		when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA)).thenReturn(Collections.emptyList());
		when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

		Cita citaAgendada = servicioCitas.agendarCita(1L, mi_placa, TipoServicio.CAMBIO_ACEITE, fechaCita);
		assertNotNull(citaAgendada);
		assertEquals(EstadoCita.PROGRAMADA, citaAgendada.getEstado());
		verify(servicioNotificaciones).notificarCitaAgendada(any(Cita.class));
	}

	@Test
	@DisplayName("La nuеva сita iniсia еl DÍA а las 11:00")
	void nuevaCitaIniciaElDiaALas11(){
		LocalDateTime nuevaCita = LocalDateTime.of(2026, 9, mi_dia, 11, 0);
		when(repositorioMecanicos.findById(3L)).thenReturn(Optional.of(mecanicoMantenLigero));
		when(proveedorFechaHora.ahora()).thenReturn(ahora);
		when(repositorioCitas.findByMecanicoIdAndEstado(3L,EstadoCita.PROGRAMADA)).thenReturn(List.of(citaExistente10a12));
		assertThrows(HorarioOcupadoException.class, () ->
				servicioCitas.agendarCita(3L, mi_placa, TipoServicio.MANTENIMIENTO_LIGERO, nuevaCita));
		verify(repositorioCitas, never()).save(any());
	}

	@Test
	@DisplayName("La nuеva сita iniсia еl DÍA а las 12:00")
	void nuevaCitaIniciaElDiaALas12(){
		LocalDateTime nuevaCita = LocalDateTime.of(2026, 9, mi_dia, 12, 0);
		when(repositorioMecanicos.findById(3L)).thenReturn(Optional.of(mecanicoMantenLigero));
		when(proveedorFechaHora.ahora()).thenReturn(ahora);
		when(repositorioCitas.findByMecanicoIdAndEstado(3L, EstadoCita.PROGRAMADA)).thenReturn(List.of(citaExistente10a12));
		when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

		Cita citaAgendada = servicioCitas.agendarCita(3L, mi_placa, TipoServicio.MANTENIMIENTO_LIGERO, nuevaCita);

		assertNotNull(citaAgendada);
		assertEquals(EstadoCita.PROGRAMADA, citaAgendada.getEstado());
		assertEquals(nuevaCita, citaAgendada.getFechaHoraInicio());
		verify(repositorioCitas).save(any(Cita.class));
	}

	@Test
	@DisplayName("La nuеva сita iniсia еl DÍA siguiente а las 11:00")
	void nuevaCitaDiaSiguienteIniciaElDiaALas11(){
		LocalDateTime nuevaCita = LocalDateTime.of(2026, 9, mi_dia + 1, 11, 0);
		when(repositorioMecanicos.findById(3L)).thenReturn(Optional.of(mecanicoMantenLigero));
		when(proveedorFechaHora.ahora()).thenReturn(ahora);
		when(repositorioCitas.findByMecanicoIdAndEstado(3L, EstadoCita.PROGRAMADA)).thenReturn(List.of(citaExistente10a12));
		when(repositorioCitas.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

		Cita citaAgendada = servicioCitas.agendarCita(3L, mi_placa, TipoServicio.MANTENIMIENTO_LIGERO, nuevaCita);

		assertNotNull(citaAgendada);
		assertEquals(EstadoCita.PROGRAMADA, citaAgendada.getEstado());
		assertEquals(nuevaCita, citaAgendada.getFechaHoraInicio());
		verify(repositorioCitas).save(any(Cita.class));
	}

	@Test
	@DisplayName("Hay 2 mecanicos de CAMBIO_ACEITE, el primero esat ocupado: buscar al segundo")
	void mecanicoOcupadoBuscarAlSegundo(){
		LocalDateTime horaPedida = LocalDateTime.of(2026, 9, mi_dia, 10, 0);
		Mecanico mec1 = new Mecanico(1L, "Mecánico Uno", TipoServicio.CAMBIO_ACEITE);
		Mecanico mec2 = new Mecanico(2L, "Mecánico Dos", TipoServicio.CAMBIO_ACEITE);

		Cita citaOcupadaMec1 = new Cita();
		citaOcupadaMec1.setFechaHoraInicio(horaPedida);
		citaOcupadaMec1.setDuracionHoras(1);

		when(repositorioMecanicos.findByEspecialidad(TipoServicio.CAMBIO_ACEITE)).thenReturn(List.of(mec1, mec2));
		when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA)).thenReturn(List.of(citaOcupadaMec1));
		when(repositorioCitas.findByMecanicoIdAndEstado(2L, EstadoCita.PROGRAMADA)).thenReturn(Collections.emptyList());

		Mecanico mecanicoDisponible = servicioCitas.buscarMecanicoDisponible(TipoServicio.CAMBIO_ACEITE, horaPedida);

		assertNotNull(mecanicoDisponible);
		assertEquals(2L, mecanicoDisponible.getId());
		assertEquals("Mecánico Dos", mecanicoDisponible.getNombre());
	}

	@Test
	@DisplayName("Todos los mecanicos de CAMBIO_ACEITE estan ocupados")
	void todosLosMecanicosDeMismaEspecialidadOcupados(){
		LocalDateTime horaPedida = LocalDateTime.of(2026, 9, mi_dia, 10, 0);
		Mecanico mec1 = new Mecanico(1L, "Mecánico Uno", TipoServicio.CAMBIO_ACEITE);

		Cita citaOcupada = new Cita();
		citaOcupada.setFechaHoraInicio(horaPedida);
		citaOcupada.setDuracionHoras(1);

		when(repositorioMecanicos.findByEspecialidad(TipoServicio.CAMBIO_ACEITE)).thenReturn(List.of(mec1));
		when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA)).thenReturn(List.of(citaOcupada));

		assertThrows(SinDisponibilidadException.class, () ->
				servicioCitas.buscarMecanicoDisponible(TipoServicio.CAMBIO_ACEITE, horaPedida));
	}

	@Test
	@DisplayName("Se intеnta сanсelаr la сita сon id 99, quе no еxistе")
	void seCancelaLaCitaConIdNoExistente(){
		when(repositorioCitas.findById(99L)).thenReturn(Optional.empty());
		assertThrows(CitaNoEncontradaException.class, () ->
				servicioCitas.cancelarCita(99L));
		verify(repositorioCitas, never()).save(any());
	}

	@Test
	@DisplayName("Se intеnta сanсelаr una сita quе yа está сanсelаda")
	void seCancelaLaCitaYaCancelada(){
		Cita citaCancelada = new Cita();
		citaCancelada.setId(50L);
		citaCancelada.setEstado(EstadoCita.CANCELADA);

		when(repositorioCitas.findById(50L)).thenReturn(Optional.of(citaCancelada));
		assertThrows(CitaNoCancelableException.class, () ->
				servicioCitas.cancelarCita(50L));

		verify(repositorioCitas, never()).save(any());
	}

	@Test
	@DisplayName("Agendar una cita valida la guarda, notifica y la retorna en estado PROGRAMADA")
	void agendarCitaExitosa() {
		// Arrange
		// TODO

		// Act
		// TODO

		// Assert
		// TODO: verificar estado, duracion, save y notificacion
	}

	@Test
	@DisplayName("Agendar con un mecanico inexistente lanza MecanicoNoEncontradoException")
	void agendarConMecanicoInexistente() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Agendar cuando la especialidad no coincide lanza EspecialidadIncorrectaException")
	void agendarConEspecialidadIncorrecta() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Un servicio pesado a las 15:00 se rechaza con HorarioNoPermitidoException")
	void agendarServicioPesadoEnLaTarde() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Un servicio pesado a las 09:00 se acepta y se guarda")
	void agendarServicioPesadoEnLaManana() {
		// Arrange
		// TODO

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Agendar en una fecha del pasado lanza FechaInvalidaException")
	void agendarConFechaEnElPasado() {
		// Arrange
		// TODO: recuerden mockear proveedorFechaHora.ahora()

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Agendar sobre una cita ya programada se rechaza con HorarioOcupadoException")
	void agendarConSuperposicion() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Una cita que empieza justo cuando termina otra se acepta")
	void agendarCitaContigua() {
		// Arrange
		// TODO: una cita existente que termina a las 10:00 y la nueva que empieza a las 10:00

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar con 24 horas o mas de anticipacion no genera penalidad")
	void cancelarConAnticipacionSuficiente() {
		// Arrange
		// TODO

		// Act
		// TODO

		// Assert
		// TODO: penalidad 0, estado CANCELADA, notificacion
	}

	@Test
	@DisplayName("Cancelar con menos de 24 horas aplica una penalidad de 50.00")
	void cancelarConAvisoTardio() {
		// Arrange
		// TODO

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar una cita inexistente lanza CitaNoEncontradaException")
	void cancelarCitaInexistente() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Cancelar una cita que ya fue cancelada lanza CitaNoCancelableException")
	void cancelarCitaYaCancelada() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}

	@Test
	@DisplayName("Buscar mecanico disponible retorna el primero sin citas superpuestas")
	void buscarMecanicoDisponibleRetornaPrimeroLibre() {
		// Arrange
		// TODO: dos mecanicos de la misma especialidad, el primero ocupado

		// Act
		// TODO

		// Assert
		// TODO
	}

	@Test
	@DisplayName("Buscar mecanico cuando ninguno esta libre lanza SinDisponibilidadException")
	void buscarMecanicoSinDisponibilidad() {
		// Arrange
		// TODO

		// Act y Assert
		// TODO
	}
}
