# DermaCitas

## Ejecución técnica

1. Instalar Java 25 y Maven.
2. Ejecutar `sql/schema.sql` y luego `sql/seed.sql` en MySQL 8.0.
3. Copiar `src/main/resources/db.properties.example` a
   `src/main/resources/db.properties` y configurar las credenciales.
4. Ejecutar `mvn test`.
5. Ejecutar `mvn exec:java`.

Para ejecutar el JAR empaquetado, compilar con `mvn package` y ejecutar
`java -jar target/dermacitas-1.0-SNAPSHOT.jar` desde la raíz del proyecto: el
manifiesto referencia las dependencias en `target/lib/`, que Maven copia
durante la fase `package`.

Las citas de pacientes requieren al menos 24 horas para cancelar y 6 horas para
reprogramar. Las cuentas de Administrador y Recepcionista pueden realizar estas
operaciones sin ese umbral.

### Credenciales de demostración (`seed.sql`)

Todas las cuentas de prueba usan la contraseña `Derma2026`, que cumple la
política de RNF-01 y está almacenada como hash BCrypt con sal:

| Usuario | Rol |
|---|---|
| `admin_demo` | Administrador |
| `recepcion_demo` | Recepcionista |
| `dermatologo_uno` | Dermatólogo |
| `dermatologo_dos` | Dermatólogo |
| `paciente_demo` | Paciente |
| `auditor_demo` | Auditor |

Los entregables de trazabilidad y prueba están en `docs/`.

## Resumen
Este proyecto integrador aborda la problemática del agendamiento manual de citas y el descontrol de inventario de productos e insumos en clínicas dermatológicas, situaciones que generan congestión telefónica, demoras y quiebres de stock. Para optimizar estos procesos, se plantea el diseño e implementación de una aplicación orientada a objetos en Java conectada a una base de
datos relacional MySQL 8.0. La metodología comprende el análisis de requisitos, diseño de arquitectura, desarrollo y validación funcional. Como resultado, se proyecta un sistema centralizado que automatiza el agendamiento y cancelación de citas y garantiza un control preciso del inventario.


## Introducción
En el sector de la salud y la estética, la digitalización de los procesos administrativos y
operativos puede apoyar una atención más organizada y facilitar el acceso oportuno a la
información. La clínica dermatológica objeto de este estudio atiende un flujo constante de usuarios
y actualmente enfrenta dificultades asociadas con el agendamiento tradicional, realizado de forma
presencial y telefónica, y con el manejo manual del inventario de insumos y productos
dermatológicos. Esta modalidad puede provocar congestión en las líneas de atención,
inconsistencias en la asignación de horarios y dificultades para consultar la disponibilidad de
productos. En relación con la gestión clínica, Pérez (2002, como se citó en Juanez Barahona, 2025)
plantea que esta involucra el uso de recursos intelectuales, humanos y organizativos orientados a
mejorar la atención al paciente. Desde esta perspectiva, el proyecto plantea una solución
tecnológica que apoye la organización de los procesos descritos.
Ante esta situación, surge la pregunta de investigación: ¿De qué manera el desarrollo de
una aplicación en Java conectada a una base de datos relacional permite optimizar el agendamiento
y cancelación de citas, así como la gestión de productos e insumos dermatológicos en la clínica?
Para responder a esta pregunta, el proyecto propone desarrollar una solución de software
centralizada que apoye el flujo de atención al paciente y el control del inventario. La propuesta
también permitirá aplicar conocimientos de programación orientada a objetos, bases de datos
relacionales e ingeniería de software en un contexto de aplicación concreto.

### Planteamiento del Problema

La clínica dermatológica atiende un flujo alto y heterogéneo de usuarios, entre pacientes nuevos, remitidos y recurrentes. Actualmente, el agendamiento de citas se realiza de forma manual y telefónica, mientras que el control de productos e insumos dermatológicos se lleva a cabo mediante registros informales.

*Síntomas:* congestión telefónica, largas filas presenciales, sobreagendamiento o cruce de horarios y falta de trazabilidad en el stock de insumos.

*Causas:* ausencia de un software centralizado y alta dependencia de procesos manuales; sehipotetiza que las soluciones basadas en planillas aisladas carecen de sincronización en tiempo real y acceso remoto.

*Consecuencias:* insatisfacción del usuario, pérdida de pacientes y eventual desabastecimiento de insumos médicos. 

La situación deseada requiere una plataforma integral que automatice la agenda y garantice el control del inventario dermatológico. Por ello, se propone desarrollar una aplicación en Java conectada a una base de datos relacional para resolver esta problemática.

## Diseño Metodológico
El proyecto utilizará Scrum como marco de trabajo para organizar el desarrollo de la solución. La elección responde a la necesidad de avanzar de manera incremental, revisar los resultados y ajustar las funcionalidades conforme se identifiquen necesidades durante el desarrollo; la Guía Scrum establece un ciclo de inspección y adaptación mediante Sprints e incrementos de valor (Schwaber & Sutherland, 2020).

En este proyecto, Scrum no se aplica como una planificación paralela al cronograma, sino como el marco que organiza la ejecución de las cuatro fases definidas en la Tabla 1. La inspección y adaptación se realiza al cierre de cada fase, mediante la revisión del entregable correspondiente y el ajuste de las fases posteriores según los hallazgos.
