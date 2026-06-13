package com.example.laporwarga2;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

@Dao
public interface UserDao {

    @Insert
    long insertUser(UserEntity user);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    UserEntity getUserByUsername(String username);

    @Query("SELECT * FROM users WHERE nik = :nik LIMIT 1")
    UserEntity getUserByNik(String nik);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    UserEntity getUserById(int id);

    @Query("SELECT * FROM users WHERE (username = :usernameOrNik OR nik = :usernameOrNik) AND password = :password LIMIT 1")
    UserEntity loginUser(String usernameOrNik, String password);
}