package com.auction.model;

public class User {
    private Long id;
    private String username;
    private String password;
    private String email;
    private String address;
    public User(String username, String password, String email, String address) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.address = address;
    }
    public User(Long id, String username, String password, String email, String address) {
        this.id = id;
        this.address = address;
        this.email = email;
        this.password = password;
        this.username = username;
    }
    public User(User other){
        if(other != null){
            this.id = other.id;
            this.address =other.address;
            this.email = other.email;
            this.password = other.password;
            this.username = other.username;
        }
    }

    public User() {
    }
    public void setAddress(String address) {
        this.address = address;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    private void setId(Long id) {
        this.id = id;
    }

    public String getAddress() {
        return address;
    }
    public String getEmail() {
        return email;
    }
//    project nhỏ nên tạm cho cái này cho dễ dùng nếu dự án lớn thì khê
    public String getPassword() {
        return password;
    }

    public String getUsername() {
        return username;
    }

    public Long getId() {
        return id;
    }
}
