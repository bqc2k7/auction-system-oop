package com.auction.network.dto;

import java.io.Serializable;

public class RegisterRequest implements Serializable {
  private static final long serialVersionUID = 1L;

  private final String username;
  private final String password;
  private final String email;
  private final String address;
  private final String role;

  public RegisterRequest(String username, String password, String email, String address, String role) {
    this.username = username;
    this.password = password;
    this.email = email;
    this.address = address;
    this.role = role;
  }

  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }

  public String getEmail() {
    return email;
  }

  public String getAddress() {
    return address;
  }

  public String getRole() {
    return role;
  }
}
