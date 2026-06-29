package com.library.service;

import com.library.common.Result;

import java.util.Map;

public interface AuthService {
    Result<Map<String, Object>> adminLogin(String username, String password);
    Result<Map<String, Object>> studentLogin(String studentNo, String password);
    Result<Map<String, Object>> studentRegister(String studentNo, String name, String password, String phone, String email);
}
