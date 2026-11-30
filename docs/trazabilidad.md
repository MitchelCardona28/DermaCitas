# Trazabilidad RF / CU / clases

Fuentes: Tabla 5 (RF-01 a RF-26), Tabla 7 y Tabla 9 (CU-01 a CU-23),
Tabla 16 y secciones 4.2.2 a 4.2.6 de `PI_Dermacitas_Oficial.md`.

| RF | CU | Controlador / servicio | Modelo / DAO | Vista principal |
|---|---|---|---|---|
| RF-01, RF-02 | CU-01 | `AutenticacionController` | `Usuario`, `UsuarioDAO`, `Role` | `LoginView`, `MainFrame` |
| RF-03 | CU-02 | `AutenticacionController` | `UsuarioDAO`, `PasswordHasher` | Cambio de contraseña |
| RF-04, RF-26 | CU-03 | `UsuarioController` | `Usuario`, `Persona`, `UsuarioDAO` | Gestión de usuarios |
| RF-05 | CU-04 | `PacienteController` | `Persona`, `PacienteDAO`, `UsuarioDAO` | Registro de paciente |
| RF-06 | CU-05 | `PacienteController` | `Persona`, `PacienteDAO` | Datos personales |
| RF-07 | CU-06 | `CatalogoController` | `CatalogoDAO` | Catálogos |
| RF-08 | CU-07 | `AgendaAdminController` | `AgendaAdminDAO`, `Persona`, `DermatologoResumen` | Administración de dermatólogos |
| RF-09 | CU-08 | `AgendaAdminController` | `AgendaAdminDAO`, `HorarioResumen` | Consultorios y horarios |
| RF-10 | CU-09 | `CitaController` | `CitaDAO`, `HorarioDisponible` | Disponibilidad |
| RF-11 | CU-10 | `CitaController` | `CitaDAO` | Agendamiento |
| RF-12 | CU-11 | `CitaController` | `CitaDAO` | Reprogramación |
| RF-13 | CU-12 | `CitaController` | `CitaDAO`, `BitacoraDAO` | Cancelación |
| RF-14 | CU-13 | `CitaController` | `CitaDAO` | Historial de citas |
| RF-15 | CU-14 | `CitaController` | `CitaDAO` | Agenda diaria |
| RF-16, RF-17 | CU-15 | `CitaController`, `PacienteController` | `CitaDAO`, `PacienteDAO` | `RecepcionView` |
| RF-18 | CU-16 | `InventarioController` | `InventarioDAO`, `Producto` | `InventarioView` |
| RF-19 | CU-17 | `InventarioController` | `InventarioDAO` | `InventarioView` |
| RF-20, RF-21 | CU-18, CU-19 | `InventarioController` | `InventarioDAO`, `trg_alerta_stock` | `InventarioView` |
| RF-22 | CU-20 | `InventarioController` | `InventarioDAO` | `InventarioView` |
| RF-23 | CU-21 | `ReporteController` | Consultas agregadas JDBC | Reportes |
| RF-24 | CU-22 | `ReporteController` | Consultas agregadas JDBC | Reportes |
| RF-25 | CU-23 | `BitacoraController` | `BitacoraDAO`, `RegistroBitacora` | `BitacoraView` |
| RF-26 | CU-03, CU-12, CU-15 | Controladores autorizados | DAOs con operaciones lógicas | Todas las vistas según rol |

# Trazabilidad RNF

| RNF | Implementación | Verificación |
|---|---|---|
| RNF-01 | `PasswordHasher` usa PBKDF2 con sal; validación fuerte; campo `JPasswordField` | Inspeccionar DB y ejecutar cambios con contraseñas válidas/inválidas |
| RNF-02 | Autorización por `Role` antes de ejecutar operaciones restringidas | Casos por cada rol sobre cada CU |
| RNF-03 | Consultas propias del paciente; reportes agregados del auditor | Inspeccionar SQL y respuestas por rol |
| RNF-04 | Esquema 3FN con PK, FK, NOT NULL, UNIQUE y CHECK | Revisar DDL y probar datos inválidos |
| RNF-05 | Transacciones en citas, reprogramación, inventario y administración de personal/horarios | Error y concurrencia con rollback/commit |
| RNF-06 | Índices en citas, inventario y movimientos | Medir disponibilidad, agenda e inventario con datos representativos |
| RNF-07 | Búsqueda documental e historial en panel único | Cronometrar ingreso e historial |
| RNF-08 | Validación Swing y controladores | Probar obligatorios, fechas, horas y cantidades |
| RNF-09 | Captura `SQLException` y mensajes sin cierre abrupto | Desconexión controlada |
| RNF-10 | MVC/DAO, Javadoc y convenciones Java | Revisión estructural |
| RNF-11 | `db.properties` externo y JVM compatible | Ejecutar en más de un SO |
| RNF-12 | `trg_bitacora_no_update` y `trg_bitacora_no_delete` | Intentar UPDATE/DELETE |
