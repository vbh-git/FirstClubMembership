package com.firstclub.membership.repository;

import com.firstclub.membership.entity.User;

import java.util.Optional;

public interface UserRepository {

    Optional<Long> insert(String name, String email, String cohort);

    Optional<User> findById(long id);

    void lock(long id);
}
