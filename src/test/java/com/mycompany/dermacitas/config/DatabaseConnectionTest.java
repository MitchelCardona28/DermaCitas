package com.mycompany.dermacitas.config;

import com.mycompany.dermacitas.dao.AgendaAdminDAO;
import com.mycompany.dermacitas.dao.CatalogoDAO;
import com.mycompany.dermacitas.dao.CitaDAO;
import com.mycompany.dermacitas.dao.InventarioDAO;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Optional integration test; enable with -Ddermacitas.integration=true. */
class DatabaseConnectionTest {
    @Test
    void connectsToConfiguredMySqlDatabase() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("dermacitas.integration"),
                "Set -Ddermacitas.integration=true to run the MySQL integration check");
        try (Connection connection = ConnectionFactory.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT VERSION(), @@version_comment")) {
            if (!result.next()) {
                throw new AssertionError("MySQL did not return a server version");
            }
            String version = result.getString(1);
            String product = result.getString(2);
            if (!product.toLowerCase(java.util.Locale.ROOT).contains("mysql")
                    || majorVersion(version) < 8) {
                throw new AssertionError(
                        "Expected MySQL 8.0 or a newer MySQL release, got "
                                + product + " " + version);
            }
        }
        try (Connection connection = ConnectionFactory.getConnection();
             ResultSet tables = connection.getMetaData().getTables(
                     connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            Set<String> names = new java.util.HashSet<>();
            while (tables.next()) {
                names.add(tables.getString("TABLE_NAME").toLowerCase(
                        java.util.Locale.ROOT));
            }
            System.out.println("DermaCitas schema table count: " + names.size());
            if (!names.isEmpty() && names.size() != 15) {
                throw new AssertionError(
                        "Database contains a partial DermaCitas schema; refusing to mutate it");
            }
        }
        try (Connection connection = ConnectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            verifyReadOnlyDaoQueries();
            int appointments = countRows(statement, "cita");
            int products = countRows(statement, "producto");
            if (appointments < 50 || products < 30) {
                throw new AssertionError("Expected at least 50 seed rows in cita "
                        + "and 30 in producto; found cita=" + appointments
                        + ", producto=" + products);
            }
        }
    }

    private void verifyReadOnlyDaoQueries() throws Exception {
        CitaDAO appointments = new CitaDAO();
        appointments.listDaily(LocalDate.now(), null);
        appointments.listarDermatologosActivos();
        appointments.listarServiciosActivos();
        appointments.listarConsultoriosActivos();

        InventarioDAO inventory = new InventarioDAO();
        inventory.listarProductos();
        inventory.listarCategorias();
        inventory.listarMovimientos(1);
        inventory.listarAlertasActivas();

        AgendaAdminDAO staff = new AgendaAdminDAO();
        staff.listarDermatologos();
        staff.listarHorarios();
        staff.listarEspecialidades();
        staff.listarConsultorios();

        CatalogoDAO catalogs = new CatalogoDAO();
        catalogs.listarEspecialidades();
        catalogs.listarServicios();
    }

    private int majorVersion(String version) {
        return Integer.parseInt(version.split("\\.")[0]);
    }

    private int countRows(Statement statement, String table) throws Exception {
        try (ResultSet result = statement.executeQuery(
                "SELECT COUNT(*) FROM " + table)) {
            if (!result.next()) {
                throw new AssertionError("No row count returned for " + table);
            }
            return result.getInt(1);
        }
    }
}
