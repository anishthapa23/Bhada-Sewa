package com.rentalapp.servlets;

import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet("/verifyNameAndProvince")
public class VerifyNameAndProvinceServlet extends HttpServlet {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/rental_project";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        PrintWriter out = response.getWriter();
        StringBuilder jsonResponse = new StringBuilder();
        
        try {
            // Read request body
            StringBuilder sb = new StringBuilder();
            BufferedReader reader = request.getReader();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            
            String body = sb.toString();
            String phone = extractValue(body, "phone");
            String email = extractValue(body, "email");
            String name = extractValue(body, "name");
            String province = extractValue(body, "province");
            
            System.out.println("Verifying name and province for user: " + email);
            
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                
                String sql = "SELECT name, province FROM users WHERE phone = ? AND email = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, phone);
                    ps.setString(2, email);
                    
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            String dbName = rs.getString("name");
                            String dbProvince = rs.getString("province");
                            
                            // Case-insensitive comparison for name
                            if (dbName != null && dbName.equalsIgnoreCase(name) && 
                                dbProvince != null && dbProvince.equals(province)) {
                                jsonResponse.append("{\"verified\":true}");
                                System.out.println("Name and province verified successfully");
                            } else {
                                if (dbName == null || !dbName.equalsIgnoreCase(name)) {
                                    jsonResponse.append("{\"verified\":false,\"message\":\"name_mismatch\"}");
                                    System.out.println("Name mismatch. DB: " + dbName + ", Input: " + name);
                                } else {
                                    jsonResponse.append("{\"verified\":false,\"message\":\"province_mismatch\"}");
                                    System.out.println("Province mismatch. DB: " + dbProvince + ", Input: " + province);
                                }
                            }
                        } else {
                            jsonResponse.append("{\"verified\":false,\"message\":\"user_not_found\"}");
                            System.out.println("User not found with phone and email");
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            jsonResponse.append("{\"verified\":false,\"error\":\"").append(e.getMessage()).append("\"}");
        }
        
        out.print(jsonResponse.toString());
        out.flush();
    }
    
    private String extractValue(String json, String key) {
        try {
            int start = json.indexOf("\"" + key + "\"") + key.length() + 3;
            int end = json.indexOf("\"", start);
            if (end == -1) {
                end = json.indexOf(",", start);
                if (end == -1) end = json.indexOf("}", start);
            }
            return json.substring(start, end).replace("\"", "");
        } catch (Exception e) {
            return "";
        }
    }
}