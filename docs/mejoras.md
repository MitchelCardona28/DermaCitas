# Mejoras técnicas acotadas

Las mejoras siguientes no añaden funciones clínicas ni servicios fuera del alcance
de DermaCitas.

| Categoría | Mejora | RF/RNF/RN impactado | Justificación documental |
|---|---|---|---|
| Rendimiento | Mantener índices sobre FK, fecha/estado de cita, nombre/estado de producto y fecha de movimientos | RNF-06 | Las consultas de disponibilidad, agenda e inventario deben responder en máximo 3 segundos |
| Rendimiento | Reutilizar conexiones con un pool JDBC | RNF-06, RNF-09 | La arquitectura propone centralizar la conexión y tolerar pérdida de disponibilidad |
| Rendimiento | Caché local de especialidades y servicios | RF-10, RF-11, RNF-06 | Reduce consultas repetidas de catálogos sin modificar las reglas de disponibilidad |
| Seguridad | Mantener BCrypt con costo de trabajo configurable y revisar el costo al cambiar contraseñas | RNF-01 | Mantiene hash con sal y permite ajustar el esfuerzo de cálculo |
| Seguridad | Agregar bloqueo temporal por intentos fallidos | RF-01, RNF-01, RNF-02 | Refuerza autenticación sin crear datos o actores nuevos |
| Seguridad | Restringir acciones por política central basada en `Role` | RF-02, RNF-02, RN-11 | Evita validaciones dispersas en las vistas |
| Seguridad | Proteger `bitacora` con permisos y disparadores de solo inserción | RF-25, RNF-12, RN-12 | Impide modificar operaciones críticas ya registradas |
| UX | Mantener búsqueda por documento e historial de atención en una sola pantalla | RF-17, RNF-07 | Optimiza el objetivo de ingreso e historial en menos de un minuto |
| UX | Añadir atajos de teclado y estados visuales en tablas | RF-15, RF-17, RNF-08 | Hace claras las acciones sin ampliar el alcance funcional |
| UX | Confirmaciones consistentes y deshabilitado de acciones invalidas | RF-12, RF-13, RF-20, RNF-08 | Evita confirmaciones accidentales y datos inválidos |
| Refactorización | Separar servicios de disponibilidad, cita e inventario de los controladores Swing | RN-01 a RN-10, RNF-10 | Clarifica responsabilidades MVC/DAO |
| Refactorización | Centralizar la frontera transaccional en `config.TransactionManager` en lugar de repetir `setAutoCommit`/`commit`/`rollback` en cada DAO | RNF-05, RNF-09, RNF-10, RN-09, RN-16 | Las transacciones atómicas son un requisito único del sistema; un solo punto garantiza el mismo comportamiento de commit y rollback en agendamiento, reprogramación e inventario |
| Refactorización | Usar inyección simple de DAOs en controladores | RNF-10 | Facilita pruebas unitarias y sustitución de persistencia |
| Refactorización | Manejo centralizado de `SQLException` y mensajes de usuario | RNF-09 | Evita cierres abruptos y respuestas inconsistentes |
