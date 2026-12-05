package capstone.capstoneproject.config.databaseSource;

/**
 * Database vendor configuration boundary. Domain code depends on this contract,
 * while Spring's javax.sql.DataSource remains the actual connection object.
 */
public interface DatabaseSource {
    String profile();
}
