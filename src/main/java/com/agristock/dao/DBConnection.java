package com.agristock.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static Connection instance;

    public static Connection getInstance() throws SQLException {
        if (instance == null || instance.isClosed()) {
            String url = "jdbc:mysql://127.0.0.1:3307/agristock"
                       + "?useSSL=false&serverTimezone=UTC"
                       + "&allowPublicKeyRetrieval=true"
                       + "&characterEncoding=UTF-8"
                       + "&useUnicode=true";
            instance = DriverManager.getConnection(url, "agri_user", "agri_pass");
            System.out.println("[DB] Connexion etablie OK");
        }
        return instance;
    }
}
