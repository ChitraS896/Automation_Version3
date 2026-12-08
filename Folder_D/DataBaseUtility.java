package com.fss.aut.ui.common.util;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

public class DataBaseUtility {
   public static Connection dbConnection = null;

   public boolean verifyIptoHex(String ip, String Hex) {
      boolean aa = false;
      String b = "";
      String[] data = ip.split("\\.");

      for(int i = 0; i < 4; ++i) {
         String a = Integer.toHexString(Integer.parseInt(data[i]));
         if (a.length() < 2) {
            b = b.concat(0 + a).toUpperCase();
         } else {
            b = b.concat(a).toUpperCase();
         }
      }

      if (b.equals(Hex)) {
         aa = true;
      }

      return aa;
   }

   public static Connection createOracleDatabaseConnection(String host, String userName, String password) {
      try {
         Class.forName("oracle.jdbc.driver.OracleDriver");
         dbConnection = DriverManager.getConnection(host, userName, password);
         return dbConnection;
      } catch (Exception var4) {
         throw new RuntimeException("error while creating connection", var4);
      }
   }

   public static Connection createMySQLDatabaseConnection(String host, String userName, String password) {
      try {
         Class.forName("com.mysql.jdbc.Driver");
         dbConnection = DriverManager.getConnection(host, userName, password);
         return dbConnection;
      } catch (Exception var4) {
         throw new RuntimeException("error while creating connection", var4);
      }
   }

   public static Connection createMySQLDatabaseConnectionForLatestDriver(String host, String userName, String password) {
      try {
         Class.forName("com.mysql.cj.jdbc.Driver").newInstance();
         dbConnection = DriverManager.getConnection(host, userName, password);
      } catch (Exception var4) {
         throw new RuntimeException("error while creating connection", var4);
      }

      return dbConnection;
   }

   public static ResultSet executeSelectStatement(String query) {
      try {
         Statement statement = dbConnection.createStatement(1004, 1007);
         ResultSet resultSet = statement.executeQuery(query);
         System.out.println(query);
         return resultSet;
      } catch (Exception var3) {
         throw new RuntimeException("error while executing select query");
      }
   }

   public static ResultSet executeSelectStatement(Connection connection, String query) {
      try {
         Statement statement = connection.createStatement(1004, 1007);
         ResultSet resultSet = statement.executeQuery(query);
         System.out.println(query);
         return resultSet;
      } catch (Exception var4) {
         throw new RuntimeException("error while executing select query");
      }
   }

   public static HashMap<String, ArrayList<String>> getDatabaseRecords(String query) {
      HashMap map_database = new HashMap();

      try {
         ResultSet resultSet = executeSelectStatement(query);
         ResultSetMetaData resultSetMetaData = resultSet.getMetaData();

         for(int colCount = 1; colCount <= resultSetMetaData.getColumnCount(); ++colCount) {
            ArrayList cellValues = new ArrayList();

            while(resultSet.next()) {
               cellValues.add(resultSet.getString(colCount));
            }

            map_database.put(resultSetMetaData.getColumnName(colCount), cellValues);
            resultSet.first();
            resultSet.beforeFirst();
         }

         resultSet.close();
         return map_database;
      } catch (Exception var6) {
         throw new RuntimeException();
      }
   }

   public static HashMap<String, ArrayList<String>> getDatabaseRecords(Connection connection, String query) {
      ResultSet resultSet = executeSelectStatement(connection, query);
      return getRecordsFromDatabase(resultSet);
   }

   public static HashMap<String, ArrayList<String>> getRecordsFromDatabase(ResultSet resultSet) {
      HashMap map_database = new HashMap();

      try {
         ResultSetMetaData resultSetMetaData = resultSet.getMetaData();

         for(int colCount = 1; colCount <= resultSetMetaData.getColumnCount(); ++colCount) {
            ArrayList cellValues = new ArrayList();

            while(resultSet.next()) {
               cellValues.add(resultSet.getString(colCount));
            }

            map_database.put(resultSetMetaData.getColumnName(colCount), cellValues);
            resultSet.first();
            resultSet.beforeFirst();
         }

         resultSet.close();
         return map_database;
      } catch (Exception var5) {
         throw new RuntimeException();
      }
   }
}
