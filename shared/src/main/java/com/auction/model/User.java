package com.auction.model;

import com.auction.exception.ValidationException;
import java.io.Serializable;
import java.util.Objects;

public abstract class User implements Serializable {

  private static final long serialVersionUID = 1L;

  private Long id;
  private String username;
  private String password;
  private String email;
  private String address;
  private boolean banned = false;

  // Constructor register
  public User(String username, String password, String email, String address) {
    this.username = username;
    this.password = password;
    this.email = email;
    this.address = address;
  }

  // Constructor full
  public User(Long id, String username, String password, String email, String address) {
    this(username, password, email, address);
    this.id = id;
  }

  // Copy constructor
  public User(User other) {
    if (other == null) {
      throw new ValidationException("User null");
    }
    this.id = other.id;
    this.username = other.username;
    this.password = other.password;
    this.email = other.email;
    this.address = other.address;
    this.banned = other.banned;
  }

  // ===== ABSTRACT =====
  public abstract String getRole();

  // ===== GETTER =====
  public Long getId() {
    return id;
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

  public boolean isBanned() {
    return banned;
  }

  // ===== SETTER =====
  public void setId(Long id) {
    if (this.id != null) {
      throw new IllegalStateException("ID đã set");
    }
    this.id = id;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public void setAddress(String address) {
    this.address = address;
  }

  public void setBanned(boolean banned) {
    this.banned = banned;
  }

  // ===== EQUALS =====
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof User)) {
      return false;
    }
    User user = (User) o;
    return id != null && id.equals(user.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id);
  }
}