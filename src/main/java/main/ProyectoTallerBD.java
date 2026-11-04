package main;

import config.ConnectionFactory;
import java.sql.Connection;

/**
 *
 * @author David MD
 */
public class ProyectoTallerBD {
    public static void main(String[] args) {
        try (Connection c = ConnectionFactory.getConnection()) {
            System.out.println("Conectado a: " + c.getMetaData().getURL());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}