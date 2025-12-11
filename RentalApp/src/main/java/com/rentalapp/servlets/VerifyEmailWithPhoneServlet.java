package com.rentalapp.servlets;

import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet("/verifyEmailWithPhone")
public class VerifyEmailWithPhoneServlet extends HttpServlet {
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
            
            System.out.println("Verifying email " + email + " with phone " + phone);
            
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                
                String sql = "SELECT id FROM users WHERE phone = ? AND email = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, phone);
                    ps.setString(2, email);
                    
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int userId = rs.getInt("id");
                            jsonResponse.append("{\"verified\":true,\"userId\":").append(userId).append("}");
                            System.out.println("Email verified with phone for user ID: " + userId);
                        } else {
                            // Check which one failed
                            String checkEmailSql = "SELECT id FROM users WHERE email = ?";
                            try (PreparedStatement checkEmailPs = conn.prepareStatement(checkEmailSql)) {
                                checkEmailPs.setString(1, email);
                                try (ResultSet emailRs = checkEmailPs.executeQuery()) {
                                    if (emailRs.next()) {
                                        // Email exists but phone doesn't match
                                        jsonResponse.append("{\"verified\":false,\"message\":\"phone_email_mismatch\"}");
                                        System.out.println("Email exists but phone doesn't match");
                                    } else {
                                        // Email doesn't exist
                                        jsonResponse.append("{\"verified\":false,\"message\":\"email_not_found\"}");
                                        System.out.println("Email not found");
                                    }
                                }
                            }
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