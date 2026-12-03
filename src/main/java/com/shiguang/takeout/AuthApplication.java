package com.shiguang.takeout;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.shiguang.takeout.mapper")
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
        System.out.println("""

                ============================================================
                  auth-demo started successfully
                  Base URL : http://localhost:8090

                  Admin login : POST /admin/login
                                {"username":"admin","password":"123456"}
                  User  login : POST /user/login
                                {"phone":"13800001111","code":"123456"}
                  Test file   : api.http
                ============================================================
                """);
    }
}
