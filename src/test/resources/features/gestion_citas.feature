Feature: Gestion de citas del taller mecanico

  # TODO: escribir aqui los 4 escenarios usando Given / When / Then / And:

    Scenario: Intento de agendar reparacion de transmision fuera del horario permitido
      Given el mecanico con id 2 esta registrado con especialidad "REPARACION_TRANSMISION"
      And la fecha y hora actual del reloj es el dia a las 08:00
      When se intenta agendar una cita de "REPARACION_TRANSMISION" para la placa "DON-564" el dia a las 16:00
      Then el sistema debe rechazar el registro por horario no permitido


    Scenario: Cancelacion anticipada de una cita programada dentro de 3 dias
      Given existe uan cita programada con id 10 para dentro de 3 dias
      And la fecha y hora actual del sistema es hoy
      When se solicita la cancelacion de la cita con id 10
      Then la cancelacion debe ser exitosa y un monto de penalidad 0.0
      And el estado final de la cita debe ser "CANCELADA"

