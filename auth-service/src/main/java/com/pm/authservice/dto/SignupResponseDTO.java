package com.pm.authservice.dto;

public class SignupResponseDTO {
    
    private String message;
    private String email;
    
    public SignupResponseDTO() {
    }
    
    public SignupResponseDTO(String message, String email) {
        this.message = message;
        this.email = email;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
}

