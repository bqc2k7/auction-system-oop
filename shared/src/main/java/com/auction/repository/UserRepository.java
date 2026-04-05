package com.auction.repository;

import com.auction.model.User;

import java.util.Collection;
import java.util.Map;

public interface UserRepository {
    Map<Long, User> load();

    void save(Collection<User> users);

    long getNextId();
}